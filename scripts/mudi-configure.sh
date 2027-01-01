#!/bin/sh
#
# mudi-configure.sh - configure a GL.iNet Mudi (or another GL.iNet / OpenWrt
# router) over SSH, from any computer that can reach it.
#
#   ./mudi-configure.sh --init > mudi.conf     write a sample settings file
#   ./mudi-configure.sh -c mudi.conf           apply it
#   ./mudi-configure.sh --esim list            manage the eSIM card in its SIM slot
#   ./mudi-configure.sh --help                 everything else
#
# This one file is both halves of the tool. On your computer it reads the
# settings, copies itself to the router and runs the steps there. The Android
# app bundles the same file and calls the same steps, so the two cannot drift.
#
# It has to parse under BusyBox ash as well as bash/dash: no arrays, no [[ ]].
# shellcheck shell=sh disable=SC3043

# Every setting the router side understands. An empty setting is left alone.
SETTINGS="WIFI_SSID WIFI_SSID_5G WIFI_PASSWORD WIFI_HIDDEN
WAN_MAC WIFI_MAC_24 WIFI_MAC_5
RADIO_24 RADIO_5 TXPOWER_24 TXPOWER_5
ROUTER_NAME DNS DISABLE_IPV6 BLOCK_WAN TTL
REMOVE_PACKAGES INSTALL_LUCI
VPN_CONFIG VPN_KILL_SWITCH
BLUE_MERLE BLUE_MERLE_UNTESTED IMEI
FIRMWARE FIRMWARE_SHA256 FIRMWARE_KEEP_SETTINGS"

# What --esim needs to know. Not part of a configuration run.
ESIM_SETTINGS="ESIM_CODE ESIM_CONFIRMATION ESIM_ICCID ESIM_NAME ESIM_UNVERIFIED"

# Order matters: everything that downloads comes before the restart, and the
# IMEI step is last because it takes the cellular modem down.
STEPS="packages network mac radio hostname dns firewall ttl luci vpn bluemerle"

PACKAGE_GROUPS="cloud mqtt rtty traffic bigdata upload sdk4cloud ddns s2s tertf gps siderouter"
PACKAGE_GROUPS_RECOMMENDED="cloud mqtt rtty traffic bigdata upload sdk4cloud ddns tertf gps"

REMOTE_DIR=/tmp/mudi-configurator
EXPIRY=1800  # seconds the router keeps the settings if nobody reconnects

# ---------------------------------------------------------------- output -----
# The app colours lines by these prefixes; keep them in step with
# RouterScript.kt.
info() { printf '[info] %s\n' "$*"; }
ok()   { printf '[ok] %s\n' "$*"; }
warn() { printf '[warn] %s\n' "$*"; }
fail() { printf '[fail] %s\n' "$*"; }
die()  { fail "$*"; exit 1; }

# ------------------------------------------------------------ validation -----
is_on() { case $1 in 1|on|yes|true) return 0 ;; esac; return 1; }

is_uint() { case $1 in ''|*[!0-9]*) return 1 ;; esac; return 0; }

in_range() { is_uint "$1" && [ "${#1}" -le 5 ] && [ "$1" -ge "$2" ] && [ "$1" -le "$3" ]; }

byte_length() { printf '%s' "$1" | wc -c | tr -d ' '; }

is_mac() {
    printf '%s\n' "$1" | grep -Eqi '^([0-9a-f]{2}:){5}[0-9a-f]{2}$' || return 1
    # An odd first octet is a multicast address, which no interface may have.
    case $1 in ?[13579bBdDfF]:*) return 1 ;; esac
    [ "$1" != 00:00:00:00:00:00 ]
}

is_ipv4() {
    printf '%s\n' "$1" | grep -Eq '^[0-9]{1,3}(\.[0-9]{1,3}){3}$' || return 1
    local octet
    for octet in $(printf '%s' "$1" | tr '.' ' '); do
        [ "$octet" -le 255 ] || return 1
    done
}

is_imei() {
    is_uint "$1" && [ "${#1}" -eq 15 ] || return 1
    printf '%s\n' "$1" | awk '{
        for (i = 1; i <= 15; i++) {
            d = substr($0, i, 1) + 0
            if (i % 2 == 0) { d *= 2; if (d > 9) d -= 9 }
            sum += d
        }
        exit (sum % 10 != 0)
    }'
}

bad() { fail "$*"; INVALID=1; }

validate() {
    local value name one_line dns_count
    INVALID=0
    one_line=$(printf '\n_'); one_line=${one_line%_}
    for name in $SETTINGS; do
        eval "value=\$$name"
        case $value in *"$one_line"*) bad "$name must be a single line" ;; esac
    done

    if [ -n "$WIFI_SSID$WIFI_SSID_5G$WIFI_PASSWORD" ]; then
        [ -n "$WIFI_SSID" ] || bad "WIFI_SSID is required when a WiFi setting is given"
        [ "$(byte_length "$WIFI_SSID")" -le 32 ] || bad "WIFI_SSID is longer than 32 bytes"
        [ "$(byte_length "$WIFI_SSID_5G")" -le 32 ] || bad "WIFI_SSID_5G is longer than 32 bytes"
        if [ "$(byte_length "$WIFI_PASSWORD")" -lt 8 ] || [ "$(byte_length "$WIFI_PASSWORD")" -gt 63 ]; then
            bad "WIFI_PASSWORD must be 8 to 63 characters"
        fi
        case $WIFI_PASSWORD in *[!\ -~]*) bad "WIFI_PASSWORD may only use plain ASCII characters" ;; esac
    fi

    for name in WAN_MAC WIFI_MAC_24 WIFI_MAC_5; do
        eval "value=\$$name"
        [ -z "$value" ] || is_mac "$value" || bad "$name is not a usable MAC address: $value"
    done
    for name in RADIO_24 RADIO_5; do
        eval "value=\$$name"
        case $value in ''|on|off) ;; *) bad "$name must be on or off" ;; esac
    done
    if [ "$RADIO_24" = off ] && [ "$RADIO_5" = off ]; then
        bad "RADIO_24 and RADIO_5 cannot both be off: that removes all WiFi access"
    fi
    for name in TXPOWER_24 TXPOWER_5; do
        eval "value=\$$name"
        [ -z "$value" ] || in_range "$value" 1 30 || bad "$name must be 1 to 30 (dBm)"
    done
    for name in WIFI_HIDDEN DISABLE_IPV6 BLOCK_WAN INSTALL_LUCI VPN_KILL_SWITCH \
        BLUE_MERLE_UNTESTED FIRMWARE_KEEP_SETTINGS; do
        eval "value=\$$name"
        case $value in ''|0|1|on|off|yes|no|true|false) ;; *) bad "$name must be 1 or 0" ;; esac
    done

    if [ -n "$ROUTER_NAME" ]; then
        printf '%s\n' "$ROUTER_NAME" | grep -Eq '^[A-Za-z]([A-Za-z0-9-]{0,61}[A-Za-z0-9])?$' ||
            bad "ROUTER_NAME may only use letters, digits and hyphens (63 at most)"
    fi

    dns_count=0
    for value in $DNS; do
        dns_count=$((dns_count + 1))
        is_ipv4 "$value" || bad "DNS is not an IPv4 address: $value"
    done
    [ "$dns_count" -le 3 ] || bad "DNS takes three servers at most"

    [ -z "$TTL" ] || in_range "$TTL" 1 255 || bad "TTL must be 1 to 255"

    for value in $REMOVE_PACKAGES; do
        case " $PACKAGE_GROUPS recommended all " in
            *" $value "*) ;;
            *) bad "REMOVE_PACKAGES has an unknown group: $value" ;;
        esac
    done

    if [ -n "$BLUE_MERLE" ]; then
        printf '%s\n' "$BLUE_MERLE" | grep -Eq '^(latest|opkg|v?[0-9]+(\.[0-9]+)*)$' ||
            bad "BLUE_MERLE must be latest, opkg or a release such as 3.1"
    fi
    [ -z "$IMEI" ] || [ "$IMEI" = random ] || is_imei "$IMEI" ||
        bad "IMEI must be 15 digits with a valid check digit, or random"

    if [ -n "$FIRMWARE_SHA256" ]; then
        printf '%s\n' "$FIRMWARE_SHA256" | grep -Eqi '^[0-9a-f]{64}$' || bad "FIRMWARE_SHA256 is not a SHA-256 sum"
    fi

    [ "$INVALID" -eq 0 ]
}

# ============================================================================
#  Router side
# ============================================================================

# Print a command, then run it. The values are real arguments, never re-parsed
# by a shell, so an SSID such as  $(reboot)'  is only ever a string.
run() {
    printf '$ %s\n' "$*"
    [ -n "$DRY_RUN" ] && return 0
    "$@" 2>&1
}
must() { run "$@" || die "Command failed: $*"; }

uset() {
    printf '$ uci set %s=%s\n' "$1" "$2"
    [ -n "$DRY_RUN" ] && return 0
    uci set "$1=$2" 2>&1 || die "Could not set $1"
}
uset_secret() {
    printf '$ uci set %s=********\n' "$1"
    [ -n "$DRY_RUN" ] && return 0
    uci set "$1=$2" >/dev/null 2>&1 || die "Could not set $1"
}
uadd_list() {
    printf '$ uci add_list %s=%s\n' "$1" "$2"
    [ -n "$DRY_RUN" ] && return 0
    uci add_list "$1=$2" 2>&1 || die "Could not add to $1"
}
udel() {
    uci -q get "$1" >/dev/null || return 0
    run uci delete "$1"
}
ucommit() { must uci commit "$1"; }
uget() { uci -q get "$1"; }

# Section names of one type, e.g.  sections wireless wifi-iface
sections() { uci -q -X show "$1" | sed -n "s/^$1\.\([^.=]*\)=$2\$/\1/p"; }

write_file() { # path mode, content on stdin
    printf '$ write %s\n' "$1"
    if [ -n "$DRY_RUN" ]; then cat >/dev/null; return 0; fi
    mkdir -p "${1%/*}" && cat >"$1" && chmod "$2" "$1" || die "Could not write $1"
}

pkg_installed() { opkg list-installed 2>/dev/null | grep -q "^$1 "; }

opkg_refresh() {
    [ -e "$DIR/opkg-updated" ] && return 0
    # One dead feed makes this fail even when the feed we need is fine, so the
    # install that follows is what decides.
    run opkg update || warn "Some package feeds could not be updated"
    [ -n "$DRY_RUN" ] || : >"$DIR/opkg-updated"
}
opkg_install() {
    local name missing=
    for name in "$@"; do pkg_installed "$name" || missing="$missing $name"; done
    if [ -z "$missing" ]; then ok "Already installed: $*"; return 0; fi
    opkg_refresh
    # shellcheck disable=SC2086
    run opkg install $missing || die "Could not install$missing (does the router have internet access?)"
    ok "Installed$missing"
}

# ----------------------------------------------------------------- radios ----
# radio0 is not always 2.4 GHz: on the Mudi and several other GL.iNet models
# it is the 5 GHz one. Ask the config instead of assuming.
radio_band() {
    case $(uget "wireless.$1.band") in
        2g) echo 24; return ;; 5g) echo 5; return ;; 6g|60g) echo other; return ;;
    esac
    case $(uget "wireless.$1.hwmode") in
        11a|11na|11ac|11axa|11bea) echo 5; return ;;
        11b|11g|11ng|11bg|11bgn|11axg|11beg) echo 24; return ;;
    esac
    local channel
    channel=$(uget "wireless.$1.channel")
    is_uint "$channel" || return 0
    if [ "$channel" -le 14 ]; then echo 24; else echo 5; fi
}
radio_for() {
    local radio
    for radio in $(sections wireless wifi-device); do
        if [ "$(radio_band "$radio")" = "$1" ]; then echo "$radio"; return 0; fi
    done
    return 1
}
# The main (LAN) access point on a radio, not its guest network.
ap_for() {
    local radio iface fallback=
    radio=$(radio_for "$1") || return 1
    for iface in $(sections wireless wifi-iface); do
        [ "$(uget "wireless.$iface.device")" = "$radio" ] || continue
        [ "$(uget "wireless.$iface.mode")" = ap ] || continue
        case " $(uget "wireless.$iface.network") " in *" lan "*) echo "$iface"; return 0 ;; esac
        [ -n "$fallback" ] || fallback=$iface
    done
    [ -n "$fallback" ] && echo "$fallback"
}
band_name() { if [ "$1" = 24 ]; then echo "2.4 GHz"; else echo "5 GHz"; fi; }

ssid_for() {
    if [ "$1" = 24 ]; then printf '%s' "$WIFI_SSID"
    elif [ -n "$WIFI_SSID_5G" ]; then printf '%s' "$WIFI_SSID_5G"
    elif [ "$(byte_length "${WIFI_SSID}_5G")" -le 32 ]; then printf '%s' "${WIFI_SSID}_5G"
    else printf '%s' "$WIFI_SSID"; fi
}

