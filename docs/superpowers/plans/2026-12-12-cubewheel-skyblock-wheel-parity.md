# CubeWheel: Skyblock wheel parity, TPA on Skyblock, Commands bar

Michael, 2026-12-12, playing Skyblock more:
- "need tpa back on the wheel"
- "buttons in the same order as survival, as much as possible. it is disorienting switching back and forth"
- "the heal/feed/craft/fly thing should be more obviously a command bar. it kinda looks like it is just heal.
  i kinda want the last run of those to be pinned to the default action" -- for BOTH Skyblock and Survival.
- "on SB sell should be labeled Sell All, because that's all it does"
- "jobs should really be tasks and run /tasks" (Skyblock slot 3). Leave `skyblockRefreshCommands` (`/jobs`) alone:
  the Skyblock tracker reads its menus from the /jobs hub. More > Progress gains Tasks `/tasks` first.

Mod: `src/client-mods/cubewheel` (J = src/main/java/net/mage/cubewheel, T = src/test/java/net/mage/cubewheel).

## 1. Skyblock wheel mirrors Survival slot for slot (14 slices, same angles)

| # | Survival (unchanged)                  | Skyblock (new default)                                                              |
|---|---------------------------------------|-------------------------------------------------------------------------------------|
| 0 | Sushi (Spawners)                      | Island `/is go`; arc: Island menu `/is`, Island vault `/is vault`                    |
| 1 | Homes                                 | Island home `/is home`; arc: Island homes `/is homes`                               |
| 2 | Teleporter (Back)                     | Spawn `/spawn`; arc: Back `/back`                                                   |
| 3 | Jobs                                  | **Tasks** `/tasks` (icon iron_pickaxe). Michael: "jobs should really be tasks and run /tasks" |
| 4 | Shop (Kilton, Auction house)          | Shop `/shop`; arc: Auction house `/ah`, Cubit shop `/cubitshop`                     |
| 5 | Sell (Sell hand, Sell all)            | **Sell all** `/sell` (label change only)                                            |
| 6 | Vaults                                | Vaults (dynamic, All vaults `/pv`)                                                  |
| 7 | Commands bar (see 3)                  | Commands bar (see 3)                                                                |
| 8 | Isles                                 | Worlds: built exactly like `isles()` (ring, shown as arc; each world with its places: Wolfhaven > Mana Golem, Great Wolf; Tangleroot > Outside, Volcano Golem; Sandara > Sandara Pond; Icehaven; Morend > Cursed Witch; Burninglands), last entry Worlds menu `/worlds`. Singular `/warp tangleroot`. Shared via `isles(label, menuLabel, menuCommand)` |
| 9 | Party (Party quests, Prestige, Challenges) | Team `/is team` (icon player_head); arc: Island quests `/jobs` (`/is quests` is unverified; Island Team Quests open from the /jobs hub), Prestige `/prestige`, Prestige shop `/prestigeshop` (amethyst_shard), Challenges `/challenges`, Challenge shop `/challengeshop` |
| 10| Daily reward `/cow` (Crates)          | Daily reward `/cow`; arc: Crates `/crates`                                          |
| 11| Boss event                            | Boss event                                                                          |
| 12| TPA (friends in arc)                  | TPA                                                                                 |
| 13| More                                  | More (as today, except: Worlds lists the same warps as slot 8, flat, singular tangleroot, plus Burninglands; Progress gains Tasks `/tasks` first and Prestige shop after Prestige. More > Island > Quests and `skyblockRefreshCommands` unchanged) |

## 2. TPA works on Skyblock

`LiveWatcher` only feeds chat to `TpaSlice` on Survival (`if (mode != Gamemode.SURVIVAL) return true;` precedes
`tpa.onChat`). Feed TPA chat on Skyblock too. One TpaSlice shared across gamemodes is fine (a request belongs to
the server connection; switching gamemode is a server switch, and the timeout clears stale ones).

Daily reward on Skyblock: the /cow live view (CowStore, "Daily reward: ready" etc.) is Survival's state. On
Skyblock the slice must NOT show Survival's cow state -- show the plain label and just send /cow. Do not start
reading /cow on Skyblock (unknown menu; out of scope).

## 3. Commands bar (both wheels)

Replace the Heal slice (Heal on click; Fly, Feed, Craft in arc) with a Commands bar:
- Label "Commands" plus a second line `▸ /heal` naming what a click sends. The slice's icon is that command's
  icon.
- Its arc always lists all four: Heal, Fly, Feed, Craft (Fly keeps its live "Fly: on/off" view). The pinned one
  is marked in the arc (e.g. a `▸` prefix or the lit/white colour).
