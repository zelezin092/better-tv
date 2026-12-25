# Used by INSTALL.sh and UNDO.sh, for Mac and Linux: the same steps as common.ps1. It must run on the bash 3.2 that comes with macOS.
root=$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)
data=$root/data
port=5138   # an adb of this installer's own: it does not disturb another one open on the computer
LAUNCHER=com.gathin.tvhome; ASSISTANT=br.tv.agente; WEATHER=br.tv.clima
BUTTONS=$LAUNCHER/$LAUNCHER.RemoteService
HOMEKEY=$LAUNCHER/$LAUNCHER.HomeKeyService   # Fire TV only: brings the new screen when Amazon's appears
OURS="^($LAUNCHER|$ASSISTANT|$WEATHER)/"
fire=''; door=''; tv=''; program=''; voice=''
shopt -u patsub_replacement 2>/dev/null   # bash 5.2 would read & as "what was found"

# The language of the computer, or of --language (en, es, fr or pt). The translations are the ones of the Windows installer.
language=''
for word in "$@"; do case $word in --language=*) language=${word#*=};; esac; done
if [ -z "$language" ]; then
    language=${LC_ALL:-${LC_MESSAGES:-$LANG}}
    [ "$(uname)" = Darwin ] && language=$(defaults read -g AppleLocale 2>/dev/null)
fi
texts=''
case $language in es*) texts=spanish;; fr*) texts=french;; pt*) texts=portuguese;; esac
[ -n "$texts" ] && texts=$root/tools/$texts.txt

# t "text with {0} and {1}" first second: the text in the person's language.
t() {
    local text=$1 lead found=''
    lead=${text%%[! ]*}; text=${text#"$lead"}
    [ -n "$texts" ] && found=$(KEY=$text awk '{ sub(/\r$/, "") } found && NF { print; exit } $0 == ENVIRON["KEY"] { found = 1 }' "$texts")
    text=${found:-$text}
    text=${text//\{0\}/$2}; text=${text//\{1\}/$3}
    printf '%s%s' "$lead" "$text"
}
say() { printf '%s\n' "$(t "$@")"; }
title() { printf '\n\033[36m== %s ==\033[0m\n' "$(t "$1")"; }
ok() { printf '\033[32m  [OK] %s\033[0m\n' "$(t "$@")"; }
warn() { printf '\033[33m  [!] %s\033[0m\n' "$(t "$@")"; }
stop_here() { printf '\n\033[31m%s\033[0m\n' "$(t "$@")"; exit 1; }
# The answer comes in $answer, without spaces around it.
ask() {
    printf '%s: ' "$(t "$1")"
    IFS= read -r answer || { echo; exit 1; }
    answer=$(printf '%s' "$answer" | tr -d '\r' | sed 's/^[[:space:]]*//; s/[[:space:]]*$//')
}
yes() {
    while :; do
        printf '%s %s: ' "$(t "$1")" "$(t 'Type Y for yes or N for no')"
        IFS= read -r answer || { echo; exit 1; }
        case $(printf '%s' "$answer" | tr -d ' \r') in
            [Yy]|[Yy][Ee][Ss]|[Ss]|[Ss][Ii]|[Ss][Ii][Mm]|sí|Sí|SÍ|[Oo]|[Oo][Uu][Ii]) return 0;;
            [Nn]|[Nn][Oo]|[Nn][Oo][Nn]|[Nn][Aa][Oo]|não|Não|NÃO) return 1;;
        esac
    done
}
has() { case $1 in *"$2"*) return 0;; esac; return 1; }