wan_zone() {
    local zone
    for zone in $(sections firewall zone); do
        if [ "$(uget "firewall.$zone.name")" = wan ]; then echo "$zone"; return 0; fi
    done
    return 1
}
wan_device() { uget network.wan.device || uget network.wan.ifname; }

uses_fw4() { command -v fw4 >/dev/null && command -v nft >/dev/null; }

# ------------------------------------------------------------------ steps ----
wanted() { # does the configuration ask for this step?
    case $1 in
        packages)  [ -n "$REMOVE_PACKAGES" ] ;;
        network)   [ -n "$WIFI_SSID" ] ;;
        mac)       [ -n "$WAN_MAC$WIFI_MAC_24$WIFI_MAC_5" ] ;;
        radio)     [ -n "$RADIO_24$RADIO_5$TXPOWER_24$TXPOWER_5" ] ;;
        hostname)  [ -n "$ROUTER_NAME" ] ;;
        dns)       [ -n "$DNS" ] ;;
        firewall)  is_on "$DISABLE_IPV6" || is_on "$BLOCK_WAN" ;;
        ttl)       [ -n "$TTL" ] ;;
        luci)      is_on "$INSTALL_LUCI" ;;
        vpn)       [ -n "$VPN_CONFIG" ] ;;
        bluemerle) [ -n "$BLUE_MERLE$IMEI" ] ;;
        *) return 1 ;;
    esac
}

step_network() {
    local band iface found=0
    for band in 24 5; do
        if ! iface=$(ap_for "$band"); then
            info "No $(band_name $band) access point on this router"
            continue
        fi
        found=1
        uset "wireless.$iface.ssid" "$(ssid_for $band)"
        # Leave WPA2/WPA3 alone if it is already on; upgrade anything weaker.
        case $(uget "wireless.$iface.encryption") in
            psk2*|sae*) ;;
            *) uset "wireless.$iface.encryption" psk2+ccmp ;;
        esac
        uset_secret "wireless.$iface.key" "$WIFI_PASSWORD"
        if is_on "$WIFI_HIDDEN"; then uset "wireless.$iface.hidden" 1; else uset "wireless.$iface.hidden" 0; fi
    done
    [ "$found" = 1 ] || die "No WiFi access point found in /etc/config/wireless"
    ucommit wireless
}

step_mac() {
    local band mac iface device section
    if [ -n "$WAN_MAC" ]; then
        uget network.wan >/dev/null || die "This router has no 'wan' network"
        uset network.wan.macaddr "$WAN_MAC"
        # netifd ignores the line above when the port has its own section.
        device=$(wan_device)
        for section in $(sections network device); do
            [ "$(uget "network.$section.name")" = "$device" ] && uset "network.$section.macaddr" "$WAN_MAC"
        done
        ucommit network
        # GL.iNet uses this one when the uplink is another WiFi network.
        if uget glconfig.general >/dev/null; then
            uset glconfig.general.macclone_addr "$WAN_MAC"
            ucommit glconfig
        fi
    fi
    for band in 24 5; do
        if [ $band = 24 ]; then mac=$WIFI_MAC_24; else mac=$WIFI_MAC_5; fi
        [ -n "$mac" ] || continue
        if iface=$(ap_for $band); then
            uset "wireless.$iface.macaddr" "$mac"
        else
            info "No $(band_name $band) access point on this router"
        fi
    done
    [ -z "$WIFI_MAC_24$WIFI_MAC_5" ] || ucommit wireless
}

step_radio() {
    local band state power radio
    for band in 24 5; do
        if [ $band = 24 ]; then state=$RADIO_24 power=$TXPOWER_24; else state=$RADIO_5 power=$TXPOWER_5; fi
        [ -n "$state$power" ] || continue
        if ! radio=$(radio_for $band); then
            info "No $(band_name $band) radio on this router"
            continue
        fi
        case $state in
            on) uset "wireless.$radio.disabled" 0 ;;
            off) uset "wireless.$radio.disabled" 1 ;;
        esac
        [ -z "$power" ] || uset "wireless.$radio.txpower" "$power"
    done
    ucommit wireless
}

step_hostname() {
    uset "system.@system[0].hostname" "$ROUTER_NAME"
    ucommit system
    [ -n "$DRY_RUN" ] || printf '%s\n' "$ROUTER_NAME" >/proc/sys/kernel/hostname
}

# Point dnsmasq itself at the chosen servers. Setting them on 'wan' alone, as
# version 1.0 did, has no effect on the cellular or repeater uplinks.
step_dns() { set_dns "$DNS"; }
set_dns() {
    local server keep
    if uget network.wan >/dev/null; then
        uset network.wan.peerdns 0
        udel network.wan.dns
        for server in $1; do uadd_list network.wan.dns "$server"; done
        ucommit network
    fi
    keep=
    for server in $(uget "dhcp.@dnsmasq[0].server"); do
        case $server in /*) keep="$keep $server" ;; esac    # per-domain rules stay
    done
    uset "dhcp.@dnsmasq[0].noresolv" 1
    udel "dhcp.@dnsmasq[0].server"
    for server in $keep $1; do uadd_list "dhcp.@dnsmasq[0].server" "$server"; done
    ucommit dhcp
}

step_firewall() {
    local zone
    if is_on "$DISABLE_IPV6"; then
        for zone in lan wan; do
            uget network.$zone >/dev/null && uset network.$zone.ipv6 0
        done
        uget network.wan6 >/dev/null && uset network.wan6.disabled 1
        if uget dhcp.lan >/dev/null; then
            uset dhcp.lan.dhcpv6 disabled
            uset dhcp.lan.ra disabled
            ucommit dhcp
        fi
        ucommit network
        # The cellular modem gets its own IPv6 address, so turn it off in the
        # kernel as well.
        write_file /etc/sysctl.d/99-mudi-ipv6.conf 644 <<-EOF
	net.ipv6.conf.all.disable_ipv6=1
	net.ipv6.conf.default.disable_ipv6=1
	EOF
        run sysctl -q -p /etc/sysctl.d/99-mudi-ipv6.conf || warn "IPv6 stays on until the next reboot"
    fi
    if is_on "$BLOCK_WAN"; then
        zone=$(wan_zone) || die "No firewall zone named 'wan'"
        uset "firewall.$zone.input" DROP
        uset "firewall.$zone.forward" DROP
        ucommit firewall
    fi
}

step_ttl() {
    local section
    # Clean up what version 1.0 added: a new unnamed include on every run.
    for section in $(sections firewall include); do
        [ "$(uget "firewall.$section.path")" = /etc/firewall.ttl ] && [ "$section" != mudi_ttl ] &&
            run uci delete "firewall.$section"
    done
    # Offloaded connections skip the mangle rules entirely.
    for section in flow_offloading flow_offloading_hw; do
        is_on "$(uget "firewall.@defaults[0].$section")" && uset "firewall.@defaults[0].$section" 0
    done

    if uses_fw4; then
        udel firewall.mudi_ttl
        write_file /etc/nftables.d/90-mudi-ttl.nft 644 <<-EOF
	# Written by mudi-configure.sh
	chain mudi_ttl {
	    type filter hook postrouting priority 300; policy accept;
	    oifname != { "lo", "br-lan" } ip ttl set $TTL
	    oifname != { "lo", "br-lan" } ip6 hoplimit set $TTL
	}
	EOF
        if [ -z "$DRY_RUN" ] && ! run fw4 check; then
            rm -f /etc/nftables.d/90-mudi-ttl.nft
            die "The firewall rejected the TTL rule; it was removed again"
        fi
    else
        opkg_install iptables-mod-ipopt
        write_file /etc/firewall.ttl 755 <<-EOF
	#!/bin/sh
	# Written by mudi-configure.sh
	for tables in "iptables TTL --ttl-set" "ip6tables HL --hl-set"; do
	    set -- \$tables
	    \$1 -t mangle -S >/dev/null 2>&1 || continue
	    \$1 -t mangle -N MUDI_TTL 2>/dev/null || \$1 -t mangle -F MUDI_TTL
	    \$1 -t mangle -A MUDI_TTL ! -o br-lan -j \$2 \$3 $TTL
	    \$1 -t mangle -D POSTROUTING -j MUDI_TTL 2>/dev/null
	    \$1 -t mangle -A POSTROUTING -j MUDI_TTL
	done
	exit 0
	EOF
        uset firewall.mudi_ttl include
        uset firewall.mudi_ttl.path /etc/firewall.ttl
        uset firewall.mudi_ttl.reload 1
    fi
    ucommit firewall
}

group_packages() {
    case $1 in
        cloud)      echo "gl-cloud-ui gl-cloud gl-sdk4-cloud-batch-manage gl-sdk4-cloud" ;;
        mqtt)       echo "gl-sdk4-mqtt gl-mqtt mqtt" ;;
        rtty)       echo "gl-sdk4-rtty gl-rtty rtty-openssl" ;;
        traffic)    echo "gl-sdk4-traffic gl-traffic" ;;
        bigdata)    echo "gl-bigdata" ;;
        upload)     echo "gl-upload" ;;
        sdk4cloud)  echo "gl-sdk4-cloud-batch-manage gl-sdk4-cloud" ;;
        ddns)       echo "luci-app-ddns gl-sdk4-ddns gl-ddns ddns-scripts" ;;
        s2s)        echo "gl-sdk4-s2s gl-s2s" ;;
        tertf)      echo "gl-tertf gltertf" ;;
        gps)        echo "gl-sdk4-gps gl-gps" ;;
        siderouter) echo "gl-siderouter" ;;
    esac
}
packages_to_remove() {
    local group name
    for group in $REMOVE_PACKAGES; do
        case $group in
            all) for name in $PACKAGE_GROUPS; do group_packages "$name"; done ;;
            recommended) for name in $PACKAGE_GROUPS_RECOMMENDED; do group_packages "$name"; done ;;
            *) group_packages "$group" ;;
        esac
    done
}
step_packages() {
    local name removed=
    for name in $(packages_to_remove); do
        case " $removed " in *" $name "*) continue ;; esac
        pkg_installed "$name" || continue
        # --force-depends removes this package and nothing else. Version 1.0
        # also removed everything that depended on it, which can cascade into
        # the router's own admin interface.
        run opkg remove --force-depends "$name" || die "Could not remove $name"
        removed="$removed $name"
    done
    if [ -n "$removed" ]; then ok "Removed:$removed"; else ok "None of the selected packages are installed"; fi
}

step_luci() {
    local had_uhttpd=0
    pkg_installed uhttpd && had_uhttpd=1
    opkg_install luci
    # GL.iNet's own admin page is served by nginx on port 80. A freshly
    # installed uhttpd would fight it for that port.
    if [ $had_uhttpd = 0 ] && [ -x /etc/init.d/nginx ]; then
        udel uhttpd.main.listen_http
        udel uhttpd.main.listen_https
        uadd_list uhttpd.main.listen_http 0.0.0.0:8080
        uadd_list uhttpd.main.listen_https 0.0.0.0:8443
        ucommit uhttpd
        info "LuCI is on port 8080"
    fi
    if [ -x /etc/init.d/uhttpd ]; then
        must /etc/init.d/uhttpd enable
        must /etc/init.d/uhttpd restart
    fi
}

# --------------------------------------------------------------------- vpn ---
vpn_kind() {
    if grep -qi '^[[:space:]]*\[interface\]' "$1"; then echo wireguard
    elif grep -Eqi '^[[:space:]]*(client|remote[[:space:]])' "$1"; then echo openvpn
    else return 1; fi
}

step_vpn() {
    local file="$DIR/vpn.conf" kind section
    [ -s "$file" ] || die "The VPN configuration file is missing or empty"
    kind=$(vpn_kind "$file") || die "The VPN file is neither a WireGuard .conf nor an OpenVPN .ovpn"

    # Remove what an earlier run set up, whichever kind it was.
    for section in $(sections network wireguard_mudi_wg); do run uci delete "network.$section"; done
    udel network.mudi_wg
    udel network.mudi_ovpn
    udel openvpn.mudi

    if [ $kind = wireguard ]; then setup_wireguard "$file"; else setup_openvpn "$file"; fi

    uset firewall.mudi_vpn zone
    uset firewall.mudi_vpn.name mudivpn
    udel firewall.mudi_vpn.network
    uadd_list firewall.mudi_vpn.network "$VPN_IFACE"
    uset firewall.mudi_vpn.input REJECT
    uset firewall.mudi_vpn.output ACCEPT
    uset firewall.mudi_vpn.forward REJECT
    uset firewall.mudi_vpn.masq 1
    uset firewall.mudi_vpn.mtu_fix 1
    uset firewall.mudi_vpn_fwd forwarding
    uset firewall.mudi_vpn_fwd.src lan
    uset firewall.mudi_vpn_fwd.dest mudivpn

    for section in $(sections firewall rule); do
        [ "$(uget "firewall.$section.name")" = VPN_Kill_Switch ] && run uci delete "firewall.$section"
    done
    if is_on "$VPN_KILL_SWITCH"; then
        uset firewall.mudi_killswitch rule
        uset firewall.mudi_killswitch.name "Mudi VPN kill switch"
        uset firewall.mudi_killswitch.src lan
        uset firewall.mudi_killswitch.dest wan
        uset firewall.mudi_killswitch.proto all     # the default is TCP and UDP only
        uset firewall.mudi_killswitch.target REJECT
    else
        udel firewall.mudi_killswitch
    fi
    ucommit firewall
    ucommit network
}

list_items() { printf '%s\n' "$1" | tr ',' '\n' | tr -d ' \t'; }

setup_wireguard() {
    local line section= key value peer= peers=0 item host port dns= private= address=0
    VPN_IFACE=mudi_wg
    if ! command -v wg >/dev/null || [ ! -e /lib/netifd/proto/wireguard.sh ]; then
        opkg_install wireguard-tools
    fi
    uset network.mudi_wg interface
    uset network.mudi_wg.proto wireguard

    while IFS= read -r line || [ -n "$line" ]; do
        line=$(printf '%s' "${line%%#*}" | tr -d '\r' | sed 's/^[[:space:]]*//; s/[[:space:]]*$//')
        case $line in
            '') continue ;;
            \[[Ii]nterface\]) section=interface; continue ;;
            \[[Pp]eer\])
                section=peer peer=mudi_wg_peer$peers peers=$((peers + 1))
                uset network.$peer wireguard_mudi_wg
                uset network.$peer.route_allowed_ips 1
                continue ;;
            *=*) ;;
            *) die "The WireGuard file has a line I do not understand" ;;
        esac
        key=$(printf '%s' "${line%%=*}" | tr -d ' \t' | tr 'A-Z' 'a-z')
        value=$(printf '%s' "${line#*=}" | sed 's/^[[:space:]]*//')
        case $section.$key in
            interface.privatekey) uset_secret network.mudi_wg.private_key "$value"; private=1 ;;
            interface.address)
                for item in $(list_items "$value"); do
                    case $item in *:*) is_on "$DISABLE_IPV6" && continue ;; esac
                    uadd_list network.mudi_wg.addresses "$item"; address=1
                done ;;
            interface.dns) for item in $(list_items "$value"); do is_ipv4 "$item" && dns="$dns $item"; done ;;
            interface.mtu) uset network.mudi_wg.mtu "$value" ;;
            interface.listenport) uset network.mudi_wg.listen_port "$value" ;;
            peer.publickey) uset network.$peer.public_key "$value" ;;
            peer.presharedkey) uset_secret network.$peer.preshared_key "$value" ;;
            peer.persistentkeepalive) uset network.$peer.persistent_keepalive "$value" ;;
            peer.allowedips)
                for item in $(list_items "$value"); do
                    case $item in *:*) is_on "$DISABLE_IPV6" && continue ;; esac
                    uadd_list network.$peer.allowed_ips "$item"
                done ;;
            peer.endpoint)
                port=${value##*:} host=${value%:*}
                host=${host#\[}; host=${host%\]}
                in_range "$port" 1 65535 || die "The WireGuard endpoint has no valid port"
                uset network.$peer.endpoint_host "$host"
                uset network.$peer.endpoint_port "$port" ;;
            *) info "Ignoring WireGuard option: $key" ;;
        esac
    done <"$1"

    [ -n "$private" ] && [ $address = 1 ] && [ $peers -gt 0 ] ||
        die "The WireGuard file needs a PrivateKey, an Address and a [Peer]"
    # Otherwise lookups would keep going to the provider's servers.
    if [ -z "$DNS" ] && [ -n "$dns" ]; then set_dns "$dns"; fi
}

