#!/bin/sh
# Builds "Habit Tracker 2027.exe" on Linux. Needs Go and mingw-w64 (windres).
set -e
cd "$(dirname "$0")"
cp ../docs/index.html index.html      # the program shows the same page as the web version
x86_64-w64-mingw32-windres app.rc -O coff -o rsrc_windows_amd64.syso
go get golang.org/x/sys@latest
go mod tidy
CGO_ENABLED=0 GOOS=windows GOARCH=amd64 go build -trimpath -ldflags "-H windowsgui -s -w" -o "Habit Tracker 2027.exe" .
