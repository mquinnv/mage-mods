# Deployment Guide - Minecraft Mage Modpack

This guide documents the complete deployment process for releasing new versions of the Minecraft Mage modpack.

Server deployment is not done from this repo; it lives in the separate `mage-server` repo.

## Prerequisites

1. **Environment Setup**
   - bun and the 1Password `op` CLI installed (every script runs through
     `scripts/with-secrets.sh`, which calls `op run`)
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
2. Add to both `/config/mods-client.json` and `/config/mods-server.json`:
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

This creates:
- `build/minecraft-mage-client-1.x.x.mrpack` - Standard client pack
- `build/minecraft-mage-client-1.x.x-enhanced.mrpack` - Client with shaders/resource packs
- `build/minecraft-mage-server-1.x.x.mrpack` - Server pack
- `build/minecraft-mage-client-1.x.x-prism.zip` - Prism Launcher format
- `build/minecraft-mage-server-1.x.x-prism.zip` - Server Prism format

**Individual Builds:**
```bash
npm run build:client   # Currently builds all packs (--client is ignored)
npm run build:server   # Currently builds all packs (--server is ignored)
```

### 4. Upload to Modrinth

**Upload Packs:**
```bash
npm run upload          # Upload all variants (client, enhanced, server)
npm run upload:client   # Client only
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
- Verify mod compatibility with Minecraft 1.20.1 Fabric
- Use Modrinth API to get latest file IDs

**Build Failures:**
- Ensure all dependencies are installed
- Check mod configuration JSON syntax
- Verify file paths in mod configs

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
npm run upload          # Upload all variants to Modrinth
npm run upload:client   # Upload client to Modrinth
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
- [ ] Run `npm run upload` to publish all variants to Modrinth
- [ ] Verify all variants uploaded: client, enhanced, and server
- [ ] Test client download and connection
- [ ] Create git commit and tag
- [ ] Push to repository

This process ensures consistent, reliable deployments of the Minecraft Mage modpack across all platforms.