setup_openvpn() {
    VPN_IFACE=mudi_ovpn
    if grep -Eq '^[[:space:]]*auth-user-pass[[:space:]]*(#.*)?$' "$1" && ! grep -q '<auth-user-pass>' "$1"; then
        die "This .ovpn asks for a username and password. Embed them in an <auth-user-pass> block first"
    fi
    if grep -Eq '^[[:space:]]*(ca|cert|key|tls-auth|tls-crypt)[[:space:]]+[^[:space:]]' "$1"; then
        die "This .ovpn points at separate certificate files. Use one with them embedded"
    fi
    opkg_install openvpn-openssl
    # A fixed device name lets the firewall zone find the tunnel.
    { tr -d '\r' <"$1" | grep -Ev '^[[:space:]]*(dev|dev-type)[[:space:]]'
      printf 'dev mudi_ovpn\ndev-type tun\n'; } | write_file /etc/openvpn/mudi.ovpn 600
    [ -n "$DRY_RUN" ] || touch /etc/config/openvpn
    uset openvpn.mudi openvpn
    uset openvpn.mudi.enabled 1
    uset openvpn.mudi.config /etc/openvpn/mudi.ovpn
    ucommit openvpn
    uset network.mudi_ovpn interface
    uset network.mudi_ovpn.proto none
    uset network.mudi_ovpn.device mudi_ovpn
    must /etc/init.d/openvpn enable
}

# -------------------------------------------------------------- blue-merle ---
BLUE_MERLE_API=https://api.github.com/repos/srlabs/blue-merle/releases
BLUE_MERLE_TESTED=4.3.26

# OpenWrt's own wget often cannot complete a TLS handshake with github.com.
fetch() {
    if command -v curl >/dev/null; then curl -fsSL -o "$2" "$1"; else wget -q -O "$2" "$1"; fi 2>/dev/null
}

blue_merle_url() {
    local tag
    case $BLUE_MERLE in
        latest) set -- latest ;;
        # Upstream has used both "v3.0" and "3.1" as tag names.
        *) tag=${BLUE_MERLE#v}; set -- "tags/$tag" "tags/v$tag" ;;
    esac
    for tag in "$@"; do
        fetch "$BLUE_MERLE_API/$tag" "$DIR/release.json" || continue
        jsonfilter -i "$DIR/release.json" -e '@.assets[*].browser_download_url' 2>/dev/null |
            grep -E '^https://github\.com/srlabs/blue-merle/releases/download/[A-Za-z0-9._/-]+\.ipk$' |
            head -n 1 | grep . && return 0
    done
    return 1
}

at() { gl_modem AT "$1" 2>&1; }

step_bluemerle() {
    local url version answer=n
    grep -qi 'e750' /tmp/sysinfo/model 2>/dev/null || grep -qi 'e750' /proc/cpuinfo ||
        die "Blue-merle only supports the Mudi (GL-E750)"

    if [ -n "$BLUE_MERLE" ] && ! pkg_installed blue-merle; then
        # Its installer asks a question on firmware it was not tested with. Over
        # SSH nobody can answer, so it would just abort.
        version=$(cat /etc/glversion 2>/dev/null)
        if [ "$version" != $BLUE_MERLE_TESTED ]; then
            is_on "$BLUE_MERLE_UNTESTED" ||
                die "Blue-merle is tested with firmware $BLUE_MERLE_TESTED, this is ${version:-unknown}. Set BLUE_MERLE_UNTESTED=1 to install it anyway"
            answer=y
        fi
        opkg_refresh
        if [ "$BLUE_MERLE" = opkg ]; then
            url=blue-merle
        else
            command -v curl >/dev/null || opkg_install curl
            url=$(blue_merle_url) || die "Could not find that blue-merle release on GitHub"
            info "Downloading $url"
            [ -n "$DRY_RUN" ] || fetch "$url" "$DIR/blue-merle.ipk" || die "Could not download blue-merle"
            url=$DIR/blue-merle.ipk
        fi
        printf '$ opkg install %s\n' "$url"
        if [ -z "$DRY_RUN" ]; then
            echo $answer | opkg install "$url" 2>&1
            pkg_installed blue-merle || die "Blue-merle did not install"
        fi
        ok "Blue-merle installed"
    fi
    [ -z "$IMEI" ] || set_imei
}

set_imei() {
    local current try
    command -v gl_modem >/dev/null || die "gl_modem is missing, so the IMEI cannot be changed"
    [ -z "$DRY_RUN" ] || { info "Would change the modem's IMEI"; return 0; }
    # Radio off first, so the network never sees the old and new IMEI together.
    at AT+CFUN=4 | grep -q OK || die "Could not switch the modem's radio off; the IMEI was not changed"
    if [ "$IMEI" = random ]; then
        [ -e /lib/blue-merle/imei_generate.py ] || die "IMEI=random needs blue-merle (BLUE_MERLE=latest)"
        python3 /lib/blue-merle/imei_generate.py -r || die "Blue-merle could not set a random IMEI"
    else
        # The modem needs to receive the quotes.
        at "AT+EGMR=1,7,\"$IMEI\"" | grep -q OK || die "The modem rejected the new IMEI"
    fi
    current=$(at AT+GSN | grep -Eo '[0-9]{15}' | head -n 1)
    [ "$IMEI" = random ] || [ "$current" = "$IMEI" ] || die "The modem still reports IMEI ${current:-unknown}"
    ok "The modem reports IMEI $current"
    for try in 1 2 3 4 5; do
        at AT+QPOWD | grep -q OK && { ok "Modem restarting"; return 0; }
        sleep 1
    done
    warn "The modem did not restart. Power-cycle the router to go back online"
}

# -------------------------------------------------------------------- eSIM ---
# Manages a physical eSIM card (a removable SIM that stores several profiles)
# in the modem's SIM slot. This is a "local profile assistant" as described in
# GSMA SGP.22: it passes messages between the card, over the modem's AT port,
# and the operator's download server (SM-DP+), over HTTPS. The card and the
# server authenticate each other, so nothing here handles a key.
#
# Binary data is kept as upper-case hex, because a shell cannot hold NUL bytes.

ESIM_ACTIONS="list add enable disable delete rename sync"

# The standard address of the card's profile manager, then ones that some
# brands of card use instead.
ISD_R="A0000005591010FFFFFFFF8900000100 A0000005591010FFFFFFFF8900050500
A0000005591010000000008900000300 A0000005591010FFFFFFFF8900000177"

# Root certificates of the GSMA, which sign the download servers' certificates:
# RSP2 Root CI1 (DigiCert) and CI G1 (OISTE). Browsers do not know these.
gsma_roots() {
    cat <<'PEM'
-----BEGIN CERTIFICATE-----
MIICSTCCAe+gAwIBAgIQbmhWeneg7nyF7hg5Y9+qejAKBggqhkjOPQQDAjBEMRgw
FgYDVQQKEw9HU00gQXNzb2NpYXRpb24xKDAmBgNVBAMTH0dTTSBBc3NvY2lhdGlv
biAtIFJTUDIgUm9vdCBDSTEwIBcNMTcwMjIyMDAwMDAwWhgPMjA1MjAyMjEyMzU5
NTlaMEQxGDAWBgNVBAoTD0dTTSBBc3NvY2lhdGlvbjEoMCYGA1UEAxMfR1NNIEFz
c29jaWF0aW9uIC0gUlNQMiBSb290IENJMTBZMBMGByqGSM49AgEGCCqGSM49AwEH
A0IABJ1qutL0HCMX52GJ6/jeibsAqZfULWj/X10p/Min6seZN+hf5llovbCNuB2n
unLz+O8UD0SUCBUVo8e6n9X1TuajgcAwgb0wDgYDVR0PAQH/BAQDAgEGMA8GA1Ud
EwEB/wQFMAMBAf8wEwYDVR0RBAwwCogIKwYBBAGC6WAwFwYDVR0gAQH/BA0wCzAJ
BgdngRIBAgEAME0GA1UdHwRGMEQwQqBAoD6GPGh0dHA6Ly9nc21hLWNybC5zeW1h
dXRoLmNvbS9vZmZsaW5lY2EvZ3NtYS1yc3AyLXJvb3QtY2kxLmNybDAdBgNVHQ4E
FgQUgTcPUSXQsdQI1MOyMubSXnlb6/swCgYIKoZIzj0EAwIDSAAwRQIgIJdYsOMF
WziPK7l8nh5mu0qiRiVf25oa9ullG/OIASwCIQDqCmDrYf+GziHXBOiwJwnBaeBO
aFsiLzIEOaUuZwdNUw==
-----END CERTIFICATE-----
-----BEGIN CERTIFICATE-----
MIIB9zCCAZ2gAwIBAgIUSpBSCCDYPOEG/IFHUCKpZ2pIAQMwCgYIKoZIzj0EAwIw
QzELMAkGA1UEBhMCQ0gxGTAXBgNVBAoMEE9JU1RFIEZvdW5kYXRpb24xGTAXBgNV
BAMMEE9JU1RFIEdTTUEgQ0kgRzEwIBcNMjQwMTE2MjMxNzM5WhgPMjA1OTAxMDcy
MzE3MzhaMEMxCzAJBgNVBAYTAkNIMRkwFwYDVQQKDBBPSVNURSBGb3VuZGF0aW9u
MRkwFwYDVQQDDBBPSVNURSBHU01BIENJIEcxMFkwEwYHKoZIzj0CAQYIKoZIzj0D
AQcDQgAEvZ3s3PFC4NgrCcCMmHJ6DJ66uzAHuLcvjJnOn+TtBNThS7YHLDyHCa2v
7D+zTP+XTtgqgcLoB56Gha9EQQQ4xKNtMGswDwYDVR0TAQH/BAUwAwEB/zAQBgNV
HREECTAHiAVghXQFDjAXBgNVHSABAf8EDTALMAkGB2eBEgECAQAwHQYDVR0OBBYE
FEwnlnrSDBSzkelgHkHmBK1XwCIvMA4GA1UdDwEB/wQEAwIBBjAKBggqhkjOPQQD
AgNIADBFAiBVcywTj017jKpAQ+gwy4MqK2hQvzve6lkvQkgSP6ykHwIhAI0KFwCD
jnPbmcJsG41hUrWNlf+IcrMvFuYii0DasBNi
-----END CERTIFICATE-----
PEM
}

