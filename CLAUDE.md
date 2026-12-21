# CLAUDE.md

`AGENTS.md` is a symlink to this file — edit this one.

## Project

`mage-mods` builds and publishes the Fabric **client modpack** ("Mage Realism")
for the private Minecraft server. `config/pack-info.json` is the source of truth
for pack name, version, and targeted Minecraft/Fabric versions.

The server lives in the separate `mage-server` repo, which owns all server and
DNS setup; record none of it here. Nothing in this repo deploys the server. The
old Apex Hosting FTP deploy was removed (dead). `build:server` and
`config/mods-server.json` are leftovers from when this repo did both.

## Layout

- `config/*.json` — declarative pack definition. `mods-client.json` /
  `mods-server.json` pin mods by Modrinth `projectId` + `fileId`;
  `local-overrides.json` lists paid/manual assets from `~/Downloads` that are
  not redistributable and go only into local builds.
- `scripts/` — build/publish tooling (Node/Bun).
- `src/` — `client/`, `server/`, `shared/` override trees, plus in-repo Fabric
  mods under `client-mods/` (`cubewheel`, `hammerharvest`, `hotbarcycle`).
- `build/` — generated output, gitignored.

## Commands

Scripts that need secrets are wrapped in `sh scripts/with-secrets.sh`, which
runs `op run` against the 1Password Environment (or skips it when claudemux
already injected that Environment). Use the package scripts, not
`bun scripts/*.js` directly, or `MODRINTH_TOKEN` will be missing. There is no
`.env`; `.env.example` only names the variable.

```bash
bun run build            # all packs (build:client / build:server for one)
bun run upload           # publish versions to Modrinth
bun run check-versions   # ask Modrinth for newer mod versions
bun run update-versions  # bump pinned fileIds in config/mods-*.json
bun run install:liz      # push newest CubeWheel jar to Liz's PC (install:siegfried for her desktop)
```

`install:liz` (`scripts/install-cubewheel-liz.sh`) uploads the jar to S3,
presigns it, and has SSM download, hash-check and swap it in; it refuses while
`javaw` is running. Don't use the old base64-SSM or LAN `http.server` routes.

## Conventions

- Mods are pinned by `fileId` deliberately, some to avoid broken betas. Read
  the commit that introduced a pin before loosening it.
- Prefer the Modrinth API for mod research; no confirmation needed.
- Memory: mem0 (`search_memories`).
