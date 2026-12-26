#!/bin/sh
# Runs the emulator on a virtual display and serves that display to a web browser on port 6080.
set -e
export DISPLAY=:0

rm -f /tmp/.X0-lock
Xvnc "$DISPLAY" -geometry 640x1080 -depth 24 -localhost -SecurityTypes None -AlwaysShared &
until [ -S /tmp/.X11-unix/X0 ]; do sleep 0.1; done
openbox &
websockify --web /usr/share/novnc 6080 localhost:5900 &

exec emulator -avd test -no-audio -no-boot-anim -no-snapshot -gpu swiftshader_indirect -memory 3072 -cores 4