# ---- hex, base64 and TLV. OpenWrt has no base64, xxd or od to lean on. ----
# Input is split into short lines first: awk slows to a crawl on long ones.
text_to_hex() { hexdump -v -e '1/1 "%02X"'; }
hex_to_bytes() { # awk turns "414243" into the "\0101\0102..." printf wants
    sed 's/.\{64\}/&\n/g' | awk '
        BEGIN { for (i = 0; i < 256; i++) octal[sprintf("%02X", i)] = sprintf("\\0%03o", i) }
        { for (i = 1; i < length($0); i += 2) printf "%s", octal[substr($0, i, 2)]; print "" }' |
        while read -r bytes; do printf '%b' "$bytes"; done
}
# Names come from the operator: drop control characters, which could otherwise
# forge lines in the output or drive the terminal.
hex_to_text() { printf '%s' "$1" | hex_to_bytes | tr -d '\000-\037\177'; }

base64_to_hex() {
    tr -cd 'A-Za-z0-9+/=' | sed 's/.\{64\}/&\n/g' | awk '
        BEGIN {
            alphabet = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789+/"
            for (i = 0; i < 64; i++) value[substr(alphabet, i + 1, 1)] = i
            for (i = 0; i < 256; i++) hex[i] = sprintf("%02X", i)
        }
        {
            out = ""
            for (i = 1; i <= length($0); i += 4) {
                c = substr($0, i + 2, 1); d = substr($0, i + 3, 1)
                n = value[substr($0, i, 1)] * 262144 + value[substr($0, i + 1, 1)] * 4096 + value[c] * 64 + value[d]
                out = out hex[int(n / 65536)]
                if (c != "=" && c != "") out = out hex[int(n / 256) % 256]
                if (d != "=" && d != "") out = out hex[n % 256]
            }
            printf "%s", out
        }'
}
hex_to_base64() {
    sed 's/.\{60\}/&\n/g' | awk '
        BEGIN {
            alphabet = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789+/"
            for (i = 0; i < 256; i++) value[sprintf("%02X", i)] = i
        }
        function put(n) { out = out substr(alphabet, n + 1, 1) }
        {
            out = ""
            for (i = 1; i < length($0); i += 6) {
                left = length($0) - i + 1
                n = value[substr($0, i, 2)] * 65536 + value[substr($0, i + 2, 2)] * 256 + value[substr($0, i + 4, 2)]
                put(int(n / 262144)); put(int(n / 4096) % 64)
                if (left > 2) put(int(n / 64) % 64); else out = out "="
                if (left > 4) put(n % 64); else out = out "="
            }
            printf "%s", out
        }'
}

tlv() { # TAG VALUE... : one BER-TLV element
    local tag=$1 value size
    shift
    value=$(printf '%s' "$@")
    size=$((${#value} / 2))
    if [ $size -lt 128 ]; then printf '%s%02X%s' "$tag" $size "$value"
    elif [ $size -lt 256 ]; then printf '%s81%02X%s' "$tag" $size "$value"
    else printf '%s82%04X%s' "$tag" $size "$value"; fi
}

# Looks up nested elements:  tlv_get BF2D/A0/E3 <hex  prints the value of every
# E3 on its own line. Only the last level repeats. Fails if there is none.
tlv_get() {
    awk -v path="$1" '
        function number(s,  i, n) {
            for (i = 1; i <= length(s); i++) n = n * 16 + index("0123456789ABCDEF", substr(s, i, 1)) - 1
            return n
        }
        function header(s, p,  byte, n) { # sets tag, value, next_one
            tag = substr(s, p, 2); p += 2
            if (number(tag) % 32 == 31) do { byte = substr(s, p, 2); tag = tag byte; p += 2 } while (number(byte) >= 128 && p < length(s))
            n = number(substr(s, p, 2)); p += 2
            if (n > 128) { byte = n - 128; n = number(substr(s, p, 2 * byte)); p += 2 * byte }
            value = substr(s, p, 2 * n); next_one = p + 2 * n
        }
        {
            levels = split(path, want, "/"); data = $0; found = 0
            for (level = 1; level <= levels; level++) {
                hit = 0
                for (p = 1; p < length(data); p = next_one) {
                    header(data, p)
                    if (tag != want[level]) continue
                    if (level == levels) { print value; found = 1 } else { data = value; hit = 1; break }
                }
                if (level < levels && !hit) break
            }
        }
        END { exit !found }'
}
# The first value, or nothing:  field "$hex" 5A
field() { printf '%s\n' "$1" | tlv_get "$2" | head -n 1; }

swap_digits() { sed 's/\(.\)\(.\)/\2\1/g'; }
iccid_to_hex() { printf '%-20s' "$1" | tr ' ' F | swap_digits; }
hex_to_iccid() { printf '%s' "$1" | swap_digits | tr -d F; }

# ---- talking to the card ----
# Cuts a request into APDUs ("P1 P2 length data") of 120 bytes, which every
# modem accepts.
request_apdus() {
    sed 's/.\{240\}/&\n/g' | awk '
        length($0) { part[++n] = $0 }
        END { for (i = 1; i <= n; i++) printf "%s%02X%02X%s\n", i == n ? "91" : "11", (i - 1) % 256, length(part[i]) / 2, part[i] }'
}
# The same for a whole encrypted profile, which the card takes as a series of
# requests in the order of SGP.22 section 2.5.5. Reads a byte at a time, as a
# profile is far too long to keep taking substrings of.
profile_apdus() {
    sed 's/../&\n/g' | awk '
        function number(s) { return (index(digits, substr(s, 1, 1)) - 1) * 16 + index(digits, substr(s, 2, 1)) - 1 }
        function byte(  b) { if ((getline b) <= 0 || b == "") { print "damaged"; exit 1 } at++; return b }
        function header(  b, n) { # sets tag, size, raw
            tag = raw = byte()
            if (number(tag) % 32 == 31) do { b = byte(); tag = tag b; raw = raw b } while (number(b) >= 128)
            b = byte(); raw = raw b; size = number(b)
            if (size > 128) { n = size - 128; size = 0; while (n-- > 0) { b = byte(); raw = raw b; size = size * 256 + number(b) } }
        }
        function send(p1, data) { printf "%s%02X%02X%s\n", p1, block++ % 256, length(data) / 2, data }
        function put(data) { buffer = buffer data; while (length(buffer) > 240) { send("11", substr(buffer, 1, 240)); buffer = substr(buffer, 241) } }
        function finish() { send("91", buffer); buffer = ""; block = 0 }
        function copy(  n) { n = size; put(raw); while (n-- > 0) put(byte()); finish() }
        function check(ok) { if (!ok) { print "damaged"; exit 1 } }
        BEGIN {
            digits = "0123456789ABCDEF"
            header(); check(tag == "BF36"); end = at + size; put(raw)
            header(); check(tag == "BF23"); copy()
            while (at < end) {
                header(); check(tag ~ /^A[0-3]$/)
                if (tag == "A0" || tag == "A2") { copy(); continue }
                stop = at + size; put(raw); finish()
                while (at < stop) { header(); copy() }
            }
        }'
}

card_send() { # APDU : sets DATA and SW
    local reply
    if [ "$CARD_MODE" = CGLA ]; then reply=$(at "AT+CGLA=$CHANNEL,${#1},\"$1\"")
    else reply=$(at "AT+CSIM=${#1},\"$1\""); fi
    DATA=$(printf '%s\n' "$reply" | tr -d '\r' |
        sed -n 's/^.*+C[GS][LI][AM]: *[0-9]* *, *"\{0,1\}\([0-9A-Fa-f]*\).*$/\1/p' | head -n 1 | tr 'a-f' 'A-F')
    [ "${#DATA}" -ge 4 ] || { SW=; DATA=; return 1; }
    SW=${DATA#"${DATA%????}"}
    DATA=${DATA%????}
}
card_apdu() { # class, rest of the APDU : sets DATA, including what follows a 61xx
    local all
    card_send "$1$2" || return 1
    case $SW in 6C??) card_send "$1${2%??}${SW#6C}" || return 1 ;; esac
    all=$DATA
    while :; do case $SW in
        61??) card_send "${READ_CLASS}C00000${SW#61}" || return 1; all=$all$DATA ;;
        *) break ;;
    esac; done
    DATA=$all
    case $SW in 9???) return 0 ;; esac
    return 1
}
card_request() { # REQUEST : sets RESPONSE
    local line answer=
    printf '%s' "$1" | request_apdus >"$DIR/apdus"
    while read -r line; do
        card_apdu "$DATA_CLASS" "E2$line" </dev/null || die "The eSIM card did not accept a request (${SW:-no answer from the modem})"
        answer=$answer$DATA
    done <"$DIR/apdus"
    RESPONSE=$answer
}

set_channel() { # channels 4 and up are written differently (ISO 7816-4)
    CHANNEL=$1
    if [ "$1" -lt 4 ]; then READ_CLASS=$(printf %02X "$1"); DATA_CLASS=$(printf %02X $((128 + $1)))
    else READ_CLASS=$(printf %02X $((64 + $1 - 4))); DATA_CLASS=$(printf %02X $((192 + $1 - 4))); fi
}
card_try_open() {
    local aid
    for aid in $ISD_R; do
        CARD_MODE=CGLA
        CHANNEL=$(at "AT+CCHO=\"$aid\"" | tr -d '\r' | sed -n 's/^.*+CCHO: *\([0-9]\{1,2\}\).*$/\1/p' | head -n 1)
        [ -z "$CHANNEL" ] || { set_channel "$CHANNEL"; return 0; }
    done
    # A modem without AT+CCHO: open and select by hand.
    CARD_MODE=CSIM
    for aid in $ISD_R; do
        set_channel 0
        if card_apdu 00 7000000001 && [ ${#DATA} -eq 2 ] && [ "$DATA" != 00 ]; then
            set_channel $((0x$DATA))
            card_apdu "$READ_CLASS" "A4040010$aid" && return 0
            card_close
        fi
    done
    CHANNEL=
    return 1
}
card_open() {
    local stale
    CHANNEL=
    command -v gl_modem >/dev/null || die "This router has no GL.iNet modem tool (gl_modem), so its SIM slot cannot be reached"
    card_try_open && return 0
    # An interrupted run may have left the card's few channels open.
    for stale in 1 2 3; do at "AT+CCHC=$stale" >/dev/null; done
    card_try_open || die "No eSIM card found in the SIM slot. Ordinary SIM cards cannot store eSIM profiles"
}
card_close() {
    [ -n "$CHANNEL" ] || return 0
    if [ "$CARD_MODE" = CGLA ]; then at "AT+CCHC=$CHANNEL" >/dev/null
    else card_send "007080$(printf %02X "$CHANNEL")00"; fi
    CHANNEL=
}

# ---- talking to the download server ----
parse_activation_code() { # sets SERVER, MATCHING_ID, NEEDS_CONFIRMATION
    local code=$1 version oid flag extra
    case $code in [Ll][Pp][Aa]:*) code=${code#????} ;; esac
    IFS='$' read -r version SERVER MATCHING_ID oid flag extra <<CODE
$code
CODE
    [ "$version" = 1 ] && [ -z "$extra" ] || return 1
    NEEDS_CONFIRMATION=; [ "$flag" != 1 ] || NEEDS_CONFIRMATION=1
    printf '%s\n' "$SERVER" | grep -Eq '^([A-Za-z0-9]([A-Za-z0-9-]{0,61}[A-Za-z0-9])?\.)+[A-Za-z0-9-]{2,63}(:[0-9]{1,5})?$' || return 1
    printf '%s\n' "$MATCHING_ID" | grep -Eq '^[A-Za-z0-9._-]{0,255}$'
}

validate_esim() { # ACTION
    local name value
    INVALID=0
    for name in $ESIM_SETTINGS; do
        eval "value=\$$name"
        [ "$(printf '%s' "$value" | tr -d '\000-\037\177')" = "$value" ] || bad "$name must be a single line of text"
    done
    case $1 in
        add)
            parse_activation_code "$ESIM_CODE" || bad "That is not an eSIM activation code. It looks like LPA:1\$server.example.com\$CODE"
            case $ESIM_CONFIRMATION in *[!\ -~]*) bad "The confirmation code has unusual characters" ;; esac ;;
        enable|disable|delete|rename)
            printf '%s\n' "$ESIM_ICCID" | grep -Eq '^[0-9]{18,20}$' || bad "Give the profile's ICCID: 18 to 20 digits, as in the list of profiles" ;;
    esac
    [ "$1" != rename ] || [ "$(byte_length "$ESIM_NAME")" -le 64 ] || bad "The name is longer than 64 bytes"
    [ "$INVALID" -eq 0 ]
}

