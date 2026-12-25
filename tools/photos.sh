#!/usr/bin/env bash
# Sends the person's own pictures to the TV from a Mac or Linux, like photos.ps1. Opened by PHOTOS.sh.
# They go from the folder to the TV's home screen and nowhere else. There a picture is called by the SHA-256 of its file. Its name, and the
# answers of adb that have it, are never shown nor written down: only numbers are said.
. "$(dirname "$0")/common.sh"
folder=$root/photos
uri=content://$LAUNCHER.theme/photos
box=/data/local/tmp/better-tv   # where a picture is on its way: closed to the TV's other apps, which can read the folder it is in
most=200; heavy=41943040   # as in Photos.java, of the home screen

sum_of() {
    if type -P sha256sum >/dev/null; then sha256sum
    elif type -P shasum >/dev/null; then shasum -a 256
    else openssl dgst -sha256; fi 2>/dev/null < "$1" | grep -oE '[0-9a-f]{64}'
}

# The pictures of the folder: their files in $files and, in the same order, their sums in $sums. The same one twice counts once. The files too
# big for the TV, the ones of other kinds and the ones that cannot be read are only counted.
read_folder() {
    local f size sum
    files=(); sums=(); here=' '; big=0; others=0; locked=0
    while IFS= read -r -d '' f; do
        case $f in
            *.[Jj][Pp][Gg]|*.[Jj][Pp][Ee][Gg]|*.[Pp][Nn][Gg]|*.[Ww][Ee][Bb][Pp]|*.[Hh][Ee][Ii][CcFf]) ;;
            *) others=$((others + 1)); continue;;
        esac
        size=$( (wc -c < "$f") 2>/dev/null | tr -cd 0-9)
        if [ -n "$size" ] && [ "$size" -gt $heavy ]; then big=$((big + 1)); continue; fi
        sum=''; [ -n "$size" ] && sum=$(sum_of "$f")
        if [ -z "$sum" ]; then locked=$((locked + 1)); continue; fi
        has "$here" " $sum " && continue
        here="$here$sum "; files+=("$f"); sums+=("$sum")
    done < <(find "$folder/" -mindepth 1 -name '.*' -prune -o -type f -print0 2>/dev/null)   # without what a Mac or a phone keeps hidden
    # A link to something somewhere else is not followed. The person sees its pictures here, so nothing may be taken for gone.
    locked=$((locked + $(find "$folder/" -mindepth 1 -name '.*' -prune -o -type l -print 2>/dev/null | wc -l)))
    find "$folder/" >/dev/null 2>&1 || locked=$((locked + 1))   # a folder inside it that does not open
}

# The photos of the TV: their sums in $there_sums, between spaces, and how many in $count. It fails when the TV's home screen does not know about them.
read_tv() {
    on_tv "content query --uri $uri"
    there_sums=" $(printf '%s\n' "$said" | grep -oE 'photo=[0-9a-f]{64}' | cut -c7- | tr '\n' ' ')"
    count=$(printf '%s' "$there_sums" | wc -w | tr -cd 0-9)
    has "$said" photo=ready
}

# Leaves in $failed how many the TV did not take, and in $full whether its room ended.
send_photos() {
    local i try good reply total=0 n=0
    tried=(); full=''
    for i in "${!sums[@]}"; do has "$there_sums" " ${sums[$i]} " || total=$((total + 1)); done
    [ $total = 0 ] && return
    boxed=1
    on_tv "rm -rf $box; mkdir $box && chmod 700 $box && echo made"
    [ "$said" = made ] || stop_strange
    for i in "${!sums[@]}"; do
        has "$there_sums" " ${sums[$i]} " && continue
        n=$((n + 1)); good=''
        printf '\r  %s ' "$(t 'Sending {0} of {1}' $n $total)"
        for try in 1 2; do   # the connection may drop on the way: the file goes again, from the start
            reply=$(adb -s "$tv" push "${files[$i]}" $box/photo)
            if has "$reply" '1 file pushed'; then
                try_tv "content write --uri $uri/${sums[$i]} < $box/photo; rm -f $box/photo" || { echo; stop_lost; }
                case $said in *'no more room for photos'*) full=1;; *[Ee]rror*|*Exception*|*'No such file'*) ;; *) good=1;; esac
            else
                has "$reply" 'No space left on device' && full=1
                try_tv true || { echo; stop_lost; }
            fi
            [ -n "$good$full" ] && break
        done
        [ -n "$full" ] && break
        tried+=("${sums[$i]}")
    done
    echo
}

boxed=''
clear_box() { [ -n "$boxed" ] && adb -s "$tv" shell "rm -rf $box" >/dev/null; boxed=''; }
trap 'clear_box; finish' EXIT

echo
say 'This sends your own pictures to the TV, for the wallpaper and the screensaver.'
say 'They go from this computer to the TV and nowhere else. The TV keeps a copy of each one in the size of its screen, without the data on where and when it was taken.'
mkdir -p "$folder" 2>/dev/null || stop_here 'The installer cannot write in its own folder. Move the project folder to another place, such as Documents, and open this again. Nothing was changed.'
read_folder
if [ ${#sums[@]} = 0 ]; then
    echo
    say 'Put a copy of your pictures (JPG, PNG, WEBP or HEIC) in this folder:'
    printf '  %s\n' "$folder"
    ask 'Press Enter when they are there, or to only take photos off the TV'
    read_folder
fi
prepare_adb
connect_tv
title 'Your photos'
on_tv "rm -rf $box"   # one that a lost connection left on its way: it still has everything the camera wrote, and must not wait for a new photo
installed $LAUNCHER
[ $there = no ] && stop_here 'The new home screen is not on this TV yet. Open INSTALL.'
read_tv || stop_here 'The home screen of this TV does not know about photos yet. Open INSTALL to update it, and then open this again.'
say 'Pictures in the folder: {0}. Photos on the TV: {1}.' ${#sums[@]} "$count"
[ $others = 0 ] || say '  Files of other kinds, left alone: {0}' $others
gone=()
for sum in $there_sums; do has "$here" " $sum " || gone+=("$sum"); done
if [ $locked != 0 ]; then warn 'Files that could not be read on this computer: {0}. To be safe, no photo will be taken off the TV now.' $locked
elif [ ${#gone[@]} != 0 ]; then
    say 'On the TV and not in this folder: {0}' ${#gone[@]}
    if yes 'Take them off the TV?'; then
        if [ ${#gone[@]} = "$count" ]; then on_tv "content delete --uri $uri"
        else
            some=''; n=0
            for sum in "${gone[@]}"; do
                some="$some; content delete --uri $uri/$sum"; n=$((n + 1))
                if [ $((n % 10)) = 0 ]; then on_tv "${some#; }"; some=''; fi
            done
            [ -n "$some" ] && on_tv "${some#; }"
        fi
    fi
fi
send_photos
clear_box
read_tv || stop_lost
failed=$big
for sum in "${tried[@]}"; do has "$there_sums" " $sum " || failed=$((failed + 1)); done
[ $failed = 0 ] || warn 'Pictures the TV could not open: {0}. They are broken, too big or of a kind it does not know. Saved again as JPG, they usually work.' $failed
[ -n "$full" ] && warn 'The TV has no room for more photos. It takes up to {0}, and always keeps some space free.' $most
ok 'Photos on the TV: {0}' "$count"
[ "$count" = 0 ] || say 'To see them, on the TV: Launcher settings > Wallpaper > My photos. Only in the screensaver: Launcher settings > Screensaver > Pictures.'
close_port
exit 0
