This is Frog Mountain, a massively multiplayer online game.

Frog Mountain is written entirely in Java. It relies on LibGDX and TeaVM to build the web client. There is also a
desktop JVM client built using LibGDX and LWJGL3, but it is only used for development and debugging. The server will use
Netty to handle UDP communication with the client. There is no database or persistent storage of player progress.

The project comprises five Gradle subprojects:

- `shared` - Code common to both the client and the server.
- `core` - Code common to both clients, but not used by the server.
- `lwjgl3` - Code unique to the desktop JVM client.
- `teavm` - Code unique to the HTML/JS/WASM web client.
- `server` - Code unique to the backend server.

## Requirements file guide

Frog Mountain a submission to The MMO Server Challenge and must comply with the [requirements](requirements).

Use this index to decide whether a requirements file is relevant. Read `README.md`, `PRD.md`, `docs/CORE.md`, and
`docs/PROTOCOL.md` for challenge-wide rules; read implementation files only when they affect behaviour or serve as
reference code.

### Top-level and data

- [requirements/README.md](requirements/README.md) - Challenge overview, submission contract, local setup, conformance
  checks, benchmark flow, and scoring rules. Start here.
- [requirements/PRD.md](requirements/PRD.md) - Detailed product design and rationale, including the Tidepool reference
  game, protocol goals, load testing, and server architecture.
- [requirements/Cargo.toml](requirements/Cargo.toml) - Rust workspace manifest defining the shared, server, bot, and
  bridge crates and their release build profile. Workspace-specific, and only as written for the reference Tidepool
  implementation; the bot and bridge implementations may be useful patterns for other submissions.
- [requirements/Cargo.lock](requirements/Cargo.lock) - Generated dependency lockfile for the Rust workspace,
  including Tidepool and its bridge/server dependencies. Workspace-specific dependency metadata, not a guide to
  application behaviour.
- [requirements/LICENSE](requirements/LICENSE) - MIT license for the challenge repository and submissions.
- [requirements/data/core.json](requirements/data/core.json) - Machine-readable frozen core world, terrain, hotspot, and
  USE outcome constants used by the implementation and bots.
- [requirements/data/game_data.json](requirements/data/game_data.json) - Tidepool-specific species, zones, boats, loot
  boxes, rarity, fight, and progression data.
- [requirements/data/tidepool_terrain.txt](requirements/data/tidepool_terrain.txt) - The 400×400 Tidepool terrain map;
  includes free-layer and hotspot headers plus land, pier, shore, nearshore, and offshore cells.

### Core contract documentation

- [requirements/docs/CORE.md](requirements/docs/CORE.md) - Frozen v1 rules: world size, movement and terrain,
  visibility, frames, USE odds, hotspot path, bot checks, and scoring. Read before protocol or gameplay changes.
- [requirements/docs/PROTOCOL.md](requirements/docs/PROTOCOL.md) - Exact v1 UDP handshake, datagram layout, two-lane
  reliable transport, tick semantics, core opcodes, and Tidepool extension opcodes.

### Shared Rust library (`crates/common`)

- [requirements/crates/common/Cargo.toml](requirements/crates/common/Cargo.toml) - Manifest for the shared `tide` Rust
  crate.
- [requirements/crates/common/src/lib.rs](requirements/crates/common/src/lib.rs) - Shared-crate module list and public
  exports.
- [requirements/crates/common/src/core.rs](requirements/crates/common/src/core.rs) - Core constants, exact movement and
  terrain stepping, hotspot path generation, and USE data types.
- [requirements/crates/common/src/data.rs](requirements/crates/common/src/data.rs) - Serde models and loader for
  Tidepool's `game_data.json`.
- [requirements/crates/common/src/map.rs](requirements/crates/common/src/map.rs) - Terrain-map parsing, validation,
  connectivity, flow fields, and hotspot-cell snapping.
- [requirements/crates/common/src/proto.rs](requirements/crates/common/src/proto.rs) - Low-level frame encoding/decoding
  and parsing of core client messages.
- [requirements/crates/common/src/rng.rs](requirements/crates/common/src/rng.rs) - SplitMix64 and the deterministic
  hotspot random-number implementation.
- [requirements/crates/common/src/rules.rs](requirements/crates/common/src/rules.rs) - Tidepool fishing formulas: stat
  effects, bite timing, weights, values, box odds, pity, and replay checks.
- [requirements/crates/common/src/sim.rs](requirements/crates/common/src/sim.rs) - Deterministic Rust fishing-fight
  simulation used to replay browser fight inputs.
- [requirements/crates/common/src/terrain.rs](requirements/crates/common/src/terrain.rs) - Tidepool coastline, zones,
  towns, docks, piers, structures, and terrain geometry.
- [requirements/crates/common/src/udp.rs](requirements/crates/common/src/udp.rs) - Shared UDP constants, packet
  parsing/building, reliable sequencing, and reference client connection state.
- [requirements/crates/common/examples/gen_terrain.rs](requirements/crates/common/examples/gen_terrain.rs) - Generates
  Tidepool's text terrain map from the coastline and zone geometry.

### Reference server (`crates/server`)

- [requirements/crates/server/Cargo.toml](requirements/crates/server/Cargo.toml) - Manifest for the Tidepool server
  binary and its dependencies.
- [requirements/crates/server/src/main.rs](requirements/crates/server/src/main.rs) - Server entry point, CLI arguments,
  transport selection, terrain loading, and startup.
- [requirements/crates/server/src/game.rs](requirements/crates/server/src/game.rs) - Main 20 Hz game simulation:
  players, movement, visibility, fishing, economy, frenzy, and extension messages.
