#!/usr/bin/env bash
# Puts the TV back as it was, from a Mac or Linux. In the Terminal: bash UNDO.sh   (on Windows, use UNDO.cmd)
cd "$(dirname "$0")" && exec bash tools/undo.sh "$@"
