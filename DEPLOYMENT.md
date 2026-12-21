# Deployment Guide - Minecraft Mage Modpack

This guide documents the complete deployment process for releasing new versions of the Minecraft Mage modpack.

Server deployment is not done from this repo; it lives in the separate `mage-server` repo.

## Prerequisites

1. **Environment Setup**
   - bun and the 1Password `op` CLI installed (every script that needs
     `MODRINTH_TOKEN` runs through `scripts/with-secrets.sh`, which calls `op run`
     (skipped when claudemux already injected the Environment))
   - All dependencies installed (`bun install`)
   - `MODRINTH_TOKEN` (Modrinth API Personal Access Token), injected from the
     1Password Environment by `scripts/with-secrets.sh` (there is no `.env`)

2. **Project Structure**
   - `/config/pack-info.json` - Main modpack metadata and version
   - `/config/upload-config.json` - Upload configuration and changelog
   - `/config/mods-client.json` - Client mod configuration
   - `/config/mods-server.json` - Server mod configuration

## Deployment Process

### 1. Version Management

**Update Version Numbers:**
```bash
# Edit version in pack-info.json
vim config/pack-info.json
# Change: "version": "1.0.9" → "version": "1.1.0"

# Update package.json (build system version)
vim package.json  
# Change: "version": "1.0.0" → "version": "1.1.0"
```

**Update Changelog:**
```bash
# Edit upload-config.json with new version's changes
vim config/upload-config.json
# Update the changelog field with new features/changes
```

### 2. Mod Configuration

**Adding New Mods:**
1. Research mods on Modrinth for correct project IDs and file IDs
2. Add to `/config/mods-client.json` (`/config/mods-server.json` is a leftover
   from when this repo also built the server; it only feeds the leftover
   server pack, still built and uploaded by default):
   ```json
   {
     "name": "Mod Name",
     "projectId": "modrinth-project-id", 
     "fileId": "modrinth-file-id",
     "filename": "mod-filename.jar",
     "side": "both|client|server"
   }
   ```

**Mod Configuration Files:**
- Store in `/src/shared/config/` 
- Files are automatically copied to build directories
- Example: `/src/shared/config/enchancement.json`

### 3. Build Process

**Build All Packs:**
```bash
npm run build
```

This creates (names come from `name` and `version` in `config/pack-info.json`,
e.g. `mage-realism-client-<version>`):
- `build/mage-realism-client-<version>.mrpack` - Standard client pack
- `build/mage-realism-client-<version>-enhanced.mrpack` - Client with shaders/resource packs
- `build/mage-realism-server-<version>.mrpack` - Server pack (leftover)
- `build/mage-realism-client-<version>-prism.zip` - Prism Launcher format
- `build/mage-realism-server-<version>-prism.zip` - Server Prism format (leftover)

**Individual Builds:**
```bash
npm run build:client   # Currently builds all packs (--client is ignored)
npm run build:server   # Currently builds all packs (--server is ignored)
```

### 4. Upload to Modrinth

**Upload Packs:**
```bash
npm run upload          # Upload every project in config/upload-config.json
npm run upload:client   # Legacy client-base project only (same .mrpack as client-realism)
npm run upload:enhanced # Enhanced client only
npm run upload:server   # Server only
```

### 5. Git Version Control

**Create Release:**
```bash
git add .
git commit -m "v1.1.0: Add new mods and features

🤖 Generated with [Claude Code](https://claude.ai/code)

Co-Authored-By: Claude <noreply@anthropic.com>"
git tag v1.1.0
git push origin main --tags
```

## Troubleshooting

### Common Issues

**Mod Download Failures:**
- Check Modrinth project IDs and file IDs are correct
- Verify mod compatibility with the Minecraft/Fabric versions in `config/pack-info.json`
- Use Modrinth API to get latest file IDs

**Build Failures:**
- Ensure all dependencies are installed
- Check mod configuration JSON syntax
- Verify file paths in mod configs
- A pack build throws `Local client mod is not built` unless the hammerharvest
  jar exists in `src/client-mods/hammerharvest/build/libs/`. Build it first:
  `(cd src/client-mods/hammerharvest && ./gradlew build)`

### File Locations

- **Version Control**: `config/pack-info.json`
- **Changelog**: `config/upload-config.json`  
- **Mod Lists**: `config/mods-client.json`, `config/mods-server.json`
- **Mod Configs**: `src/shared/config/`
- **Build Output**: `build/`
- **Secrets**: 1Password Environment via `scripts/with-secrets.sh`

### Scripts Available

```bash
npm run build           # Build all packs
npm run build:client    # Currently builds all packs (flag ignored)
npm run build:server    # Currently builds all packs (flag ignored)
npm run upload          # Upload every project in config/upload-config.json
npm run upload:client   # Upload legacy client-base project to Modrinth (same .mrpack as client-realism)
npm run upload:enhanced # Upload enhanced client to Modrinth
npm run upload:server   # Upload server to Modrinth
npm run clean           # Clean build artifacts
npm run clean:all       # Clean all build directories
```

## Complete Deployment Checklist

- [ ] Update version in `config/pack-info.json`
- [ ] Update version in `package.json`
- [ ] Update changelog in `config/upload-config.json`
- [ ] Add/update mod configurations if needed
- [ ] Add/update mod config files in `src/shared/config/`
- [ ] Run `npm run build` and verify success
- [ ] Run `npm run upload` to publish every project in `config/upload-config.json`
- [ ] Verify each project uploaded: client-realism, client-base, client-enhanced, and server
- [ ] Test client download and connection
- [ ] Create git commit and tag
- [ ] Push to repository

This process ensures consistent, reliable deployments of the Minecraft Mage modpack across all platforms.