- [requirements/crates/server/src/net.rs](requirements/crates/server/src/net.rs) - Network I/O abstractions, sessions,
  datagram segmentation, queues, and TCP/UDP event plumbing.
- [requirements/crates/server/src/udp.rs](requirements/crates/server/src/udp.rs) - High-performance UDP socket threads,
  handshakes, reliable delivery, send batching, and tick snapshots.

### Load generator and referee (`crates/bot`)

- [requirements/crates/bot/Cargo.toml](requirements/crates/bot/Cargo.toml) - Manifest for the `tide-bot` conformance and
  benchmark executable.
- [requirements/crates/bot/src/main.rs](requirements/crates/bot/src/main.rs) - Bot CLI, run modes, pass thresholds,
  conformance checklist, ramp/hold orchestration, and reporting.
- [requirements/crates/bot/src/metrics.rs](requirements/crates/bot/src/metrics.rs) - Histograms and aggregate timing,
  latency, visibility, USE, bandwidth, and tick metrics.
- [requirements/crates/bot/src/nav.rs](requirements/crates/bot/src/nav.rs) - Terrain-aware bot navigation using flow
  fields and valid layer transitions.
- [requirements/crates/bot/src/shard.rs](requirements/crates/bot/src/shard.rs) - Bot population behaviour, network
  sessions, cross-check state, movement, USE, terrain, and protocol parsing.

### Browser/WebSocket bridge and browser client

- [requirements/crates/bridge/Cargo.toml](requirements/crates/bridge/Cargo.toml) - Manifest for the WebSocket-to-UDP/TCP
  bridge.
- [requirements/crates/bridge/src/main.rs](requirements/crates/bridge/src/main.rs) - Axum bridge server, static web
  serving, WebSocket proxy, and relay transport setup.
- [requirements/web/index.html](requirements/web/index.html) - Tidepool browser page structure, HUD, minimap, chat,
  shop, fight UI, and join screen.
- [requirements/web/app.js](requirements/web/app.js) - Browser protocol handling, controls, state, fishing/fight UI,
  economy, chat, and canvas orchestration.
- [requirements/web/fish.js](requirements/web/fish.js) - SVG rendering for Tidepool fish species and catch displays.
- [requirements/web/sim.js](requirements/web/sim.js) - JavaScript port of the deterministic fight simulation; compare
  with Rust `sim.rs`.
- [requirements/web/terrain.js](requirements/web/terrain.js) - Browser-side Tidepool geometry and terrain-map
  loading/movement helpers.
- [requirements/web/style.css](requirements/web/style.css) - Tidepool visual theme and layout styles.

### Submission scripts

- [requirements/entry/install.sh](requirements/entry/install.sh) - Reference root setup script that installs Rust and
  build tools on clean Ubuntu.
- [requirements/entry/build.sh](requirements/entry/build.sh) - Reference normal-user build script for the release server
  binary.
- [requirements/entry/run.sh](requirements/entry/run.sh) - Reference foreground launcher for UDP server ports and the
  Tidepool terrain map.
- [requirements/entry/setup.sh](requirements/entry/setup.sh) - Optional post-tuning entry hook; this reference
  implementation has no extra settings.
- [requirements/scripts/dev.sh](requirements/scripts/dev.sh) - Local all-in-one developer launcher for server, bridge,
  and background bots.

### Linux and benchmark operations

- [requirements/ops/tune-linux.sh](requirements/ops/tune-linux.sh) - Root Linux tuning for file descriptors, UDP/socket
  buffers, queues, conntrack, and receive packet steering.
- [requirements/ops/tidepool.service](requirements/ops/tidepool.service) - Example systemd unit for running an entry as
  a foreground service.
- [requirements/ops/bench/pick.sh](requirements/ops/bench/pick.sh) - GitHub-runner script that selects a submission
  folder and validates one-folder/one-PR benchmark rules.
- [requirements/ops/bench/launch.sh](requirements/ops/bench/launch.sh) - Launches and coordinates AWS
  server/load-generator instances for an official benchmark.
- [requirements/ops/bench/drive.sh](requirements/ops/bench/drive.sh) - Runs install/build/conformance/ramp/hold stages
  on benchmark machines and uploads results.
- [requirements/ops/bench/report.py](requirements/ops/bench/report.py) - Converts benchmark JSON/logs into the PR
  comment and GitHub summary.
- [requirements/ops/bench/stack.yml](requirements/ops/bench/stack.yml) - CloudFormation stack for benchmark AWS boxes,
  OIDC, IAM, placement, security, and result storage.

### GitHub Actions

- [requirements/.github/workflows/ci.yml](requirements/.github/workflows/ci.yml) - Runs Rust tests and the
  Tidepool/submission conformance checks in clean Ubuntu containers.
- [requirements/.github/workflows/benchmark.yml](requirements/.github/workflows/benchmark.yml) - Manual or
  label-triggered official benchmark workflow with AWS and PR reporting.
- [requirements/.github/workflows/benchmark-label.yml](requirements/.github/workflows/benchmark-label.yml) - Starts the
  benchmark workflow when a PR receives the `benchmark` label.
- [requirements/.github/workflows/benchmark-reaper.yml](requirements/.github/workflows/benchmark-reaper.yml) - Hourly
  safety workflow that terminates stale benchmark instances.

### Cross-language validation tools

- [requirements/tools/sim_parity.mjs](requirements/tools/sim_parity.mjs) - Node wrapper that prints JavaScript fight-sim
  results for Rust parity tests.