# curl as OpenWrt 22.03 and later build it (with mbedTLS) cannot read GSMA
# certificates, not even to ignore them. GNU wget uses OpenSSL, which can.
find_wget() {
    for WGET in wget-ssl wget /usr/libexec/wget-ssl; do
        "$WGET" --version 2>/dev/null | grep -q '+ssl' && return 0
    done
    return 1
}
need_wget() {
    find_wget && return 0
    opkg_install wget-ssl ca-bundle
    find_wget || die "wget-ssl does not work on this router, and eSIM downloads need it"
}
server_call() { # SERVER FUNCTION JSON : leaves the answer in reply.json
    local failed=0 status
    SERVER_ERROR=
    find_wget || { SERVER_ERROR="wget-ssl is not installed yet"; return 1; }
    [ -e "$DIR/roots.pem" ] || { cat /etc/ssl/certs/ca-certificates.crt 2>/dev/null; gsma_roots; } >"$DIR/roots.pem"
    printf '%s' "$3" >"$DIR/request.json"
    rm -f "$DIR/reply.json"
    set -- "$1" "$2" "--ca-certificate=$DIR/roots.pem"
    ! is_on "$ESIM_UNVERIFIED" || set -- "$1" "$2" --no-check-certificate
    "$WGET" -nv -S -t 1 -T 60 --max-redirect=0 "$3" -U gsma-rsp-lpad \
        --header='X-Admin-Protocol: gsma/rsp/v2.2.0' --header='Content-Type: application/json' \
        --post-file="$DIR/request.json" -O "$DIR/reply.json" \
        "https://$1/gsma/rsp2/es9plus/$2" >"$DIR/wget.log" 2>&1 </dev/null || failed=$?
    case $failed in
        0) return 0 ;;
        4) SERVER_ERROR="Could not reach $1. Does the router have internet access?" ;;
        5) SERVER_ERROR="The certificate of $1 could not be verified. ESIM_UNVERIFIED=1 skips this check; the card still checks the server itself" ;;
        *)
            status=$(sed -n 's/^ *HTTP\/[0-9.]* \([0-9]*\).*/\1/p' "$DIR/wget.log" | tail -n 1)
            SERVER_ERROR="$1 answered with HTTP status ${status:-unknown}" ;;
    esac
    return 1
}
reply() { jsonfilter -i "$DIR/reply.json" -e "@.$1" 2>/dev/null; }
reply_hex() { reply "$1" | base64_to_hex; }
server_reason() {
    local status='header.functionExecutionStatus.statusCodeData' subject reason
    subject=$(reply "$status.subjectCode"); reason=$(reply "$status.reasonCode")
    case "$subject $reason" in
        '8.1 4.8') echo "the card does not have enough free space" ;;
        '8.1.1 3.8'|'8.1.1 3.1'|'8.2.1 3.1') echo "this profile is reserved for a different eSIM card" ;;
        '8.2 1.2') echo "the operator has not released this profile yet" ;;
        '8.2 3.7'|'8.2.5 3.7') echo "no profile is available any more" ;;
        '8.2.5 4.3') echo "the operator has no profile for this card or device" ;;
        '8.2.6 3.8'|'8.2.6 3.3') echo "the activation code is wrong or has already been used" ;;
        '8.2.7 2.2') echo "a confirmation code is needed" ;;
        '8.2.7 3.8') echo "the confirmation code is wrong" ;;
        '8.2.7 6.4'|'8.8.5 6.4') echo "there were too many attempts; ask the operator for a new code" ;;
        '8.8.5 4.10'|'8.8.5 4.1') echo "the activation code has expired" ;;
        '8.8.2 3.1'|'8.8.4 3.7'|'8.11.1 3.9') echo "the server does not accept this kind of card" ;;
        *) echo "$(reply "$status.message" | tr -d '\000-\037\177') (subject ${subject:-unknown}, reason ${reason:-unknown})" ;;
    esac
}
download_step() { # FUNCTION JSON FIELD... : a server call that must return these fields
    local name
    server_call "$SERVER" "$1" "$2" || download_failed "$SERVER_ERROR"
    case $(reply header.functionExecutionStatus.status) in
        Executed-Success|Executed-WithWarning) ;;
        *) download_failed "The operator's server refused: $(server_reason)" ;;
    esac
    shift 2
    for name in "$@"; do [ -n "$(reply "$name")" ] || download_failed "The server sent an incomplete answer"; done
}
# Tells the card and the server to drop the download, so that the activation
# code can be used again.
download_failed() {
    fail "$1"
    if [ -n "$TRANSACTION" ] && ( card_request "$(tlv BF41 "$(tlv 80 "$TRANSACTION")" "$(tlv 81 "${2:-7F}")")" &&
        server_call "$SERVER" cancelSession "{\"transactionId\":\"$TRANSACTION_ID\",\"cancelSessionResponse\":\"$(printf '%s' "$RESPONSE" | hex_to_base64)\"}" ) >/dev/null 2>&1
    then info "The download was cancelled"; fi
    die "No profile was installed"
}

# ---- actions ----
find_profile() { # ICCID : sets STATE to 01 if it is on or 00 if it is off
    local profile
    card_request BF2D095C075A9F7090919295
    for profile in $(printf '%s\n' "$RESPONSE" | tlv_get BF2D/A0/E3); do
        [ "$(hex_to_iccid "$(field "$profile" 5A)")" = "$1" ] || continue
        STATE=$(field "$profile" 9F70)
        return 0
    done
    die "There is no profile $1 on this card"
}

# Tab-separated, for the app as well as for --esim list.
esim_list() {
    local profile state
    card_request BF3E035C015A
    echo "eid=$(field "$RESPONSE" BF3E/5A)"
    card_request BF2200
    profile=$(field "$RESPONSE" BF22/84); profile=$(field "$profile" 82)
    echo "free=$((0x${profile:-0}))"
    card_request BF2D095C075A9F7090919295
    for profile in $(printf '%s\n' "$RESPONSE" | tlv_get BF2D/A0/E3); do
        state=off; [ "$(field "$profile" 9F70)" != 01 ] || state=on
        printf 'profile=%s\t%s\t%s\t%s\t%s\n' "$(hex_to_iccid "$(field "$profile" 5A)")" $state \
            "$(hex_to_text "$(field "$profile" 91)")" "$(hex_to_text "$(field "$profile" 92)")" "$(hex_to_text "$(field "$profile" 90)")"
    done
    card_request BF2800
    echo "pending=$(printf '%s\n' "$RESPONSE" | tlv_get BF28/A0/BF2F | grep -c .)"
}

esim_add() {
    local challenge info tac signed certificate metadata confirmation total sent shown line result reason
    parse_activation_code "$ESIM_CODE"
    [ -z "$NEEDS_CONFIRMATION" ] || [ -n "$ESIM_CONFIRMATION" ] ||
        die "This activation code needs a confirmation code from the operator as well"
    TRANSACTION=
    need_wget

    info "Contacting $SERVER"
    card_request BF2E00; challenge=$(field "$RESPONSE" BF2E/80 | hex_to_base64)
    card_request BF2000; info=$(printf '%s' "$RESPONSE" | hex_to_base64)
    download_step initiateAuthentication "{\"smdpAddress\":\"$SERVER\",\"euiccChallenge\":\"$challenge\",\"euiccInfo1\":\"$info\"}" \
        transactionId serverSigned1 serverSignature1 euiccCiPKIdToBeUsed serverCertificate
    TRANSACTION_ID=$(reply transactionId | tr -cd '0-9A-Za-z-')
    signed=$(reply_hex serverSigned1)
    TRANSACTION=$(field "$signed" 30/80)
    [ -n "$TRANSACTION" ] && [ -n "$TRANSACTION_ID" ] || download_failed "The server sent an incomplete answer"

    # The model part of the IMEI: some operators only serve certain devices.
    # The part that identifies this one stays here.
    tac=$(at AT+GSN | grep -Eo '[0-9]{15}' | head -n 1 | cut -c1-8 | swap_digits)
    card_request "$(tlv BF38 "$signed" "$(reply_hex serverSignature1)" "$(reply_hex euiccCiPKIdToBeUsed)" "$(reply_hex serverCertificate)" \
        "$(tlv A0 "${MATCHING_ID:+$(tlv 80 "$(printf '%s' "$MATCHING_ID" | text_to_hex)")}" "$(tlv A1 "$(tlv 80 "${tac:-35290611}")" A100)")")"
    [ -n "$(field "$RESPONSE" BF38/A0)" ] ||
        download_failed "The eSIM card does not trust this server (code $(field "$RESPONSE" BF38/A1/02))"
    ok "The card and the server recognise each other"

    download_step authenticateClient "{\"transactionId\":\"$TRANSACTION_ID\",\"authenticateServerResponse\":\"$(printf '%s' "$RESPONSE" | hex_to_base64)\"}" \
        profileMetadata smdpSigned2 smdpSignature2 smdpCertificate
    metadata=$(reply_hex profileMetadata); metadata=$(field "$metadata" BF25)
    signed=$(reply_hex smdpSigned2); certificate=$(reply_hex smdpCertificate)
    ICCID=$(hex_to_iccid "$(field "$metadata" 5A)")
    info "Profile: $(hex_to_text "$(field "$metadata" 91)") $(hex_to_text "$(field "$metadata" 92)") ($ICCID)"
    confirmation=
    case $(field "$signed" 30/01) in ''|00) ;; *)
        [ -n "$ESIM_CONFIRMATION" ] || download_failed "The operator asks for a confirmation code as well" 00
        confirmation=$(printf '%s' "$ESIM_CONFIRMATION" | sha256sum | cut -c1-64 | tr 'a-f' 'A-F')
        confirmation=$(tlv 04 "$(printf '%s%s' "$confirmation" "$TRANSACTION" | hex_to_bytes | sha256sum | cut -c1-64 | tr 'a-f' 'A-F')") ;;
    esac
    card_request "$(tlv BF21 "$signed" "$(reply_hex smdpSignature2)" "$confirmation" "$certificate")"
    [ -n "$(field "$RESPONSE" BF21/A0)" ] ||
        download_failed "The eSIM card refused to prepare the download (code $(field "$RESPONSE" BF21/A1/02))"

    info "Downloading the profile"
    download_step getBoundProfilePackage "{\"transactionId\":\"$TRANSACTION_ID\",\"prepareDownloadResponse\":\"$(printf '%s' "$RESPONSE" | hex_to_base64)\"}" \
        boundProfilePackage
    reply boundProfilePackage | base64_to_hex | profile_apdus >"$DIR/profile"
    grep -q . "$DIR/profile" && ! grep -q damaged "$DIR/profile" || download_failed "The downloaded profile is damaged"

    total=$(wc -l <"$DIR/profile"); sent=0; shown=0; result=
    info "Installing it on the card. Keep the router on"
    while read -r line; do
        # Not download_failed: once loading starts, the card reports the result.
        card_apdu "$DATA_CLASS" "E2$line" </dev/null || die "The card stopped during the installation (${SW:-no answer from the modem}). Look at the list of profiles before you try again"
        result=$result$DATA
        sent=$((sent + 1))
        if [ $((sent * 100 / total)) -ge $((shown + 20)) ]; then shown=$((sent * 100 / total)); info "Installing: $shown%"; fi
        # The card answers early when something is wrong.
        case $result in BF37*) break ;; esac
    done <"$DIR/profile"
    rm -f "$DIR/profile" "$DIR/reply.json"
    TRANSACTION=

    if [ -z "$(printf '%s\n' "$result" | tlv_get BF37/BF27/A2/A0)" ]; then
        reason=$(field "$result" BF37/BF27/A2/A1/81)
        send_notifications || :
        case $reason in
            09) die "This profile is already on the card" ;;
            0A) die "The card does not have enough free space" ;;
            *) die "The card could not install the profile (step $(field "$result" BF37/BF27/A2/A1/80), reason ${reason:-unknown})" ;;
        esac
    fi
    ok "Installed"
    echo "installed=$ICCID"
    send_notifications || :
}