- Click on the slice sends the last-run of its arc entries. Taking any arc entry sends it and pins it.
  Default before anything is run: the first arc entry (Heal).
- The pin persists across restarts and is per bar (Survival and Skyblock each remember their own).
- Model: a new WheelNode flag (e.g. `"bar": true`) on a node whose `arc` holds the commands; no `command` of
  its own (or ignore it). Pin storage: prefer a small state file (like other `cubewheel-*.json` stores) keyed by
  wheel + bar label, rather than rewriting cubewheel.json on every click. Keep pure logic (which command a bar
  sends, pinning) in a Minecraft-free class with unit tests.
- Must work through the existing paths: RadialScreen hover/click/hold-release, SliceViews label/command, the
  wheel editor (a bar node must survive load/normalize/save and not crash the editor; editing its arc as today),
  ListScreen if a bar ever lands there.
- The /heal cooldown in the Cooldowns panel keys off the sent command, so it keeps working.

## 4. Migration (config version 19)

- Survival wheel: a top-level leaf sending `/heal` whose arc is a subset of {Fly, Feed, Craft} becomes the
  Commands bar with arc [Heal, Fly, Feed, Craft] (keep any extra arc entries the user added, after those).
- Skyblock wheel: rebuild into the slot order above. Use the existing `WheelUpgrade` approach: anything the user
  added that is not in the new default (by command key) is kept under More > Custom and reported in notes.
  Copy the Survival TPA slice's arc (friends, e.g. VetaPhoenix79) onto the Skyblock TPA slice if it has none.
- Notes for each change, as earlier versions do. Update the ConfigStore.migrate javadoc.
- Michael's live config (v18) is exactly the v18 default plus a TPA friend; after migration both wheels must
  equal the new defaults (plus the friend on both TPA slices). Add a test with that fixture.

## 5. Docs, version

- README: update the Skyblock and wheel sections (Commands bar, Sell all, TPA on Skyblock, v19).
- `gradle.properties` mod_version -> 0.1.0-beta.107.
- Tests: `./gradlew test` green.

## 6. Progress popup out of the aim line

`hud/ProgressToastHud.java` draws the post-kill/mine progress lines at guiHeight/2 + BELOW_CROSSHAIR (12), stacked
downward; it blocks the view when chaining kills (Mana Slimes with the Cursed Witch staff). Move it well below the
crosshair: the stack's top at centre + max(12, guiHeight/5), clamped so the stack's bottom stays above the Charms
panel's default zone (bottom_center, 76 from the bottom) and the action bar: never lower than
guiHeight - 76 - 4 - stack height; if the screen is too short for both, the clamp wins. A small static placement
function with a unit test for a few guiHeights. Update the class javadoc and the README's popup description.

## 7. Tracker panel clears the scoreboard sidebar

Michael's Tracker panel sits custom at top right (x 665, y 32, hudMaxLines 10, quests with progress bars) and grows
down into the vanilla scoreboard sidebar (drawn vertically centred on the right edge). When the panel horizontally
overlaps the sidebar's column, it shows only the rows that fit above the sidebar's top edge (small gap), plus a
"+N more" line when rows are cut. The sidebar's top and width are computed from the live scoreboard exactly as
vanilla's Gui does (lines incl. title, line height 9, centred at guiHeight/2 with vanilla's offset; width from the
widest line). No sidebar: unchanged. Pure math in a testable class. Other panels in that column only if trivial.

## 8. Island quests: /jobs, then click "Island Team Quests"

The Skyblock "Island quests" entry (Team arc, and More > Island > Quests) sends `/jobs` and then clicks the hub's
"Island Team Quests" button once. `WheelNode.thenClick`: a list of up to 3 item names (a single string is also read),
one click per menu that opens next, a fresh 3 s deadline per step. Matched on the plain item name (formatting and
trailing whitespace stripped, any case); one normal left click via `handleContainerInput(..., PICKUP)`. Any miss,
timeout, menu close, other wheel activation or server/gamemode change drops the chain; never retried, never twice.
Pure logic (`PendingClick`) tested; the glue (`ThenClick`, ContainerHook) thin. Hub items (capture 2026-11-06):
Island Team Quests, Task Board, Prestige, Boss Challenges, Season Challenges, Go Back. Future use: Survival
resource-world RTP via /teleporter > "WORLDS" > <resource world> once that sub-menu is captured (not added now).
Tracker refresh (`skyblockRefreshCommands` "/is quests"): reuse only if trivial.

## 9. Capture command completions (harvest the /warp lists)

