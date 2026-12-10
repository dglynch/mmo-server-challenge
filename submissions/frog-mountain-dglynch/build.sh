#!/usr/bin/env bash
set -euo pipefail

cd "$(dirname "$0")" && gradle server:installDist teavm:gdx_teavm_web_wasm_release_build --no-daemon
mkdir -p web && rm -rf web/* web/.[!.]* && cp -a teavm/build/dist/wasm/release/webapp/. web/