# The operator expects to be told about every change. What cannot be sent stays
# on the card for the next time.
send_notifications() {
    local item seq server waiting=0 sent=0
    SERVER_ERROR=
    card_request BF2800
    for item in $(printf '%s\n' "$RESPONSE" | tlv_get BF28/A0/BF2F); do
        seq=$(field "$item" 80); server=$(hex_to_text "$(field "$item" 0C)")
        card_request "$(tlv BF2B "$(tlv A0 "$(tlv 80 "$seq")")")"
        item=$(field "$RESPONSE" BF2B/A0)
        if [ -n "$item" ] && parse_activation_code "1\$$server" &&
            server_call "$server" handleNotification "{\"pendingNotification\":\"$(printf '%s' "$item" | hex_to_base64)\"}"
        then
            card_request "$(tlv BF30 "$(tlv 80 "$seq")")"
            sent=$((sent + 1))
        else
            waiting=$((waiting + 1))
        fi
    done
    [ $sent -eq 0 ] || ok "Told the operator about $sent change(s)"
    [ $waiting -eq 0 ] && return 0
    warn "$waiting message(s) to the operator could not be sent. $SERVER_ERROR"
    info "They stay on the card and go out with the next change"
    return 1
}

switch_profile() { # BF31 or BF32
    local wanted current try
    card_request "$(tlv "$1" "$(tlv A0 "$(tlv 5A "$(iccid_to_hex "$ESIM_ICCID")")")" 8101FF)"
    case $(field "$RESPONSE" "$1/80") in
        00) ;;
        03) die "The operator's rules do not allow this" ;;
        05) die "The card is busy. Try again in a minute" ;;
        *) die "The card refused (code $(field "$RESPONSE" "$1/80"))" ;;
    esac
    # The card restarts now, and the modem has to read it again.
    CHANNEL=
    info "Restarting the modem's SIM"
    sleep 3
    at AT+CFUN=0 >/dev/null; sleep 2; at AT+CFUN=1 >/dev/null
    wanted=01; [ "$1" = BF31 ] || wanted=00
    for try in 1 2 3 4 5 6 7 8 9 10; do
        sleep 2
        # In a subshell, as card_open ends the script when it fails.
        current=$(trap card_close EXIT; { card_open; find_profile "$ESIM_ICCID"; } >/dev/null; echo "$STATE")
        [ "$current" != $wanted ] || break
        current=
    done
    [ -n "$current" ] || die "The card did not confirm the change. Turn the router off and on, then look at the list of profiles"
}

esim_enable() {
    find_profile "$ESIM_ICCID"
    [ "$STATE" != 01 ] || { ok "That profile is already on"; return 0; }
    switch_profile BF31
    ok "Profile $ESIM_ICCID is on. The router may need a minute to go online"
    card_open; send_notifications || :
}
esim_disable() {
    find_profile "$ESIM_ICCID"
    [ "$STATE" = 01 ] || { ok "That profile is already off"; return 0; }
    switch_profile BF32
    ok "Profile $ESIM_ICCID is off"
    card_open; send_notifications || :
}
esim_delete() {
    find_profile "$ESIM_ICCID"
    [ "$STATE" != 01 ] || die "That profile is on. Turn it off before you delete it"
    card_request "$(tlv BF33 "$(tlv 5A "$(iccid_to_hex "$ESIM_ICCID")")")"
    case $(field "$RESPONSE" BF33/80) in
        00) ok "Profile $ESIM_ICCID was deleted" ;;
        03) die "The operator's rules do not allow this profile to be deleted" ;;
        *) die "The card refused (code $(field "$RESPONSE" BF33/80))" ;;
    esac
    send_notifications || :
}
esim_rename() {
    card_request "$(tlv BF29 "$(tlv 5A "$(iccid_to_hex "$ESIM_ICCID")")" "$(tlv 90 "$(printf '%s' "$ESIM_NAME" | text_to_hex)")")"
    case $(field "$RESPONSE" BF29/80) in
        00) ok "Renamed" ;;
        01) die "There is no profile $ESIM_ICCID on this card" ;;
        *) die "The card refused (code $(field "$RESPONSE" BF29/80))" ;;
    esac
}
esim_sync() {
    need_wget
    send_notifications || die "Some messages are still waiting"
    ok "The operators are up to date"
}

do_esim() { # ACTION
    case " $ESIM_ACTIONS " in *" $1 "*) ;; *) die "Unknown eSIM action: $1" ;; esac
    validate_esim "$1" || die "Nothing was changed"
    CHANNEL=
    trap card_close EXIT
    trap 'exit 1' INT TERM HUP
    card_open
    "esim_$1"
}

# ------------------------------------------------------------------- abort ---
# Closing the SSH connection does not stop what it started, so a cancelled run
# would carry on by itself, up to and including the firmware flash.
do_abort() {
    local pid command stopped= config
    for pid in /proc/[0-9]*; do
        command=$(tr '\0' ' ' 2>/dev/null <"$pid/cmdline")
        case $command in
            *"--on-router $DIR apply "*|*"--on-router $DIR firmware "*|*"--on-router $DIR esim "*)
                kill "${pid#/proc/}" 2>/dev/null && stopped=1 ;;
        esac
    done
    [ -n "$stopped" ] || return 0
    # Drop the half-finished step's changes, or a later commit would save them.
    for config in wireless network firewall dhcp system openvpn uhttpd; do uci revert $config 2>/dev/null; done
    info "Stopped the step that was still running on the router"
}

# ---------------------------------------------------------------- firmware ---
do_firmware() {
    local image="$DIR/firmware.bin" free size
    if [ ! -s "$image" ]; then
        case $FIRMWARE in
            http://*|https://*) ;;
            *) die "FIRMWARE must be an http(s) address or a local file" ;;
        esac
        free=$(df -k /tmp | awk 'END { print $4 }')
        [ "$free" -ge 20000 ] || die "Only $((free / 1024)) MB free in /tmp, not enough for a firmware image"
        info "Downloading $FIRMWARE"
        [ -n "$DRY_RUN" ] || fetch "$FIRMWARE" "$image" || die "The firmware download failed"
    fi
    if [ -n "$DRY_RUN" ]; then info "Would check and flash the image"; return 0; fi
    size=$(wc -c <"$image")
    [ "$size" -ge 1000000 ] || die "The firmware file is only $size bytes"
    if [ -n "$FIRMWARE_SHA256" ]; then
        echo "$(printf '%s' "$FIRMWARE_SHA256" | tr 'A-F' 'a-f')  $image" | sha256sum -c >/dev/null 2>&1 ||
            die "The firmware does not match FIRMWARE_SHA256"
        ok "Checksum matches"
    fi
    run sysupgrade -T "$image" || die "This image is not valid for this router. Nothing was flashed"
    ok "Image accepted"
    if is_on "$FIRMWARE_KEEP_SETTINGS"; then set --; else set -- -n; fi
    # Out of DIR, which may be removed while sysupgrade still reads the image.
    mv "$image" /tmp/mudi-firmware.bin && image=/tmp/mudi-firmware.bin || die "Could not move the image"
    info "Flashing. The router reboots by itself: do not cut its power"
    detach sysupgrade "$@" "$image"
}

# Run something that will cut the SSH connection it was started from.
detach() {
    ( trap '' HUP; sleep 2; "$@" ) </dev/null >"$DIR/detached.log" 2>&1 &
}

# ----------------------------------------------------------------- restart ---
do_restart() {
    if [ -n "$DRY_RUN" ]; then info "Would restart the network"; return 0; fi
    rm -f "$DIR/restarted"
    info "Restarting the network; this connection may drop"
    detach restart_services
}
restart_services() {
    local service marker
    /etc/init.d/network restart
    sleep 3
    for service in dnsmasq odhcpd firewall; do
        [ -x /etc/init.d/$service ] && /etc/init.d/$service restart
    done
    uget openvpn.mudi >/dev/null && /etc/init.d/openvpn restart
    wifi reload
    # Normally the check that follows removes the uploaded settings. If nobody
    # reconnects for it, remove them here: they include passwords.
    marker=$(date +%s).$$
    echo "$marker" >"$DIR/restarted"
    sleep "$EXPIRY"
    [ "$(cat "$DIR/restarted" 2>/dev/null)" != "$marker" ] || rm -rf "$DIR"
}

# ------------------------------------------------------------------ verify ---
check() { # label expected actual
    if [ "$2" = "$3" ]; then ok "$1: $3"; else fail "$1: expected '$2', found '$3'"; FAILED=$((FAILED + 1)); fi
}
lower() { printf '%s' "$1" | tr 'A-F' 'a-f'; }

do_verify() {
    local band iface radio name server waited=0
    FAILED=0
    while [ ! -e "$DIR/restarted" ] && [ -e "$DIR/detached.log" ] && [ $waited -lt 60 ]; do
        sleep 1; waited=$((waited + 1))
    done

    for band in 24 5; do
        name=$(band_name $band)
        if iface=$(ap_for $band); then
            if [ -n "$WIFI_SSID" ]; then
                check "$name network name" "$(ssid_for $band)" "$(uget "wireless.$iface.ssid")"
                if [ "$(uget "wireless.$iface.key")" = "$WIFI_PASSWORD" ]; then ok "$name password set"
                else fail "$name password was not set"; FAILED=$((FAILED + 1)); fi
                case $(uget "wireless.$iface.encryption") in
                    psk2*|sae*) ok "$name encryption: $(uget "wireless.$iface.encryption")" ;;
                    *) fail "$name encryption is weak"; FAILED=$((FAILED + 1)) ;;
                esac
            fi
            if [ $band = 24 ]; then name=$WIFI_MAC_24; else name=$WIFI_MAC_5; fi
            [ -z "$name" ] || check "$(band_name $band) MAC" "$(lower "$name")" "$(lower "$(uget "wireless.$iface.macaddr")")"
        fi
        radio=$(radio_for $band) || continue
        if [ $band = 24 ]; then set -- "$RADIO_24" "$TXPOWER_24"; else set -- "$RADIO_5" "$TXPOWER_5"; fi
        case $1 in
            on) check "$(band_name $band) radio disabled" 0 "$(uget "wireless.$radio.disabled")" ;;
            off) check "$(band_name $band) radio disabled" 1 "$(uget "wireless.$radio.disabled")" ;;
        esac
        [ -z "$2" ] || check "$(band_name $band) power" "$2" "$(uget "wireless.$radio.txpower")"
    done

    if [ -n "$WAN_MAC" ]; then
        check "WAN MAC" "$(lower "$WAN_MAC")" "$(lower "$(uget network.wan.macaddr)")"
        name=$(cat "/sys/class/net/$(wan_device)/address" 2>/dev/null)
        [ -z "$name" ] || check "WAN MAC in use" "$(lower "$WAN_MAC")" "$name"
    fi
    if [ -n "$ROUTER_NAME" ]; then
        check "Hostname" "$ROUTER_NAME" "$(uget "system.@system[0].hostname")"
        check "Hostname in use" "$ROUTER_NAME" "$(cat /proc/sys/kernel/hostname)"
    fi
    if [ -n "$DNS" ]; then
        check "Provider DNS ignored" 1 "$(uget "dhcp.@dnsmasq[0].noresolv")"
        for server in $DNS; do
            case " $(uget "dhcp.@dnsmasq[0].server") " in
                *" $server "*) ok "DNS server $server" ;;
                *) fail "DNS server $server is not set"; FAILED=$((FAILED + 1)) ;;
            esac
        done
    fi
    if is_on "$DISABLE_IPV6"; then
        check "IPv6 disabled in the kernel" 1 "$(cat /proc/sys/net/ipv6/conf/all/disable_ipv6 2>/dev/null || echo 1)"
    fi
    if is_on "$BLOCK_WAN"; then
        check "Inbound WAN traffic" DROP "$(uget "firewall.$(wan_zone).input")"
    fi
    if [ -n "$TTL" ]; then
        if uses_fw4; then
            nft list chain inet fw4 mudi_ttl 2>/dev/null | grep -q "ip ttl set $TTL"
        else
            iptables -t mangle -S MUDI_TTL 2>/dev/null | grep -q -- "--ttl-set $TTL"
        fi && ok "TTL rule active: $TTL" || { fail "The TTL rule is not active"; FAILED=$((FAILED + 1)); }
    fi
    for name in $(packages_to_remove | tr ' ' '\n' | sort -u); do
        if pkg_installed "$name"; then fail "$name is still installed"; FAILED=$((FAILED + 1)); fi
    done
    [ -z "$REMOVE_PACKAGES" ] || ok "Checked the removed packages"
    if is_on "$INSTALL_LUCI"; then
        if pkg_installed luci; then ok "LuCI installed"; else fail "LuCI is missing"; FAILED=$((FAILED + 1)); fi
    fi
    if [ -n "$VPN_CONFIG" ]; then
        if uget network.mudi_wg >/dev/null || uget network.mudi_ovpn >/dev/null; then ok "VPN configured"
        else fail "The VPN is not configured"; FAILED=$((FAILED + 1)); fi
        if is_on "$VPN_KILL_SWITCH"; then
            # Ask the running firewall, not the config: this one has to be real.
            if uses_fw4; then nft list ruleset 2>/dev/null; else iptables -S zone_lan_forward 2>/dev/null; fi |
                grep -q "Mudi VPN kill switch" && ok "VPN kill switch active" ||
                { fail "The VPN kill switch is not active in the firewall"; FAILED=$((FAILED + 1)); }
        fi
    fi
    if [ -n "$BLUE_MERLE" ]; then
        if pkg_installed blue-merle; then ok "Blue-merle installed"; else fail "Blue-merle is missing"; FAILED=$((FAILED + 1)); fi
    fi

    [ $FAILED -eq 0 ] || die "$FAILED setting(s) did not take effect"
    ok "Every requested setting is in place"
}

