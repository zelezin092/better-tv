#!/usr/bin/env bash
# Changes the voice assistant's key from a Mac or Linux. In the Terminal: bash CHANGE-KEY.sh   (on Windows, use CHANGE-KEY.cmd)
cd "$(dirname "$0")" && exec bash tools/setup.sh --key-only "$@"
