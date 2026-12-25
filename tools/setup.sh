#!/usr/bin/env bash
# Installs everything on the TV from a Mac or Linux, asking questions, like setup.ps1. Opened by INSTALL.sh; with --key-only, by CHANGE-KEY.sh.
. "$(dirname "$0")/common.sh"
key_only=''
for word in "$@"; do [ "$word" = --key-only ] && key_only=1; done

app_name() { case $1 in weather) t Weather;; launcher) t 'Home screen';; *) t 'Voice assistant';; esac; }

save_before() {
    [ -f "$before" ] && return   # the first copy is the one that counts
    local home voice_app
    current_home; home=$said
    setting assistant; voice_app=$said
    setting screensaver_components
    printf 'homeScreen=%s\nassistant=%s\nscreensaver=%s\n' "$home" "$voice_app" "$said" > "$before"
}

install_apps() {
    local a reply name last
    title 'Install the apps'
    for a in $apps; do
        name=$(app_name "$a")
        # What is missing from last time goes before the launcher, whose installation then makes it start again and find everything.
        if [ "$a" = launcher ] && [ -z "$is_new" ] && [ -f "$arrived" ]; then send_theme; fi
        # The screensaver is the launcher's: installing while it is on ends it, and then Android puts the TV to sleep and the connection is gone.
        if [ "$a" = launcher ]; then on_tv 'input keyevent WAKEUP'; fi
        # Without --force-queryable the remote's buttons cannot see the assistant.
        if [ "$a" = assistant ] && [ "$sdk" -ge 30 ]; then reply=$(adb -s "$tv" install -r --force-queryable "$root/apks/$a.apk")
        else reply=$(adb -s "$tv" install -r "$root/apks/$a.apk"); fi
        case $reply in
            *Success*)
                printf '\033[32m  [OK] %s\033[0m\n' "$name"
                # At once, and only on a new TV: if the assistant fails below, the next time the launcher is no longer new. On a TV that already has it, this would erase the person's settings.
                if [ "$a" = launcher ] && [ -n "$is_new" ]; then send_theme; fi;;
            *UPDATE_INCOMPATIBLE*) stop_here 'The TV already has another version of the {0} app, made by someone else. Run UNDO, then INSTALL.' "$name";;
            *VERIFICATION*) stop_here "The TV's protection stopped the {0} app. If the TV shows a message, answer it; then open INSTALL again." "$name";;
            *INSUFFICIENT_STORAGE*) stop_here 'The TV is out of space. Uninstall an app you do not use and try again.';;
            *)
                # What adb says at the end of a line when the connection is gone, or nothing where the answer should be. A refusal by the TV itself comes as "Failure [...]".
                # "Performing Streamed Install" says nothing, and may come after the error.
                last=$(printf '%s\n' "$reply" | sed 's/^[[:space:]]*//; s/[[:space:]]*$//; /^Performing .*Install$/d; /^$/d' | tail -1)
                if ! has "$reply" 'Failure ['; then case $last in ''|*.apk:) stop_lost;; esac; fi
                if ! has "$reply" 'Failure [' && printf '%s\n' "$reply" | grep -qE "(device '[^']*' not found|device offline|: closed)\.?[[:space:]]*\$"; then stop_lost; fi
                stop_here 'The TV refused the {0} app. Show this line to whoever helps you: {1}' "$name" "$last";;
        esac
    done
}

