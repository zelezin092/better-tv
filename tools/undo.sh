#!/usr/bin/env bash
# Puts the TV back as it was before INSTALL.sh, like undo.ps1.
. "$(dirname "$0")/common.sh"
echo
say 'This removes the new home screen, the weather and the assistant, and brings back the previous screen and assistant.'
say 'The key, the notes, the photos you sent and the settings of these apps leave the TV too. Your other apps do not change.'
yes 'Go on?' || stop_here 'Nothing was changed.'
prepare_adb
connect_tv
title 'Undo'
# First of all the person's photos, even if the home screen has to stay; and one that was left on its way (photos.sh).
on_tv "content delete --uri content://$LAUNCHER.theme/photos; rm -rf /data/local/tmp/better-tv"
# What it was before, or nothing when it was not kept or was already one of these apps.
kept() {
    local was=''
    [ -f "$before" ] && was=$(sed -n "s/^$1=//p" "$before")
    case $was in *[[:space:]]*|*"'"*) ;; ?*/?*) printf '%s' "$was" | grep -qE "$OURS" || printf '%s' "$was";; esac
}

# The other accessibility helpers stay on.
setting enabled_accessibility_services
rest=$(printf '%s\n' "$said" | tr : '\n' | grep -v '^null$' | grep -vE "$OURS" | grep . | paste -sd : -)
if [ -n "$rest" ]; then on_tv "settings put secure enabled_accessibility_services '$rest'"
else on_tv 'settings delete secure enabled_accessibility_services; settings put secure accessibility_enabled 0'; fi

owner=$(kept assistant); owner=${owner%%/*}
setting assistant
case $said in
    "$ASSISTANT"/*) on_tv "cmd role add-role-holder --user 0 android.app.role.ASSISTANT ${owner:-com.google.android.katniss}";;
esac

setting screensaver_components
if printf '%s\n' "$said" | grep -qE "$OURS"; then
    saver=$(kept screensaver)
    if [ -n "$saver" ]; then on_tv "settings put secure screensaver_components '$saver'"
    else on_tv 'settings delete secure screensaver_components'; fi
fi

# The previous screen comes back first: without it, the new one is not removed.
home=$(kept homeScreen)
[ -n "$home" ] && on_tv "cmd package set-home-activity --user 0 $home"
on_tv 'cmd package query-activities --brief -a android.intent.action.MAIN -c android.intent.category.HOME'
[ -n "$said" ] || stop_lost
others=$(printf '%s\n' "$said" | grep -E '^[A-Za-z0-9_.]+/[^ ]+$' | grep -vE "$OURS" | grep -v FallbackHome)
[ -z "$others" ] && stop_here "This TV's original screen is disabled. So that the TV is not left without a home screen, the new one was kept. The previous assistant is back."

all=1
for p in $ASSISTANT $WEATHER $LAUNCHER; do
    installed $p
    [ $there = no ] && continue
    case $p in "$ASSISTANT") name=$(t 'Voice assistant');; "$WEATHER") name=$(t Weather);; *) name=$(t 'New home screen');; esac
    # The screensaver is the launcher's: removing it while it is on ends it, and then Android puts the TV to sleep and the connection is gone.
    if [ $p = $LAUNCHER ]; then on_tv 'input keyevent WAKEUP'; fi
    if has "$(adb -s "$tv" uninstall $p)" Success; then ok 'Removed: {0}' "$name"; else all=''; warn 'Could not remove: {0}. Remove it on the TV: Settings > Apps.' "$name"; fi
done
on_tv 'input keyevent HOME'
ok 'The TV is back to its previous screen.'
[ -n "$all" ] && rm -f "$before" "$arrived"
close_port
exit 0