# Current settings as key=value lines, for --show and for the app.
do_dump() {
    local band iface radio name value
    echo "model=$(cat /tmp/sysinfo/model 2>/dev/null)"
    echo "firmware=$(cat /etc/glversion 2>/dev/null || sed -n "s/^DISTRIB_RELEASE='\(.*\)'/OpenWrt \1/p" /etc/openwrt_release)"
    for band in 24 5; do
        if radio=$(radio_for $band); then
            if [ "$(uget "wireless.$radio.disabled")" = 1 ]; then echo "radio_$band=off"; else echo "radio_$band=on"; fi
            echo "txpower_$band=$(uget "wireless.$radio.txpower")"
        fi
        if iface=$(ap_for $band); then
            echo "ssid_$band=$(uget "wireless.$iface.ssid")"
            echo "hidden_$band=$(uget "wireless.$iface.hidden")"
            value=$(uget "wireless.$iface.macaddr")
            echo "mac_$band=$value"
        fi
    done
    value=$(uget network.wan.macaddr) || value=$(cat "/sys/class/net/$(wan_device)/address" 2>/dev/null)
    echo "wan_mac=$value"
    echo "hostname=$(uget "system.@system[0].hostname")"
    value=
    if is_on "$(uget "dhcp.@dnsmasq[0].noresolv")"; then
        for name in $(uget "dhcp.@dnsmasq[0].server"); do case $name in /*) ;; *) value="$value $name" ;; esac; done
    elif [ "$(uget network.wan.peerdns)" = 0 ]; then
        value=$(uget network.wan.dns)
    fi
    echo "dns=${value# }"
    if [ "$(cat /proc/sys/net/ipv6/conf/all/disable_ipv6 2>/dev/null)" = 1 ]; then echo ipv6_disabled=1; else echo ipv6_disabled=0; fi
    case $(uget "firewall.$(wan_zone).input") in DROP|REJECT) echo wan_blocked=1 ;; *) echo wan_blocked=0 ;; esac
    value=$(sed -n 's/.* ip ttl set \([0-9]*\).*/\1/p' /etc/nftables.d/90-mudi-ttl.nft 2>/dev/null)
    [ -n "$value" ] || value=$(sed -n 's/.*-j \$2 \$3 \([0-9]*\).*/\1/p' /etc/firewall.ttl 2>/dev/null)
    echo "ttl=$value"
    if pkg_installed luci; then echo luci=1; else echo luci=0; fi
    if pkg_installed blue-merle; then echo blue_merle=1; else echo blue_merle=0; fi
    if uget network.mudi_wg >/dev/null; then echo vpn=wireguard
    elif uget network.mudi_ovpn >/dev/null; then echo vpn=openvpn; else echo vpn=; fi
    value=
    for name in $PACKAGE_GROUPS; do
        for iface in $(group_packages "$name"); do
            if pkg_installed "$iface"; then value="$value $name"; break; fi
        done
    done
    echo "vendor_packages=${value# }"
}

router_main() { # DIR ACTION [STEP]
    local step
    DIR=$1
    for step in $SETTINGS $ESIM_SETTINGS; do eval "$step="; done
    # shellcheck disable=SC1091
    [ ! -e "$DIR/config" ] || . "$DIR/config" || die "Could not read the settings"
    command -v uci >/dev/null || die "This is not an OpenWrt or GL.iNet router (no uci)"
    case $2 in dump) do_dump; return ;; abort) do_abort; return ;; esim) do_esim "$3"; return ;; esac
    validate || die "The settings are not valid. Nothing was changed"
    case $2 in
        validate) ok "Settings are valid" ;;
        steps) for step in $STEPS; do wanted "$step" && echo "$step"; done; return 0 ;;
        apply)
            for step in ${3:-$STEPS}; do
                case " $STEPS " in *" $(echo $step) "*) ;; *) die "Unknown step: $step" ;; esac
                wanted "$step" || continue
                info "Step: $step"
                "step_$step"
                ok "$step done"
            done ;;
        firmware) do_firmware ;;
        restart) do_restart ;;
        verify) do_verify ;;
        *) die "Unknown action: $2" ;;
    esac
}

# ============================================================================
#  Computer side
# ============================================================================

usage() {
    cat <<'EOF'
Configure a GL.iNet Mudi (or another GL.iNet / OpenWrt router) over SSH.

Usage: mudi-configure.sh [options]

  -c, --config FILE     read settings from FILE (see --init)
  -s, --set NAME=VALUE  set one setting; repeat as needed, wins over the file
  -r, --router HOST     router address              (default 192.168.8.1)
  -p, --port PORT       SSH port                    (default 22)
  -i, --identity FILE   SSH private key             (default: ask for password)

  --init                print a sample settings file and exit
  --show                print the router's current settings and exit
  --verify              only check that the settings are in place
  --dry-run             print the commands without changing anything
  --step NAME[,NAME]    only run these steps
  --no-backup           do not save the router's /etc/config first
  -y, --yes             do not ask for confirmation
  -h, --help            this text

eSIM card in the router's SIM slot:

  --esim list                 show the card and its profiles
  --esim add [CODE]           install a profile; asks for the activation code
                              if you leave it out. Put it in 'single quotes'
  --esim enable ICCID         switch to this profile
  --esim disable ICCID        switch it off
  --esim delete ICCID         remove it for good
  --esim rename ICCID NAME    give it a name of your own
  --esim sync                 send messages the operators still have to get
  -s ESIM_CONFIRMATION=CODE   confirmation code, if the operator gave you one
  -s ESIM_UNVERIFIED=1        accept a download server with an unknown certificate

Steps: packages network mac radio hostname dns firewall ttl luci vpn bluemerle

Extra ssh options go in the SSH_OPTS environment variable, for example
SSH_OPTS="-o HostKeyAlgorithms=+ssh-rsa" for very old firmware.
EOF
}

sample_config() {
    cat <<'EOF'
# Settings for mudi-configure.sh. Leave a setting empty to leave it alone.
# This file holds your WiFi password: keep it private.

ROUTER=192.168.8.1
#ROUTER_PORT=22
#SSH_KEY=~/.ssh/id_ed25519

# --- WiFi ---
WIFI_SSID=
WIFI_PASSWORD=              # 8-63 characters, or "ask" to be prompted
WIFI_SSID_5G=               # empty: WIFI_SSID with _5G added
WIFI_HIDDEN=0

# --- Identity ---
WAN_MAC=                    # aa:bb:cc:dd:ee:ff, or random, apple, samsung, dell
WIFI_MAC_24=                # aa:bb:cc:dd:ee:ff, or random
WIFI_MAC_5=
ROUTER_NAME=                # hostname, or random

# --- Radios ---
RADIO_24=                   # on or off
RADIO_5=
TXPOWER_24=                 # dBm, e.g. 10, 17 or 20
TXPOWER_5=

# --- Network ---
DNS=                        # e.g. 1.1.1.1 1.0.0.1  or  9.9.9.9 149.112.112.112
DISABLE_IPV6=0
BLOCK_WAN=1                 # drop unsolicited traffic from the internet side
TTL=                        # e.g. 65

# --- Packages ---
# recommended, all, or any of: cloud mqtt rtty traffic bigdata upload sdk4cloud
# ddns s2s tertf gps siderouter
REMOVE_PACKAGES=
INSTALL_LUCI=0

# --- VPN ---
VPN_CONFIG=                 # path to a WireGuard .conf or OpenVPN .ovpn file
VPN_KILL_SWITCH=1

# --- Blue-merle (Mudi GL-E750 only) ---
# Changing an IMEI is illegal in some countries. Check before you use this.
BLUE_MERLE=                 # latest, or a release such as 3.1
BLUE_MERLE_UNTESTED=0       # 1: install even if the firmware is not 4.3.26
IMEI=                       # 15 digits, or random

# --- Firmware ---
# Flashed first. Unless settings are kept, the router comes back factory-reset
# and you run this again without FIRMWARE.
FIRMWARE=                   # URL or path to a .bin or .img file
FIRMWARE_SHA256=
FIRMWARE_KEEP_SETTINGS=0
EOF
}

trim() { printf '%s' "$1" | sed 's/^[[:space:]]*//; s/[[:space:]]*$//'; }

assign() { # NAME VALUE
    case " $(echo $SETTINGS $ESIM_SETTINGS) ROUTER ROUTER_PORT SSH_KEY " in
        *" $1 "*) eval "$1=\$2" ;;
        *) die "Unknown setting: $1" ;;
    esac
}

# Reads NAME=VALUE lines. The file is never executed.
load_config() {
    local line name value cr
    [ -r "$1" ] || die "Cannot read $1"
    cr=$(printf '\r')
    while IFS= read -r line || [ -n "$line" ]; do
        line=$(trim "${line%"$cr"}")
        case $line in ''|\#*) continue ;; *=*) ;; *) die "$1: not a NAME=VALUE line: $line" ;; esac
        name=$(trim "${line%%=*}")
        value=$(trim "${line#*=}")
        case $value in
            \"*\"*) value=${value#\"}; value=${value%\"*} ;;
            \'*\'*) value=${value#\'}; value=${value%\'*} ;;
            \#*) value= ;;
            *) value=$(printf '%s' "$value" | sed 's/[[:space:]]\{1,\}#.*$//') ;;
        esac
        assign "$name" "$value"
    done <"$1"
}

pick() { # one of the arguments, at random
    local n
    n=$(od -An -N2 -tu2 /dev/urandom | tr -d ' ')
    shift $((n % $#))
    printf '%s' "$1"
}
random_mac() { printf '%s:%s' "$1" "$(od -An -N3 -tx1 /dev/urandom | sed 's/^ *//; s/ *$//; s/ /:/g')" | tr 'a-f' 'A-F'; }

resolve_random() {
    local apple="00:1C:B3 00:25:00 00:3E:E1 00:50:E4 00:61:71 00:88:65 04:26:65 04:48:9A 08:66:98"
    local samsung="00:12:FB 00:13:77 00:15:99 00:16:32 00:17:C9 00:18:AF 00:1A:8A 00:1D:25"
    local dell="00:0D:56 00:12:3F 00:14:22 00:15:C5 00:18:8B 00:19:B9 00:1A:A0 00:1C:23"
    local access_point="00:27:22 04:18:D6 24:5A:4C 44:D9:E7 68:72:51 74:83:C2 78:8A:20 80:2A:A8"
    local name value oui
    oui=$(pick $access_point)
    # shellcheck disable=SC2086
    case $WAN_MAC in
        random) WAN_MAC=$(random_mac "$(pick $apple $samsung $dell)") ;;
        apple) WAN_MAC=$(random_mac "$(pick $apple)") ;;
        samsung) WAN_MAC=$(random_mac "$(pick $samsung)") ;;
        dell) WAN_MAC=$(random_mac "$(pick $dell)") ;;
    esac
    for name in WIFI_MAC_24 WIFI_MAC_5; do
        eval "value=\$$name"
        [ "$value" != random ] || eval "$name=\$(random_mac \$oui)"
    done
    [ "$ROUTER_NAME" != random ] ||
        ROUTER_NAME=$(pick router gateway node hub relay)-$(pick alpha delta omega main home travel)-$(od -An -N2 -tu2 /dev/urandom | tr -d ' ')
}

forget_other_steps() { # the steps to keep
    local name
    FIRMWARE=
    for name in $STEPS; do
        case " $1 " in *" $name "*) continue ;; esac
        case $name in
            packages) REMOVE_PACKAGES= ;;
            network) WIFI_SSID= WIFI_SSID_5G= WIFI_PASSWORD= ;;
            mac) WAN_MAC= WIFI_MAC_24= WIFI_MAC_5= ;;
            radio) RADIO_24= RADIO_5= TXPOWER_24= TXPOWER_5= ;;
            hostname) ROUTER_NAME= ;;
            dns) DNS= ;;
            firewall) DISABLE_IPV6= BLOCK_WAN= ;;
            ttl) TTL= ;;
            luci) INSTALL_LUCI= ;;
            vpn) VPN_CONFIG= ;;
            bluemerle) BLUE_MERLE= IMEI= ;;
        esac
    done
}

quote() { printf "'%s'" "$(printf '%s' "$1" | sed "s/'/'\\\\''/g")"; }

