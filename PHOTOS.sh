#!/usr/bin/env bash
# Sends your own pictures to the TV from a Mac or Linux. In the Terminal: bash PHOTOS.sh   (on Windows, use PHOTOS.cmd)
cd "$(dirname "$0")" && exec bash tools/photos.sh "$@"
