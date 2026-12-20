# Architecture

Package root: `src/main/java/me/remag501/armor/`. Line numbers are for `main` unless a PR is named.

## Wiring (`ArmorPlugin.onEnable`)
Core services come from `BGSApi`: `TaskService`, `EventService`, `CommandService`, `NamespaceService`,
`AttributeService`, `CombatStatsService`, `AbilityService`. Most listeners subscribe through core's
`EventService` (owner UUID + namespace, so a set can unregister its own handlers); `ArmorEquipListener`,
`MythicMobsListener`, `ArmorListener` and `DispenserArmorListener` are plain Bukkit listeners.

| Class | Role |
|---|---|
| `armor/ArmorSetType` | Enum of the 14 sets: id, display name, rarity, leather colour, custom model data, head texture, lore, armor points/durability/toughness per piece. `fromId` is case-insensitive. |
| `armor/ArmorSet` | Abstract set: `applyPassive`, `removePassive`, `triggerAbility`. One shared instance per set (`ArmorRegistry`), so per-player state lives in maps keyed by UUID. |
| `armor/ArmorRegistry` | Builds every set with the services it needs; `get(type)`. |
| `armor/impl/*ArmorSet` | The sets (table below). |
| `manager/ArmorManager` | `equipArmor` (cosmetic helmet on the next tick, world check, `applyPassive`), `unequipArmor` (`removePassive`, restore leather helmet, clear state). After #10 also `refreshArmor` (world change) and `isTracked`. |
| `service/ArmorStateService` | Per UUID: the active `ArmorSet` and the `ArmorSetType` whose cosmetic helmet is shown (after #10 these are independent). |
| `service/ArmorService` | Reads the set id from an item's PDC (`NamespaceService.getArmorSetKey()`); `hasFullArmorSet` (simulates the equip) and `isFullArmorSet`. |
| `service/CosmeticService` | Swaps the leather helmet for a textured player head and back. |
| `service/RepairKitService` | Repair kit items (PDC `repair_kit` + tier) and `isBroken`. |
| `manager/PlayerSyncManager` | Saves/restores a player's effects, inventory and health while a Necromancer controls a mob. |
| `lib/armorequipevent/*` | Vendored ArmorEquipEvent library (Arnah): fires `ArmorEquipEvent` for clicks, hotbar right-click, dispensers, breaks, death. |
| `listener/ArmorEquipListener` | On `ArmorEquipEvent`: blocks broken pieces, equips/unequips when a full set is completed/broken. |
| `listener/OffHandAbilityListener` | `PlayerSwapHandItemsEvent` with an active set → cancel the swap, `triggerAbility`. Sets read `isSneaking()`/`isSprinting()` for the Shift/Ctrl variants. |
| `listener/ArmorInteractListener` | Cancels right-click hot-swapping of armor while a full set is worn. |
| `listener/DurabilityListener` | Custom pieces: vanilla damage cancelled, durability kept in PDC (`durability`/`max_durability`, Unbreaking respected) and shown in lore; at 0 the piece breaks and is taken off. |
| `listener/RepairListener`, `BrokenItemListener` | Repair kit on cursor clicked onto a piece (tier 0/1/2 → +10/+25/+100); broken items can't be used. |
| `listener/DisconnectReconnectListener`, `WorldChangeListener` | Equip on join / unequip on quit; re-evaluate after a world change. |
| `listener/MythicMobsListener` | Friendly-mob YAML generator (below). |
| `command/CustomArmorSetCommand` | `give`, `givepiece`, `getrepairkit`, `-e <enchant> <level>` flag. Also `/bgs armor`. |

## Sets and abilities
"F" = swap-hand key. Model = how the ability is tracked in core's `AbilityService` (ability id = set id).

| Set (id) | Ability | Model |
|---|---|---|
| `snowman` | none (starter set) | — |
| `infernus` | F: flamethrower. Passive: fire resistance, fire trail | `start` (channel + 10 s) |
| `royal_knight` | F: regen. +health, −damage | `startCooldown` 7 s |
| `last_spartan` | F: leap + kick. +sword damage, −health | `startCooldown` 3 s |
| `viking_captain` | F: axe throw (axe returns) | `startCooldown` 7 s |
| `bandit` | F: dash (3 dodges). +speed | stacks: 3, one per 5 s |
| `devoid` | F: repulse, Shift F: tether | `start` (1 s + 10 s) |
| `world_guardian` | F: invulnerability. +health, −speed | `start` (3 s + 25 s) |
| `vampire` | F: blood drain, Shift F: bug swarm (disguise); lifesteal | `start` (active + 15 s) |
| `fister` | F: meditate; after-image NPCs to swap with; arrow break; right-click block | `start` (meditate + 15 s); dodge 2 s in its own map |
| `archer` | F: bowstep. +speed, −health, +bow damage | `startCooldown` 5 s |
| `necromancer` | F: reanimate killed mobs, Shift F: control one; self-resurrect | none: resurrection 120 s in its own static map |
| `iceman` | F: frostbite, Shift F: snow globe; ice bridge; freeze marks | ultimate (dome charge 0–100) + own maps |
| `golem_buster` | F: battery gun, Ctrl F: golem form (LibsDisguises). PvE damage mods | ultimate (battery 0–100, +1/s, −5/s as golem) |

## Cooldowns (after #10)
Every set's `removePassive` calls `AbilityService.reset` (clears the state and the XP bar) and `applyPassive`
sets the ability up fresh. To keep cooldowns, `ArmorManager.unequipArmor` calls
`AbilityCooldownKeeper.save(uuid, setId, set.stackRefillTime())` **before** `removePassive`, and
`equipArmor` calls `restore(uuid, setId)` **after** `applyPassive`:
- cooldown model: saves the expiry time; restore starts a plain `startCooldown` for what is left (XP bar shows it again);
- stacks (Bandit): saves the missing stacks; restore gives back the ones that would have refilled, consumes the rest;
- ultimates are not kept (charge restarts at 0, as before).
Entries are keyed by UUID + set id and expired ones are pruned on every save/restore. In memory only.
Sets' own cooldown maps (Fister dodge, Golem stun, Necromancer resurrection) were never cleared on unequip.

## MythicMobs generator (`listener/MythicMobsListener`)
On every `MythicReloadedEvent` it reads `plugins/MythicMobs/Mobs/**.yml` and writes a friendly copy of each mob to
`plugins/BGSArmor/generated_mobs/` (and referenced skills to `generated_skills/`): key `Resurrected_<Mob>`,
`Faction: PLAYER_ALLIES`, AI target selectors replaced (owner's target, attackers, other mobs, monsters), player targeters rewritten to ignore players,
no drops/despawn/block breaking. Mobs already prefixed `Resurrected_` or `MMOCore_` are skipped. An admin must
copy the files into MythicMobs and `/mm reload`; `NecromancerArmorSet.reviveMob` spawns `Resurrected_<type>` and
does nothing if it doesn't exist. After #12 the generation runs off the main thread.

## Data files
No `config.yml` (the only read is `getConfig().getStringList("blocked")`, `ArmorPlugin.java:88`, always empty).
Item state lives in item PDCs. `generated_mobs/` and `generated_skills/` are output only.

## Threading
Main thread, except MythicMobs generation after #12 (file I/O only, no Bukkit world access).

## Lifecycle
- Join: `isFullArmorSet` → `equipArmor`. Quit: `unequipArmor` (after #10 whenever the player is tracked).
- World change: re-evaluate; passives are off in `spawn`, `dungeonhub`, `honeyclicker` and any world starting with
  `bunker` (hard-coded, `manager/ArmorManager.java:22-23`); the cosmetic helmet still shows there.
- Disable: after #10 `unequipArmor` for every tracked online player (restores helmets and Necromancer inventories
  before player data is saved). No reload command.