# config.json makes the launcher forget what the person chose in its settings; the pictures do not. So, on a launcher that is not new, it only goes if the person agrees.
send_theme() {
    local f name good i sent plain='' line
    sent=$'\n'$(tr -d '\r' < "$arrived")$'\n'   # setup.ps1 may have written it
    has "$sent" $'\nno config.json\n' && plain=1   # the person did not want it: the pictures are there, but none is shown until it is chosen
    for f in "$root/theme/config.json" "$root"/theme/wallpapers/*; do
        name=${f#"$root/theme/"}
        has "$sent" $'\n'"$name"$'\n' && continue
        [ "$name" = config.json ] && [ -n "$plain" ] && continue
        good=''; line=$name
        if [ "$name" = config.json ] && [ -z "$is_new" ]; then
            yes 'The look of the home screen may not have arrived last time. Sending it now undoes what was changed in "Launcher settings". Send it?' || { good=1; plain=1; line='no config.json'; }
        fi
        for i in 1 2; do   # the connection may drop on the way: the file goes again, from the start
            [ -n "$good" ] && break
            if has "$(adb -s "$tv" push "$f" /data/local/tmp/theme.tmp)" '1 file pushed'; then
                try_tv "content write --uri content://$LAUNCHER.theme/$name < /data/local/tmp/theme.tmp; rm -f /data/local/tmp/theme.tmp" || break
                case $said in *[Ee]rror*|*Exception*|*'No such file'*) ;; *) good=1;; esac
            else try_tv true || break; fi
        done
        if [ -z "$good" ]; then warn 'The wallpapers could not be copied. Everything else works.'; say '  Open INSTALL again later: it sends what is missing.'; return; fi
        { printf '%s\n' "$line" >> "$arrived"; } 2>/dev/null   # not written down, it only goes again next time
    done
    rm -f "$arrived" 2>/dev/null
    if [ -n "$is_new" ]; then on_tv "am force-stop $LAUNCHER"; fi   # later it would turn its accessibility off
    if [ -n "$plain" ]; then ok 'Wallpapers copied. To see one, choose it in "Launcher settings".'; else ok 'Wallpapers.'; fi
}

enable_accessibility() {
    local list service
    setting enabled_accessibility_services; list=$said
    [ "$list" = null ] && list=''
    for service in "$@"; do has ":$list:" ":$service:" || list=${list:+$list:}$service; done
    on_tv "settings put secure enabled_accessibility_services '$list'; settings put secure accessibility_enabled 1"
    sleep 2
}

# Fire TV does not let the home screen be changed. What can be done is open the new one right after Amazon's appears.
enable_fire_home() {
    say "A Fire TV always opens Amazon's screen with the Home button. \"Accessibility\" can open the new screen right after it."
    say 'It is also used for the timers and the button jobs. This stays on the TV: the launcher has no internet access.'
    if ! yes 'Turn it on?'; then warn 'Left off. Open the new screen from the list of apps, where it is called "Home".'; return; fi
    enable_accessibility $HOMEKEY $BUTTONS
    on_tv "am start -n $LAUNCHER/.MainActivity"
    echo
    say 'Now try the remote: open any app and press the Home button (the little house).'
    if yes "Did the new screen come up, even if Amazon's flashed first?"; then ok 'New home screen. An Amazon update may turn this off; if so, open INSTALL again.'
    else warn 'This Fire TV did not allow it. Open the new screen from the list of apps, where it is called "Home". Everything else works.'; fi
}

enable_home() {
    on_tv "cmd package set-home-activity --user 0 $LAUNCHER/.MainActivity"
    on_tv 'input keyevent HOME'
    current_home
    case $said in
        "$LAUNCHER"/*) ok 'New home screen.';;
        *) warn 'The TV did not allow the home screen to be changed from here. Press the Home button (the little house) on the remote.'
           say '  If it asks, choose "Home" and then "Always". If it does not ask, this TV only accepts its own screen:'
           say '  you can still open the new one from the list of apps, where it is called "Home".';;
    esac
}

enable_buttons() {
    echo
    say "The timers and the button jobs use the TV's \"Accessibility\". With it, the launcher receives the remote's"
    say 'key presses and notices which app opened. This stays on the TV: the launcher has no internet access.'
    if ! yes 'Turn it on?'; then warn 'Left off. You can turn it on later by opening INSTALL again.'; return; fi
    enable_accessibility $BUTTONS
    setting enabled_accessibility_services
    if has "$said" "$BUTTONS"; then ok 'Buttons and timers.'
    else warn 'The TV did not allow it. Turn it on there: Settings > System > Accessibility > "Remote buttons".'; fi
}

# The id the assistant knows | the name | the page where the key is created | how the key starts | how it does not | what it costs.
companies='gemini|Gemini, by Google|https://aistudio.google.com/apikey|AIza,AQ\.||free, with limits
nvidia|NVIDIA|https://build.nvidia.com/settings/api-keys|nvapi-||free, with limits
groq|Groq|https://console.groq.com/keys|gsk_||free, with limits
openrouter|OpenRouter|https://openrouter.ai/settings/keys|sk-or-||free, with limits
cerebras|Cerebras|https://cloud.cerebras.ai|csk-||paid
mistral|Mistral|https://console.mistral.ai/api-keys|||paid
openai|OpenAI|https://platform.openai.com/api-keys|sk-|sk-or-,sk-ant-|paid
deepseek|DeepSeek|https://platform.deepseek.com/api_keys|sk-|sk-or-,sk-ant-,sk-proj-|paid
xai|xAI|https://console.x.ai|xai-||paid'

# The TV's public key, from its two numbers, as openssl wants it. The 33 bytes in front are the same for every 2048-bit key.
public_key() {
    echo '-----BEGIN PUBLIC KEY-----'
    {
        printf 'MIIBIjANBgkqhkiG9w0BAQEFAAOCAQ8AMIIBCgKCAQEA' | openssl base64 -d -A
        printf '%s' "$1" | openssl base64 -d -A
        printf '\002\003'
        printf '%s' "$2" | openssl base64 -d -A
    } | openssl base64
    echo '-----END PUBLIC KEY-----'
}

send_key() {
    local n id name site starts never cost numbers modulus exponent plain good box
    title 'Voice assistant key'
    say "The key is a password that lets the assistant use one company's artificial intelligence. Some are free."
    say 'With the free ones, do not add a card or turn billing on. Volume, opening apps, timers and notes work without the key.'
    if ! yes 'Add the key now?'; then warn 'No problem: open CHANGE-KEY whenever you like.'; return; fi
    need openssl
    echo
    say 'Which company? If in doubt, choose 1.'
    n=0
    while IFS='|' read -r id name site starts never cost; do n=$((n + 1)); echo "  $n = $(t "$name") ($(t "$cost"))"; done <<< "$companies"
    answer=''
    while ! printf '%s' "$answer" | grep -qE '^[1-9]$'; do ask 'Type the number of the company'; done
    IFS='|' read -r id name site starts never cost <<< "$(printf '%s\n' "$companies" | sed -n "${answer}p")"
    name=$(t "$name")
    [ "$cost" = paid ] && warn 'This company charges for use. See the price on its site and, if you can, set a spending limit.'
    say "  1. I will open the company's site. Sign in with your account and accept the terms, if you agree."
    say '  2. Click "Create API key" and copy the key.'
    say '  3. Come back to this window, paste the key and press Enter.'
    say '     The key shows as ***. It is encrypted here and not kept on the PC.'
    echo "     $site"
    if [ -z "$BETTER_TV_ADB" ]; then
        if [ "$(uname)" = Darwin ]; then open "$site"; elif command -v xdg-open >/dev/null; then xdg-open "$site" >/dev/null 2>&1 & fi
    fi
    try_tv "am broadcast -n $ASSISTANT/.SetupReceiver -a $ASSISTANT.PUBLICA"
    numbers=$(printf '%s\n' "$said" | sed -n 's/.*data="\([A-Za-z0-9+\/=]*:[A-Za-z0-9+\/=]*\)".*/\1/p')
    modulus=${numbers%%:*}; exponent=${numbers#*:}
    # 256 bytes and 65537: anything else would not fit the frame above.
    if [ ${#modulus} -ne 344 ] || [ "$exponent" != AQAB ]; then warn 'The assistant did not answer on the TV. Open CHANGE-KEY in a little while.'; return; fi
    public_key "$modulus" "$exponent" > "$data/tv-public-key.pem"
    [ -n "$starts" ] && starts="($(printf '%s' "$starts" | tr , '|'))"   # never an empty (): not every grep takes it
    never=$(printf '%s' "$never" | tr , '|')
    while :; do
        printf '%s: ' "$(t 'Paste the key and press Enter (or just Enter to leave it for later)')"
        IFS= read -rs plain || { echo; exit 1; }
        echo '***'
        plain=$(printf '%s' "$plain" | tr -d ' \r\t')
        if [ -z "$plain" ]; then warn 'No key for now. Open CHANGE-KEY whenever you like.'; break; fi
        good=''
        printf '%s' "$plain" | grep -qE "^${starts}[A-Za-z0-9._-]{16,190}\$" && good=1
        [ -n "$never" ] && printf '%s' "$plain" | grep -qE "^($never)" && good=''
        if [ -z "$good" ]; then plain=''; warn 'That does not look like the whole {0} key. Copy it again on the site.' "$name"; continue; fi
        # Through a pipe: as an argument, other programs on the computer could see it.
        box=$(printf '%s' "$plain" | openssl pkeyutl -encrypt -pubin -inkey "$data/tv-public-key.pem" -pkeyopt rsa_padding_mode:oaep | openssl base64 -A)
        plain=''
        [ -n "$box" ] || stop_here 'This computer has no "{0}", which is needed here. Install it and open this again.' 'openssl'
        if ! try_tv "am broadcast -n $ASSISTANT/.SetupReceiver -a $ASSISTANT.CHAVE --es empresa $id --es dados '$box'"; then warn 'The TV did not answer.'; say '  Check that it is on, on the same Wi-Fi as the PC, with debugging on, and that the address is right.'; continue; fi
        if ! has "$said" GUARDADA; then warn 'The TV did not keep the key. If its assistant is an old one, open INSTALL to update it.'; continue; fi
        if has "$said" NAO_ACEITA; then warn 'Kept, but {0} has not accepted it yet. If the key is new, wait a minute; if not, copy it again.' "$name"
        else ok 'The key is on the TV and accepted: {0}.' "$name"; fi
        break
    done
    rm -f "$data/tv-public-key.pem"
}

enable_voice() {
    echo
    if [ -n "$fire" ]; then
        say "On a Fire TV the remote's microphone is Alexa's only. Open \"Agente\" from the list of apps and type your question."
        return
    fi
    if [ "$sdk" -lt 29 ]; then say 'On this Android the microphone button stays with its own assistant. Open "Agente" from the list of apps.'; return; fi
    say "The new assistant can take Google Assistant's place on the microphone button."
    if ! yes 'Change it?'; then warn 'Google Assistant stays on the microphone button.'; return; fi
    on_tv "cmd role add-role-holder --user 0 android.app.role.ASSISTANT $ASSISTANT"
    sleep 1
    setting assistant
    case $said in
        "$ASSISTANT"/*) voice=1; ok 'Assistant on the microphone button. The first time, the TV asks to use the microphone: choose allow.';;
        *) warn 'This TV did not allow the change. You can still open "Agente" from the list of apps.';;
    esac
}

echo
if [ -n "$key_only" ]; then say "Change the voice assistant's key. It takes about 3 minutes."
else
    say 'This puts a new home screen, the weather and a voice assistant on your TV.'
    say 'Nothing already on it is deleted, and UNDO puts it back as it was. Keep the TV on and the remote at hand.'
    for a in weather launcher assistant; do [ -f "$root/apks/$a.apk" ] || stop_here 'A file is missing from the "apks" folder. Download the project again and extract everything.'; done
fi
prepare_adb
connect_tv
[ "$sdk" -lt 26 ] && stop_here 'This TV has an Android older than 8, and the apps do not work on it. Nothing was changed.'
if [ -n "$key_only" ]; then
    installed $ASSISTANT
    [ $there = no ] && stop_here 'The assistant is not on this TV yet. Open INSTALL.'
    [ $there = yes ] || stop_lost
    send_key; close_port; exit 0
fi
apps='weather launcher'
if [ "$sdk" -ge 28 ]; then apps="$apps assistant"
else warn 'This Android is older than 9. The home screen and the weather will be installed; the assistant does not work on it.'; fi
save_before
is_new=''; installed $LAUNCHER; [ $there = no ] && is_new=1   # in doubt, not new: the theme would erase the person's settings
if [ -n "$is_new" ]; then
    # An old list would say that files are there which are not.
    rm -f "$arrived" 2>/dev/null
    if ! (: > "$arrived") 2>/dev/null; then stop_here 'The installer cannot write in its own folder. Move the project folder to another place, such as Documents, and open this again. Nothing was changed.'; fi
fi
install_apps
title 'Turn everything on'
if [ -n "$fire" ]; then enable_fire_home; else enable_home; enable_buttons; fi
if has "$apps" assistant; then enable_voice; send_key; fi
close_port
title 'Done'
say '  - Open the Weather app on the TV and choose your city.'
if [ -n "$fire" ]; then say '  - Open the "Agente" app, choose Type and ask: "open YouTube".'
elif [ -n "$voice" ]; then say '  - Press the microphone button, allow it, and say: "volume up".'
elif has "$apps" assistant; then say '  - Open the "Agente" app from the list of apps and say: "volume up".'; fi
say '  - To make it yours, use "Launcher settings", at the top of the home screen.'
say '  - Changed your mind? Open UNDO.'
exit 0
