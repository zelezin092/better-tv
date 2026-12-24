#!/usr/bin/env bash
# Puts the TV back as it was before INSTALL.sh, like undo.ps1.
. "$(dirname "$0")/common.sh"
echo
say 'This removes the new home screen, the weather and the assistant, and brings back the previous screen and assistant.'
say "These apps' key, notes and settings leave the TV too. Your other apps do not change."
yes 'Go on?' || stop_here 'Nothing was changed.'
prepare_adb
connect_tv
title 'Undo'
# What it was before, or nothing when it was not kept or was already one of these apps.
kept() {
    local was=''
    [ -f "$before" ] && was=$(sed -n "s/^$1=//p" "$before")
    case $was in */*) printf '%s' "$was" | grep -qE "$OURS" || printf '%s' "$was";; esac
}

# The other accessibility helpers stay on.
rest=$(on_tv 'settings get secure enabled_accessibility_services' | tr : '\n' | grep -v '^null$' | grep -vE "$OURS" | grep . | paste -sd : -)
if [ -n "$rest" ]; then on_tv "settings put secure enabled_accessibility_services '$rest'" >/dev/null
else on_tv 'settings delete secure enabled_accessibility_services; settings put secure accessibility_enabled 0' >/dev/null; fi

owner=$(kept assistant); owner=${owner%%/*}
case $(on_tv 'settings get secure assistant') in
    "$ASSISTANT"/*) on_tv "cmd role add-role-holder --user 0 android.app.role.ASSISTANT ${owner:-com.google.android.katniss}" >/dev/null;;
esac

if on_tv 'settings get secure screensaver_components' | grep -qE "$OURS"; then
    saver=$(kept screensaver)
    if [ -n "$saver" ]; then on_tv "settings put secure screensaver_components '$saver'" >/dev/null
    else on_tv 'settings delete secure screensaver_components' >/dev/null; fi
fi

# The previous screen comes back first: without it, the new one is not removed.
home=$(kept homeScreen)
[ -n "$home" ] && on_tv "cmd package set-home-activity --user 0 $home" >/dev/null
others=$(on_tv 'cmd package query-activities --brief -a android.intent.action.MAIN -c android.intent.category.HOME' | grep -E '^[A-Za-z0-9_.]+/[^ ]+$' | grep -vE "$OURS" | grep -v FallbackHome)
[ -z "$others" ] && stop_here "This TV's original screen is disabled. So that the TV is not left without a home screen, the new one was kept. The previous assistant is back."

for p in $ASSISTANT $WEATHER $LAUNCHER; do
    installed $p || continue
    case $p in "$ASSISTANT") name=$(t 'Voice assistant');; "$WEATHER") name=$(t Weather);; *) name=$(t 'New home screen');; esac
    if has "$(adb -s "$tv" uninstall $p)" Success; then ok 'Removed: {0}' "$name"; else warn 'Could not remove: {0}. Remove it on the TV: Settings > Apps.' "$name"; fi
done
on_tv 'input keyevent HOME' >/dev/null
ok 'The TV is back to its previous screen.'
rm -f "$before"
close_port
exit 0
