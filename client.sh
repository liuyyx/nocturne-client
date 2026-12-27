#!/usr/bin/env bash
# Nocturne client entrypoint (Forge 1.8.9, Linux/XWayland).
set -euo pipefail
root=$(cd "$(dirname "$0")" && pwd)
state=${NOCTURNE_STATE:-${NOCTURNE_GUI_STATE:-$HOME/.nocturne/state}}
game=${NOCTURNE_GAME_DIR:-$HOME/.nocturne/game}
mkdir -p "$state" "$game"
state=$(cd "$state" && pwd)
game=$(cd "$game" && pwd)
export NOCTURNE_STATE="$state"
export NOCTURNE_GUI_STATE="$state"
export NOCTURNE_GAME_DIR="$game"
usage() {
    echo "Usage: $0 [--overlay] [--rebuild]"
    echo "       $0 --import-save <save-dir>"
    echo "  --overlay  transparent overlay GUI; hold Right Shift to show, release to hide"
}
overlay=0
import_save=0
save_src=""
run_args=()
while [[ $# -gt 0 ]]; do
    case "$1" in
        --overlay)
            overlay=1
            shift
            ;;
        --import-save)
            import_save=1
            if [[ $# -lt 2 || -z ${2:-} ]]; then
                usage >&2
                exit 1
            fi
            save_src=$2
            shift 2
            ;;
        -h|--help)
            usage
            exit 0
            ;;
        *)
            run_args+=("$1")
            shift
            ;;
    esac
done
if [[ $import_save == 1 ]]; then
    if [[ ! -d $save_src ]]; then
        echo "Save directory not found: $save_src" >&2
        exit 1
    fi
    name=$(basename "${save_src%/}")
    target="$game/saves/$name"
    if [[ -e $target ]]; then
        echo "Save already exists: $target" >&2
        exit 1
    fi
    mkdir -p "$game/saves"
    cp -R "$save_src" "$target"
    echo "Imported save: $target"
    exit 0
fi
python3 -B "$root/probe/targets.py" validate forge:1.8.9 >/dev/null
gui="$root/gui/target/debug/nocturne-gui"
if [[ ! -x $gui ]] \
        || [[ -n $(find "$root/gui/src" "$root/gui/Cargo.toml" "$root/gui/Cargo.lock" \
            -type f -newer "$gui" -print -quit 2>/dev/null) ]]; then
    cargo build --manifest-path "$root/gui/Cargo.toml"
fi
echo "State: $state"
echo "Game: $game"
if [[ $overlay == 1 ]]; then
    echo "Overlay: hold Right Shift to show, release to hide"
fi
echo "Stop: Ctrl-C (closes GUI and game)"
if [[ $overlay == 1 ]]; then
    "$gui" --overlay >"$state/gui.log" 2>&1 &
else
    "$gui" >"$state/gui.log" 2>&1 &
fi
gui_pid=$!
trap 'kill "$gui_pid" 2>/dev/null || true' EXIT
"$root/probe/forge189/run.sh" --product "${run_args[@]}"
