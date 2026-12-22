#!/usr/bin/env bash
# Nocturne client entrypoint (Forge 1.8.9, Linux/XWayland).
set -euo pipefail
root=$(cd "$(dirname "$0")" && pwd)
state=${NOCTURNE_STATE:-${NOCTURNE_GUI_STATE:-$root/state}}
mkdir -p "$state"
export NOCTURNE_STATE="$state"
export NOCTURNE_GUI_STATE="$state"
gui="$root/gui/target/debug/nocturne-gui"
if [[ ! -x $gui ]]; then
    cargo build --manifest-path "$root/gui/Cargo.toml"
fi
"$gui" >"$state/gui.log" 2>&1 &
gui_pid=$!
trap 'kill "$gui_pid" 2>/dev/null || true' EXIT
"$root/probe/forge189/run.sh" --markers "$@"
