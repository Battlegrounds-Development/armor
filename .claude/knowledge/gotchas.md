# Gotchas

Line numbers are for `main` unless a PR is named.

## Set instances and static state
- **One `ArmorSet` instance serves every player** (`armor/ArmorRegistry.java`), and most sets keep per-player state
  in `static` maps keyed by UUID. Static maps survive a plugin reload (`/plugman reload`) with stale entries.
- **Fister after-images are Citizens NPCs.** `applyPassive` creates two NPCs with
  `CitizensAPI.getNPCRegistry().createNPC` (`armor/impl/FisterArmorSet.java:69-73`). That is Citizens' default,
  **persistent** registry: if `removePassive` never runs (crash, missed quit), the NPCs are saved by Citizens and
  come back as orphans. Calling `applyPassive` twice replaces the map entries and leaks the first pair (the
  world-change path did this before #10).
- **Fister `removePassive` NPEs if `applyPassive` didn't run** for that player: `afterImagesOne.remove(uuid).destroy()`
  (`FisterArmorSet.java:119-120`). Same for Necromancer: `summonedMobs.get(uuid)` then `mobs.isEmpty()`
  (`NecromancerArmorSet.java:255-256`). Always pair apply/remove through `ArmorManager`, never call them directly.
- **Necromancer static maps are never fully cleaned**: `killedMobs` is keyed by `ArmorStand` entity objects
  (`NecromancerArmorSet.java:59`, put at `:899`, never removed), `summonTime` by `ActiveMob` (`:62`, put at `:339`),
  `resurrectionCooldowns` by UUID (`:58`, value `-1` means "dead, waiting to take over a summon"). They grow with
  play. `controlledMobs` must be emptied via `stopControlling` before the player is saved (done in #10).
- Other UUID maps that are never pruned on quit: Fister `dodgeCooldowns`/`dodging` (`FisterArmorSet.java:39-41`),
  Golem Buster `playerIsGolem`/`stunCooldown` (`GolemBusterArmorSet.java:33-35`), several Iceman maps
  (`IcemanArmorSet.java:46-60`). Small, but they leak per player.

## Cooldowns
- `removePassive` of almost every set calls `abilityService.reset(uuid, setId)` (e.g. `ArcherArmorSet.java:63`),
  and Last Spartan resets in `applyPassive` (`LastSpartanArmorSet.java:49`); Bandit's `setupStocks` refills all
  dodges (`BanditArmorSet.java:69`). Any new unequip/equip path must go through `ArmorManager`, which saves and
  restores cooldowns around these calls (after #10). A set with stacks must override `ArmorSet.stackRefillTime()`.
- `AbilityService.getRemainingMillis` returns 0 for ultimates and stacks; `getMaxStacks` returns 0 unless the
  ability uses stacks. Core keeps one XP-bar owner per player: registering a cooldown takes the bar over.
- Core's `AbilityManager` only ticks and expires entries for online players, and never drops a player's map on quit.

## Equip detection
- Equipping is detected by the vendored `ArmorEquipEvent` library, not vanilla events. `ArmorEquipListener` notes it
  does not detect hot-swapping, which is why `ArmorInteractListener` cancels right-click armor swaps while a set is worn.
- `ArmorListener` takes a list of block materials that should *not* fire an equip event on right-click (chests,
  doors...). It comes from `getConfig().getStringList("blocked")` (`ArmorPlugin.java:88`), but there is no
  `config.yml`, so the list is empty: right-clicking a container with a set piece in hand fires an equip event
  even though the client opens the container (`lib/armorequipevent/ArmorListener.java:116-121`). Open owner question.
- `ArmorService.hasFullArmorSet` simulates the change on a copy of the armor array (0 boots … 3 helmet), so it
  works before the inventory actually changes.

## Worlds, cosmetics, durability
- Passive-disabled worlds are hard-coded: `BANNED_WORLDS` and the `bunker` prefix (`manager/ArmorManager.java:22-23`).
- Sets whose `headUrl` is `null` (most of them, `armor/ArmorSetType.java`) keep the leather helmet:
  `CosmeticService.makeCosmeticHelmet` returns the original when the texture is null (`service/CosmeticService.java:20`).
- Custom durability lives in the item PDC and the vanilla damage event is cancelled
  (`listener/DurabilityListener.java:37-90`); the lore line containing "Durability" is rewritten each hit.
- `ArmorUtil.createLeatherArmorSet` returns pieces in the order helmet, chest, legs, boots; `getArmorContents()` is
  boots → helmet. Don't mix the two indexings.

## Commands and tests
- `/bgs armor` bypasses plugin.yml's `permission:`; the executor check at `CustomArmorSetCommand.java:36` is what
  protects it. `PluginYmlPermissionsTest` needs `hasPermission("literal")` strings, not constants.
- `core-api` is `compileOnly`; tests that touch core types need `testImplementation "me.remag501:core-api:1.0.0"`
  (after #10/#14). The real sets need Citizens/MythicMobs/LibsDisguises classes, which aren't on the test
  classpath: test `ArmorManager` with stub sets via `new ArmorRegistry(Map)` (after #10).
- MythicMobs, LibsDisguises, Citizens and packetevents are `compileOnly` and plugin.yml `depend`s; the plugin
  won't enable without them.