With capture on: (a) every ClientboundCommandSuggestionsPacket is logged as `{kind: "suggestions", input, start,
length, items: [{text, tooltip}]}`, the input correlated through the request id of the client's
ServerboundCommandSuggestionPacket, full list; (b) every ClientboundCommandsPacket as one `{kind: "commands_tree",
gamemode, literals: {"warp": [child literals], ...}}` with whether arguments use ask_server suggestions. Mixins on
ClientPacketListener / ClientSuggestionProvider, pure formatting tested. Nothing when capture is off. README capture
section. Note: More is to be removed from both wheels in a later release once the /warp lists are in; keep it in v19.

## 10. One-key TPA accept for friends

Friends = the names the current wheel's TPA slice arc sends /tpa to, any case. New keybind "Accept teleport
request" (`key.cubewheel.tpa_accept`, unbound): sends /tpaccept only when `TpaSlice.pending(now)` is a friend;
otherwise a grey "No teleport request from a friend". A friend's new request shows a green popup notice
"VetaPhoenix79 wants to teleport · press [key]" ("· bind Accept teleport request" when unbound); non-friends get
none. Survival and Skyblock. Pure logic (`TpaFriends`) tested; README TPA section and keybinds.


## 11. beta.109 / config v20: selector steps, nested arcs, new layouts, no More

Michael approved this layout (2026-12-12). Separate commits.

- **Selector steps.** A thenClick step `ITEM=Option` (e.g. `WORLDS=Resource World Nether`) reads that item's
  `◎` lore lines (selected = not `§7`-greyed), left-clicks it when the option is already selected, otherwise
  right-clicks (button 1, PICKUP) and waits up to 3 s for the change (in place or a reopened menu), re-reading.
  At most (options) right clicks plus one left click; aborts on an unknown target, an unreadable selector, a
  timeout, a menu change, a close or another activation. Pure `Selector` + `PendingClick`, tested against the
  captured WORLDS and BOSS WARPS lore. Follow-ups are driven every tick from ContainerHook, not only at its scans.
- **Nested arcs.** An arc entry may have an arc of its own (one more level, plain commands only); normaliser and
  editor check agree. Used by Skyblock's Templates.
- **Settings.** The top ring's centre dot opens the settings; the Settings leaf goes.
- **Layouts.** Both wheels: 14 slices, same kinds in the same slots, no More. Survival: Sushi, Homes, Teleporter
  (Back, Spawn, worlds via WORLDS=, Mana Pond, PvP, Tutorial), Jobs, Shop, Sell, Vaults, Commands, Isles,
  Party, Daily reward, Boss event, TPA, Bosses. Skyblock: Hell (island warps), Island, Spawn, Tasks, Shop, Sell
  all, Vaults, Commands, Worlds (Skyblock's own places), Team (with Templates), Daily reward, Boss event, TPA,
  Bosses. Every /warp is spelt as the captured /warp tab list (2026-12-12; Survival 57, Skyblock 55), tested
  (`WarpNamesTest`). Survival has no Lava Beast warp: /teleporter + `BOSS WARPS=Lava Beast Lair`.
  `events.bossWarps` unchanged.
- **Migration v20.** Both wheels are rebuilt from the new defaults (`WheelUpgrade.rebuild`): TPA friends, the
  Commands bar's arc and pinned homes carried over; leaves known to neither the new nor the frozen v19 defaults
  (`V19Defaults`, by entryKey) go to a top-level Custom ring, only when non-empty. Michael's live file (v19
  defaults + VetaPhoenix79) ends exactly at the new defaults + friend, no Custom (tested, and written back once).
  Older steps target `V19Defaults`, so their tests run through a version-19 store.
- **Not verifiable from the captures:** `/is` subcommands (`/is warps`, `/is upgrades`, `/is warp <x>`): the
  command trees carry no sub-literals. Sushi's `/warp crops`/`spawners` are player warps (not in the list).

## 12. beta.110 / config v21

- Labels keep off an open depth-3 fan (pure `LabelPlacer`): parent label inward or sideways, dimmed siblings'
  labels left out where they cross the fan, fan labels nudged outward.
- Quests panel: timed entries (live deadline) lead each unpinned group, soonest first.
- Focus: a title with no " · " is the objective (heading "Task" for task-board tasks); dim lines wrap (pure
  `TextWrap`, up to 3 rows) instead of being cut.
- The Bosses slice merges into the Boss event slice (13 slices on both wheels): its arc holds the boss warps,
  "No boss" sends /warp Boss, a live boss its own warp. v21 migration only when both slices exist.