ssh_router() { # COMMAND, stdin is passed through
    # shellcheck disable=SC2086
    ssh -p "$ROUTER_PORT" ${SSH_KEY:+-i "$SSH_KEY"} -o ConnectTimeout=10 \
        -o ServerAliveInterval=15 -o ServerAliveCountMax=4 $SSH_SHARE $SSH_OPTS "root@$ROUTER" "$1"
}
on_router() { # ACTION [STEP]
    ssh_router "${DRY_RUN:+DRY_RUN=1 }sh $REMOTE_DIR/mudi-configure.sh --on-router $REMOTE_DIR $1 ${2:+$(quote "$2")}" </dev/null
}

upload() {
    local name value
    cp "$0" "$WORK/up/mudi-configure.sh" || die "Could not read $0"
    for name in $SETTINGS $ESIM_SETTINGS; do
        eval "value=\$$name"
        printf '%s=%s\n' "$name" "$(quote "$value")"
    done >"$WORK/up/config"
    UPLOADED=1
    tar cf - -C "$WORK/up" . |
        ssh_router "umask 077; rm -rf $REMOTE_DIR && mkdir -p $REMOTE_DIR && tar xf - -C $REMOTE_DIR &&
            sh $REMOTE_DIR/mudi-configure.sh --on-router $REMOTE_DIR abort" ||
        die "Could not log in to root@$ROUTER, or could not copy the files there"
}

wait_for_router() { # seconds
    local deadline
    deadline=$(($(date +%s) + $1))
    while [ "$(date +%s)" -lt "$deadline" ]; do
        [ -n "$(ssh-keyscan -T 3 -p "$ROUTER_PORT" "$ROUTER" 2>/dev/null)" ] && return 0
        sleep 2
    done
    return 1
}

close_share() { [ -z "$SSH_SHARE" ] || ssh $SSH_SHARE -O exit -p "$ROUTER_PORT" "root@$ROUTER" 2>/dev/null || :; }
# Ctrl-C: stop the router too, not just this end.
interrupted() {
    trap '' INT TERM
    if [ -n "$UPLOADED" ]; then
        echo; info "Stopping the router. Steps that had finished stay applied"
        on_router abort; ssh_router "rm -rf $REMOTE_DIR" </dev/null
    fi
    exit 130
}
clean_up() { stty echo 2>/dev/null </dev/tty || :; close_share; rm -rf "$WORK"; }

ask_yes() {
    local answer
    printf '%s [y/N] ' "$1" >/dev/tty
    read -r answer </dev/tty || return 1
    case $answer in y|Y|yes|YES) return 0 ;; esac
    return 1
}

ask_text() {
    local answer
    printf '%s' "$1" >/dev/tty
    IFS= read -r answer </dev/tty
    trim "$answer"
}

show_esim_list() { # the router's answer
    printf '%s\n' "$1" | awk -F '\t' '
        /^eid=/ { print "eSIM card " substr($0, 5) }
        /^free=/ { printf "Free space: %d KB\n\n", substr($0, 6) / 1024 }
        /^profile=/ {
            count++
            title = $3; if ($4 != "" && $4 != $3) title = title (title == "" ? "" : ", ") $4
            if ($5 != "") title = $5 " (" title ")"
            printf "  %-3s  %-20s  %s\n", $2 == "on" ? "ON" : "off", substr($1, 9), title
        }
        /^pending=/ && $0 != "pending=0" { waiting = substr($0, 9) }
        END {
            if (!count) print "  No profiles yet. Install one with --esim add"
            if (waiting) print "\n" waiting " message(s) to the operator are waiting: run --esim sync"
        }'
}

prepare_connection() {
    WORK=$(mktemp -d) || die "Could not create a temporary folder"
    chmod 700 "$WORK"; mkdir "$WORK/up"
    SSH_SHARE=
    trap clean_up EXIT
    UPLOADED=
    trap interrupted INT TERM
    # Log in once for the whole run. Git Bash on Windows cannot do this, so
    # there you are asked again for each connection unless you use a key.
    case $(uname -s) in
        MINGW*|MSYS*|CYGWIN*) ;;
        *) SSH_SHARE="-o ControlMaster=auto -o ControlPath=$WORK/ssh -o ControlPersist=120" ;;
    esac
}

computer_main() {
    local name config= action=apply backup=1 yes= only= esim= sets current result stamp
    for name in $SETTINGS $ESIM_SETTINGS; do eval "$name="; done
    ROUTER=192.168.8.1 ROUTER_PORT=22 SSH_KEY= DRY_RUN=

    # The file first, whatever the order, so that --set and --router win.
    sets=
    for name in "$@"; do
        [ -z "$sets" ] || { config=$name; sets=; continue; }
        case $name in -c|--config) sets=1 ;; esac
    done
    [ -z "$config" ] || load_config "$config"

    while [ $# -gt 0 ]; do
        case $1 in
            -c|--config|-s|--set|-r|--router|-p|--port|-i|--identity|--step|--esim)
                [ $# -ge 2 ] || die "$1 needs a value" ;;
        esac
        case $1 in
            -c|--config) shift ;;
            -s|--set)
                case $2 in *=*) assign "${2%%=*}" "${2#*=}" ;; *) die "--set needs NAME=VALUE" ;; esac
                shift ;;
            -r|--router) ROUTER=$2; shift ;;
            -p|--port) ROUTER_PORT=$2; shift ;;
            -i|--identity) SSH_KEY=$2; shift ;;
            --step) only=$(printf '%s' "$2" | tr ',' ' '); shift ;;
            --esim)
                action=esim esim=$2; shift
                case $esim in
                    add) case $2 in ''|-*) ;; *) ESIM_CODE=$2; shift ;; esac ;;
                    enable|disable|delete|rename)
                        case $2 in ''|-*) die "--esim $esim needs the profile's ICCID (see --esim list)" ;; esac
                        ESIM_ICCID=$2; shift
                        if [ "$esim" = rename ]; then [ $# -ge 2 ] || die "--esim rename needs a name"; ESIM_NAME=$2; shift; fi ;;
                    list|sync) ;;
                    *) die "--esim takes one of: $ESIM_ACTIONS" ;;
                esac ;;
            --init) sample_config; return 0 ;;
            --show) action=show ;;
            --verify) action=verify ;;
            --dry-run) DRY_RUN=1 ;;
            --no-backup) backup= ;;
            -y|--yes) yes=1 ;;
            -h|--help) usage; return 0 ;;
            *) die "Unknown option: $1 (try --help)" ;;
        esac
        shift
    done

    printf '%s\n' "$ROUTER" | grep -Eq '^[A-Za-z0-9][A-Za-z0-9.:-]*$' || die "ROUTER is not a valid address: $ROUTER"
    in_range "$ROUTER_PORT" 1 65535 || die "The port must be 1 to 65535"
    # shellcheck disable=SC2088
    case $SSH_KEY in '~/'*) SSH_KEY=$HOME/${SSH_KEY#'~/'} ;; esac
    case $VPN_CONFIG in '~/'*) VPN_CONFIG=$HOME/${VPN_CONFIG#'~/'} ;; esac
    case $FIRMWARE in '~/'*) FIRMWARE=$HOME/${FIRMWARE#'~/'} ;; esac
    for name in $only; do
        case " $STEPS " in *" $name "*) ;; *) die "Unknown step: $name" ;; esac
    done
    [ -z "$only" ] || forget_other_steps "$only"

    if [ $action = esim ]; then
        [ -z "$DRY_RUN" ] || die "--dry-run does not work with --esim"
        if [ "$esim" = add ]; then
            [ -n "$ESIM_CODE" ] || ESIM_CODE=$(ask_text "Activation code (LPA:1\$...): ")
            ! parse_activation_code "$ESIM_CODE" || [ -z "$NEEDS_CONFIRMATION" ] || [ -n "$ESIM_CONFIRMATION" ] ||
                ESIM_CONFIRMATION=$(ask_text "Confirmation code: ")
        fi
        validate_esim "$esim" || die "The router was not touched"
        # Settings from a file have no place in this run.
        for name in $SETTINGS; do eval "$name="; done
        prepare_connection
        upload
        if [ "$esim" = delete ] && [ -z "$yes" ] && ! ask_yes "Delete $ESIM_ICCID from the card? Most operators do not let you install it again"; then
            ssh_router "rm -rf $REMOTE_DIR" </dev/null
            die "Cancelled. Nothing was changed"
        fi
        result=0
        if [ "$esim" = list ]; then
            if current=$(on_router "esim" list); then show_esim_list "$current"; else printf '%s\n' "$current"; result=1; fi
        else
            on_router esim "$esim" || result=1
        fi
        ssh_router "rm -rf $REMOTE_DIR" </dev/null
        return $result
    fi

    if [ "$WIFI_PASSWORD" = ask ]; then
        printf 'New WiFi password: ' >/dev/tty
        stty -echo </dev/tty; IFS= read -r WIFI_PASSWORD </dev/tty; stty echo </dev/tty; echo >/dev/tty
    fi
    if [ $action != show ]; then
        case "$action $WAN_MAC $WIFI_MAC_24 $WIFI_MAC_5 $ROUTER_NAME $IMEI" in
            verify*random*|verify*apple*|verify*samsung*|verify*dell*)
                die "--verify needs the actual values, not random ones" ;;
        esac
        resolve_random
        validate || die "Fix the settings above. The router was not touched"
        current=
        for name in $STEPS; do wanted "$name" && current="$current $name"; done
        [ -n "$current$FIRMWARE" ] || die "Nothing to do: no settings were given (try --init or --help)"
    fi

    prepare_connection

    if [ -n "$VPN_CONFIG" ]; then
        [ -r "$VPN_CONFIG" ] || die "Cannot read $VPN_CONFIG"
        vpn_kind "$VPN_CONFIG" >/dev/null || die "$VPN_CONFIG is neither a WireGuard nor an OpenVPN file"
        cp "$VPN_CONFIG" "$WORK/up/vpn.conf"
    fi
    case $FIRMWARE in
        ''|http://*|https://*) ;;
        *) [ -r "$FIRMWARE" ] || die "Cannot read $FIRMWARE"
           [ $action != apply ] || cp "$FIRMWARE" "$WORK/up/firmware.bin" ;;
    esac

    upload
    current=$(on_router dump) || die "Could not read the router: $current"
    if [ $action = show ]; then
        printf '%s\n' "$current"
        ssh_router "rm -rf $REMOTE_DIR" </dev/null
        return 0
    fi
    info "Router: $(printf '%s\n' "$current" | sed -n 's/^model=//p') at $ROUTER, firmware $(printf '%s\n' "$current" | sed -n 's/^firmware=//p')"

    if [ $action = verify ]; then
        name=0; on_router verify || name=1
        ssh_router "rm -rf $REMOTE_DIR" </dev/null
        return $name
    fi

    if [ -z "$DRY_RUN" ]; then
        [ -z "$FIRMWARE" ] || warn "This flashes new firmware$(is_on "$FIRMWARE_KEEP_SETTINGS" || echo ' and erases every setting on the router')"
        if [ -z "$yes" ] && ! ask_yes "Configure this router?"; then
            ssh_router "rm -rf $REMOTE_DIR" </dev/null
            die "Cancelled. Nothing was changed"
        fi
        if [ -n "$backup" ]; then
            stamp=mudi-backup-$(date +%Y%m%d-%H%M%S).tar.gz
            (umask 077; ssh_router "tar czf - -C / etc/config" </dev/null >"$stamp") && [ -s "$stamp" ] ||
                die "The backup failed, so nothing was changed (--no-backup skips it)"
            ok "Backup saved: $stamp (contains passwords)"
        fi
    fi

    if [ -n "$FIRMWARE" ]; then
        on_router firmware || die "The firmware was not installed"
        if [ -z "$DRY_RUN" ]; then
            if ! is_on "$FIRMWARE_KEEP_SETTINGS"; then
                info "The router comes back factory-reset in a few minutes. Set its admin"
                info "password at http://$ROUTER, then run this again without FIRMWARE."
                return 0
            fi
            close_share
            info "Waiting for the router to come back (up to 6 minutes)"
            sleep 60
            wait_for_router 300 || die "The router did not come back at $ROUTER"
            sleep 10
            FIRMWARE=; rm -f "$WORK/up/firmware.bin"
            upload
        fi
    fi

    on_router apply || die "Stopped. Settings from the finished steps are saved; fix the problem and run it again"
    on_router restart
    if [ -n "$DRY_RUN" ]; then
        ssh_router "rm -rf $REMOTE_DIR" </dev/null
        ok "Dry run finished. Nothing was changed"
        return 0
    fi

    close_share
    [ -z "$WIFI_SSID" ] || info "If this computer uses the router's WiFi, join '$WIFI_SSID' now"
    info "Waiting for the router (up to 5 minutes)"
    sleep 8
    wait_for_router 300 || die "The settings were applied, but $ROUTER cannot be reached to check them. Reconnect, then use --verify"
    result=0
    on_router verify || result=1
    ssh_router "rm -rf $REMOTE_DIR" </dev/null
    return $result
}

# DIR is empty on the computer side; the router side sets it.
DIR=
if [ "$1" = --on-router ]; then
    shift
    router_main "$@"
else
    computer_main "$@"
fi
