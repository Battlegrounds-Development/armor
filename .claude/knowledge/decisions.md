# Decisions

Settled by the owner (2026-12-19, `docs/OWNER_DECISIONS.md` in the workspace) or confirmed by PRs. Don't re-ask.

## Owner decisions that apply here
- **Taking armor off must not reset ability cooldowns.** This covers unequip/re-equip, relog, and changing worlds
  (including passing through a world where passives are off). Implemented in #10 (`AbilityCooldownKeeper`).
  Per-player state must still be cleaned up so nothing leaks.
- **Remove config keys nothing reads.** armor has no `config.yml`. The one read, `blocked`
  (`ArmorPlugin.java:88`), controls real behaviour (see gotchas), so it stays until the owner decides.
- **`/bgs armor` enforces the same permission as `/customarmorsets`**: `customarmorsets.give` (default op).
  BGSCore routes `/bgs armor` straight to `CustomArmorSetCommand`, so the executor checks it itself
  (`command/CustomArmorSetCommand.java:36`). Only ops, the console and plugins run these commands.
- **Every `/bgs` permission fix has a test that fails before the fix** (#14: `CustomArmorSetCommandPermissionTest`).
- A reload must never halt gameplay (no reload command exists; a new one must leave running passives alone).
- Golem Buster: 0.75× damage normally, 0.25× in golem mode, against non-player mobs (the defence mod uses
  `TargetCategory.NON_PLAYER`, `GolemBusterArmorSet.java:60`). The ALL/NON_PLAYER fix lives in core (core#10).

## Confirmed behaviours (by PR)
- After #10: passives turn off in `spawn`, `dungeonhub`, `honeyclicker` and `bunker*` worlds (cosmetic helmet stays);
  moving between two normal worlds keeps the same passive running (no second `applyPassive`).
- After #10: quitting or shutting down while controlling a Necromancer mob gives the player their own inventory back.
- After #10: on disable every tracked player is unequipped, so helmets are saved as leather helmets.
- After #10: cooldowns and used Bandit dodges survive unequip, relog and world changes; ultimate charge
  (Golem Buster battery, Iceman dome) still restarts at 0 when the set comes off. Cooldowns are in memory only.
- After #11: items that don't fit a full inventory (broken pieces, returning Viking axe, admin gives) drop at the
  player's feet; unknown set ids are reported to the admin.
- After #12: the MythicMobs friendly-mob generator runs off the main thread.
- After #13: plugin.yml has `website:` (BGSCore's updater uses it).
- Using armor needs no permission.