# Without /dev/null, adb would swallow the answers typed for the next questions.
adb() { "$program" -P $port "$@" </dev/null 2>&1 | tr -d '\r'; }
# An answer only counts when the TV itself ends it with this mark. Anything else (an error of adb, silence, half an answer) is never used as if the TV had said it.
MARK=better-tv-end
said=''; serial=''
# These leave the answer in $said, and never run inside $( ): from there, stop_here would not stop the installer.
ask_tv() {
    said=$(adb -s "$tv" shell "$1; echo $MARK")
    if ! has "$said" $MARK; then said=''; return 1; fi
    said=$(printf '%s\n' "${said//$MARK/}" | sed 's/^[[:space:]]*//; s/[[:space:]]*$//; /^$/d')
}
# One command on the TV; it fails when the TV does not answer. The TV may drop the connection while the person is away, creating the key
# for instance: then it connects again, once, if it is still the same TV.
try_tv() {
    local same
    ask_tv "$1" && return 0
    adb disconnect "$tv" >/dev/null; adb connect "$tv" >/dev/null
    ask_tv 'getprop ro.serialno'
    same=$(printf '%s' "$said" | tr -cd A-Za-z0-9)
    if [ -z "$same" ] || [ -z "$serial" ]; then said=''; return 1; fi
    case $said in *$'\n'*) if has "$said" "$serial"; then stop_strange; fi;; esac   # the same TV, with a warning around the number
    [ "$same" = "$serial" ] || stop_here 'Another device answered at the address of the TV, so this stopped. Open it again and type the address that the TV shows now.'
    ask_tv "$1"
}
# For an answer in $said that did come from the TV but has something else in it, such as a warning. Only for questions whose answer is no secret: the text is shown.
stop_strange() {
    [ -n "$said" ] || stop_lost
    [ -n "$serial" ] && said=${said//"$serial"/***}
    said=$(printf '%s' "$said" | awk 'NR > 1 { printf " / " } { printf "%s", $0 }' | tr -d '\000-\037')
    [ ${#said} -gt 150 ] && said=${said:0:150}...
    stop_here 'The TV answered something this installer does not understand, so it stopped. Show this text to whoever helps you: {0}' "$said"
}
stop_lost() { stop_here 'The TV stopped answering halfway. Check that it is on and open this again: repeating it does no harm.'; }
# The same, for when nothing may go on without the answer.
on_tv() { try_tv "$1" || stop_lost; }
# A setting of the TV. It may be empty, but it never has spaces: a sentence there is an error, not a value to keep or to write back.
setting() {
    on_tv "settings get secure $1"
    case $said in *[[:space:]]*|*"'"*) stop_strange;; esac
}
# In $there: yes, no or, in any doubt, unknown. It is only "no" when the TV finds itself (android) and not the app.
installed() {
    on_tv "pm path $1 || (pm path android > /dev/null && echo none)"
    case $said in package:*|*$'\n'package:*) there=yes;; none) there=no;; *) there=unknown;; esac
}
finish() {
    [ -n "$program" ] && adb kill-server >/dev/null
    [ -n "$door" ] && warn 'Debugging may still be on. To turn it off: Developer options, on the TV.'
}
trap finish EXIT
trap 'exit 130' INT TERM

need() { command -v "$1" >/dev/null || stop_here 'This computer has no "{0}", which is needed here. Install it and open this again.' "$1"; }

prepare_adb() {
    local mine system zip
    if ! mkdir -p "$data" 2>/dev/null || ! (: > "$data/platform-tools.zip") 2>/dev/null; then stop_here 'The installer cannot write in its own folder. Move the project folder to another place, such as Documents, and open this again. Nothing was changed.'; fi
    rm -f "$data/platform-tools.zip"
    if [ -n "$BETTER_TV_ADB" ]; then program=$BETTER_TV_ADB   # the tests' own
    else
        # The system's own adb serves, when it is new enough to pair by code.
        mine=$(type -P adb)
        if [ -n "$mine" ] && [ "$("$mine" version 2>/dev/null | sed -n 's/^Version \([0-9]*\).*/\1/p')" -ge 30 ] 2>/dev/null; then program=$mine
        else program=$data/platform-tools/adb; fi
    fi
    if [ ! -x "$program" ]; then
        case $(uname) in
            Darwin) system=darwin;;
            *) system=linux; case $(uname -m) in x86_64|amd64) ;; *) program=''; stop_here 'Google has no "platform-tools" for this kind of processor. Install the "adb" package of your system and open this again.';; esac;;
        esac
        need curl; need unzip
        say 'A free program from Google is needed: "platform-tools" (about 8 MB), which lets the PC talk to the TV.'
        say "It comes from Google's site and stays in this folder. By downloading it you accept its terms:"
        echo '  https://developer.android.com/studio/releases/platform-tools'
        yes 'Download it now?' || { program=''; stop_here 'It is not possible to go on without that program. Nothing was changed.'; }
        zip=$data/platform-tools.zip
        # Extracted beside and moved only when whole: half a program would look ready the next time.
        rm -rf "$data/new" "$data/platform-tools"
        if ! curl -fsSL --proto '=https' --proto-redir '=https' -o "$zip" "https://dl.google.com/android/repository/platform-tools-latest-$system.zip" || ! (cd "$data" && unzip -qo platform-tools.zip -d new) ||
            ! mv "$data/new/platform-tools" "$data/platform-tools" || [ ! -x "$program" ]; then
            program=''; rm -rf "$zip" "$data/new"
            stop_here "The download failed. Check this PC's internet connection and open this again."
        fi
        rm -rf "$zip" "$data/new"
        ok 'Downloaded.'
    fi
    # Network only: a phone plugged into USB is not touched and gets no prompt.
    export ADB_USB=0
    adb --one-device none start-server >/dev/null
}

