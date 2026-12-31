#!/usr/bin/env bash
set -euo pipefail

root=$(cd "$(dirname "$0")/.." && pwd)
mkdir -p "$root/build"
src=$(mktemp -d "$root/build/mobium-src.XXXXXXXX")
trap 'rm -rf "$src"' EXIT

git clone --quiet --depth 1 --branch v0.2.0 https://github.com/mobiumdev/mobium.git "$src"
cd "$src"
[[ $(git rev-parse HEAD) == 56102ab4b12096b87ab221249406c8ab36db04da ]] || {
    echo "Unexpected Mobium revision" >&2
    exit 1
}
git apply --unidiff-zero "$root/scripts/mobium-waydroid.patch"
go build -mod=readonly -o "$root/build/mobium" ./cmd/mobium