# read_address question [port]: the address comes in $address.
read_address() {
    local ip end n good
    while :; do
        ask "$1"
        answer=$(printf '%s' "$answer" | tr -d ' ' | tr , .)
        ip=${answer%%:*}; end=''; has "$answer" : && end=${answer#*:}
        good=''
        if printf '%s' "$ip" | grep -qE '^([0-9]{1,3}\.){3}[0-9]{1,3}$'; then
            good=1
            for n in $(printf '%s' "$ip" | tr . ' '); do [ "$n" -gt 255 ] && good=''; done
        fi
        if [ -z "$good" ]; then warn 'It is four numbers separated by dots, like 192.168.1.50. Copy it from the TV screen.'; continue; fi
        if [ -z "$2" ]; then address=$ip; return; fi
        if ! printf '%s' "$end" | grep -qE '^[0-9]{2,5}$'; then warn 'The end is missing, after the colon, as in 192.168.1.50:37123.'; continue; fi
        address=$ip:$end; return
    done
}

is_ready() { [ "$(adb -s "$1" get-state | grep -c '^device *$')" -gt 0 ]; }

connect_with_code() {
    local pair code ip found i
    echo
    say 'On the TV: open "Wireless debugging" (press OK on the name) and turn the switch on.'
    say 'Then choose "Pair device with pairing code". Leave that screen open.'
    while :; do
        read_address 'Type the "IP address & Port" shown there, colon included' port; pair=$address
        code=''
        while [ ${#code} -ne 6 ]; do ask 'Type the 6-digit code'; code=$(printf '%s' "$answer" | tr -cd 0-9); done
        if has "$(adb pair "$pair" "$code")" 'Successfully paired'; then ok 'The TV accepted this PC.'; door=1; break; fi   # as in connect_tv: debugging is on already
        warn 'That did not work. The code and the end of the address change every time.'
        say '  Check that the PC and the TV are on the same Wi-Fi, go back one screen on the TV, open the code again and type the new numbers.'
    done
    ip=${pair%%:*}
    for i in 1 2 3 4 5 6 7 8; do
        found=$(adb mdns services | grep '_adb-tls-connect' | grep -oE "[0-9.]+:[0-9]+" | grep -F "$ip:" | head -1)
        if [ -n "$found" ]; then
            adb connect "$found" >/dev/null
            if is_ready "$found"; then tv=$found; return; fi
        fi
        sleep 1
    done
    echo
    say 'One more number. On the TV, press Back once: the "Wireless debugging" screen shows another "IP address & Port".'
    while :; do
        read_address 'Type that other address, colon included' port
        adb connect "$address" >/dev/null
        if is_ready "$address"; then tv=$address; return; fi
        warn 'The TV did not answer at that address. Check the end: it differs from the one shown with the code.'
    done
}

connect_over_network() {
    local place reply i
    echo
    if [ -n "$fire" ]; then say 'The address is in Settings > My Fire TV > About > Network, under "IP Address".'
    else
        say 'On the TV: turn on "USB debugging" (some say "Network debugging" or "ADB debugging").'
        say "The TV's address is in Settings > Network & Internet > (your Wi-Fi) > \"IP address\"."
    fi
    while :; do
        read_address "Type the TV's IP address"; place=$address:5555
        reply=$(adb connect "$place")
        if has "$reply" 'connected to' || has "$reply" authenticate; then
            door=1   # it answers: debugging is on already
            is_ready "$place" || say '  Look at the TV: tick "Always allow" and choose Allow or OK.'
            i=0
            while [ $i -lt 60 ]; do
                if is_ready "$place"; then tv=$place; return; fi
                sleep 1; i=$((i + 1))
                [ $((i % 5)) -eq 0 ] && adb connect "$place" >/dev/null
            done
            warn 'The TV did not give permission. If it never asked, turn debugging off and on and try again.'
        else
            warn 'The TV did not answer.'
            say '  Check that it is on, on the same Wi-Fi as the PC, with debugging on, and that the address is right.'
        fi
        say '  If this goes on, the device may not accept installation over the network. To give up, close this window: nothing was changed.'
        [ -n "$fire" ] && continue
        if yes 'Does the TV have a "Wireless debugging" option? If it does, use that one.'; then connect_with_code; return; fi
    done
}

connect_tv() {
    local features model
    title 'Let this PC reach the TV'
    say 'The PC and the TV must be on the same Wi-Fi. Names may differ a little from one TV to another.'
    yes 'Is the device an Amazon Fire TV?' && fire=1
    echo
    if [ -n "$fire" ]; then
        say '  1. On the TV, open Settings (the gear) > My Fire TV > About.'
        say '     Look at "Software Version". If it says Vega OS, or starts with 1, stop here: that model'
        say '     does not run Android apps, and there is no way to install this on it.'
        say "  2. Press the centre button 7 times on the first item in the list, the device's name."
        say '  3. Press Back, open "Developer options" and turn on "ADB debugging".'
        connect_over_network
    else
        say '  1. On the TV, open Settings (the gear) > System > About.'
        say '     On some devices it is Settings > Device Preferences > About.'
        say '  2. Go down to "Android TV OS build" (or "Build", or "Build number") and press OK 7 times in a row.'
        say '     It says "You are now a developer".'
        say '  3. Press Back once and open "Developer options".'
        echo
        say 'Go down the list. Which of these do you see?'
        say '  1 = Wireless debugging   (if it is there, choose this one)'
        say '  2 = only USB debugging, Network debugging or ADB debugging'
        answer=''
        while [ "$answer" != 1 ] && [ "$answer" != 2 ]; do ask 'Type 1 or 2'; done
        if [ "$answer" = 1 ]; then connect_with_code; else connect_over_network; fi
    fi
    door=1   # debugging is on: whoever stops from here on is reminded of it, until close_port says how it ended
    on_tv 'getprop ro.serialno'; serial=$(printf '%s' "$said" | tr -cd A-Za-z0-9)
    on_tv 'getprop ro.build.version.sdk'; sdk=$said
    case $sdk in ''|*[!0-9]*) stop_strange;; esac
    on_tv 'getprop ro.product.model'; model=$said
    on_tv 'getprop ro.build.version.release'
    before=$data/before-$serial.txt
    arrived=$data/theme-$serial.txt   # only while the theme has not arrived whole on a TV where the launcher was new: the files that did arrive, one per line
    ok 'Connected: {0}, Android {1}' "$model" "$said"
    on_tv 'pm list features'; features=$said
    has "$features" feature: || stop_strange   # without the list, a phone would not be recognized
    fire=''; has "$features" amazon.hardware.fire_tv && fire=1   # what the device says counts, not the answer
    if [ -z "$fire" ] && ! has "$features" android.software.leanback; then
        # Some boxes use plain Android. A phone gives itself away by its telephony.
        has "$features" android.hardware.telephony && stop_here 'This device does not look like a TV. Nothing was changed.'
        yes 'This device does not say it is an Android TV. Is it a box plugged into a TV?' || stop_here 'This device does not look like a TV. Nothing was changed.'
        warn 'Some parts may not work on it. UNDO puts it back as it was.'
    fi
    yes 'Is this your TV?' || stop_here 'Then the address belonged to another device. Nothing was changed.'
}

current_home() {
    on_tv 'cmd package resolve-activity --brief -a android.intent.action.MAIN -c android.intent.category.HOME'
    [ -n "$said" ] || stop_lost
    said=$(printf '%s\n' "$said" | tail -1)
}

close_port() {
    local i reply heard=''
    title 'Close the door'
    say 'Debugging was only needed to install. While it is on, another device on your Wi-Fi could try to change the TV.'
    if ! yes 'Turn debugging off now? (recommended)'; then warn 'It was left on. To turn it off: Developer options, on the TV.'; door=''; return; fi
    # The mark comes first: turning debugging off cuts the conversation. So there is no asking again, only a second try from the start.
    for i in 1 2; do
        try_tv true || break
        if has "$(adb -s "$tv" shell "echo $MARK; settings put global adb_wifi_enabled 0; settings put global adb_enabled 0")" $MARK; then heard=1; break; fi
    done
    door=''
    if [ -z "$heard" ]; then warn 'The TV did not answer.'; warn 'It was not possible to confirm that debugging is off. Look on the TV, in Developer options.'; return; fi
    sleep 3
    adb disconnect "$tv" >/dev/null
    # Only a refusal proves it: the TV is there and the door is closed. Silence may be a TV that went off before obeying.
    reply=$(adb connect "$tv")
    if has "$reply" 'connected to'; then warn 'The TV still answers. Turn debugging off on the TV, in Developer options, and restart it.'
    elif has "$reply" refused; then ok 'Debugging is off.'
    else warn 'It was not possible to confirm that debugging is off. Look on the TV, in Developer options.'; fi
}
