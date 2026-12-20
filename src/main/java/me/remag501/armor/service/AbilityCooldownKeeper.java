package me.remag501.armor.service;

import me.remag501.core.api.ability.AbilityDisplay;
import me.remag501.core.api.ability.AbilityService;

import java.time.Duration;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.function.LongSupplier;

/**
 * Keeps armor ability cooldowns while a set is not active, so taking armor off (or moving into a world
 * where passives are disabled, or logging out) doesn't reset them.
 *
 * <p>Every set's {@code removePassive} clears its state in core's {@link AbilityService} (which also clears
 * the XP bar). {@link #save} is called just before that and records when the cooldown ends, keyed by
 * player UUID and ability id (the set id). {@link #restore} is called just after {@code applyPassive} and
 * starts the remaining cooldown again. Expired entries are dropped on every call, so the map only holds
 * cooldowns that are still running. Kept in memory only: a server restart or plugin reload clears it.
 *
 * <p>Two ability models are kept:
 * <ul>
 *   <li>cooldowns ({@code startCooldown}/{@code start}): restored as a plain cooldown for the time left;</li>
 *   <li>stacks ({@code setupStocks}, e.g. Bandit dodges): the missing stacks are saved, stacks that would
 *       have refilled while the set was off are given back, and the rest are consumed again after
 *       {@code applyPassive} sets the stacks up full.</li>
 * </ul>
 * Ultimate charge (Golem Buster, Iceman) is not a cooldown and is not kept.
 */
public class AbilityCooldownKeeper {

    private record Key(UUID player, String abilityId) { }

    /**
     * A saved ability. {@code expiresAt} is when nothing is left to restore. For stacks,
     * {@code missingStacks > 0} and {@code refillMillis} is the time one stack takes to refill.
     */
    private record Saved(long savedAt, long expiresAt, int missingStacks, long refillMillis) { }

    private final AbilityService abilityService;
    private final LongSupplier clock;
    private final Map<Key, Saved> saved = new HashMap<>();

    public AbilityCooldownKeeper(AbilityService abilityService) {
        this(abilityService, System::currentTimeMillis);
    }

    /** For tests: {@code clock} returns the current time in milliseconds. */
    public AbilityCooldownKeeper(AbilityService abilityService, LongSupplier clock) {
        this.abilityService = abilityService;
        this.clock = clock;
    }

    /**
     * Records the player's running cooldown (or missing stacks) for {@code abilityId}. Call before the
     * set's {@code removePassive}, which resets the ability in core.
     *
     * @param stackRefill time one stack takes to refill, for stack abilities; ignored otherwise
     */
    public void save(UUID player, String abilityId, Duration stackRefill) {
        long now = clock.getAsLong();
        pruneExpired(now);
        Key key = new Key(player, abilityId);

        int maxStacks = abilityService.getMaxStacks(player, abilityId);
        if (maxStacks > 0) {
            int missing = maxStacks - abilityService.getAvailableStacks(player, abilityId);
            long refill = Math.max(0, stackRefill.toMillis());
            if (missing > 0 && refill > 0) {
                saved.put(key, new Saved(now, now + missing * refill, missing, refill));
            } else {
                saved.remove(key);
            }
            return;
        }

        long remaining = abilityService.getRemainingMillis(player, abilityId);
        if (remaining > 0) {
            saved.put(key, new Saved(now, now + remaining, 0, 0));
        } else {
            saved.remove(key);
        }
    }

    /**
     * Puts back what {@link #save} recorded, minus the time that has passed. Call after the set's
     * {@code applyPassive}, which sets the ability up fresh.
     */
    public void restore(UUID player, String abilityId) {
        long now = clock.getAsLong();
        Saved entry = saved.remove(new Key(player, abilityId));
        pruneExpired(now);
        if (entry == null || now >= entry.expiresAt()) {
            return;
        }

        if (entry.missingStacks() > 0) {
            long refilled = (now - entry.savedAt()) / entry.refillMillis();
            long stillMissing = entry.missingStacks() - refilled;
            for (long i = 0; i < stillMissing; i++) {
                abilityService.consumeStack(player, abilityId);
            }
        } else {
            abilityService.startCooldown(player, abilityId, Duration.ofMillis(entry.expiresAt() - now),
                    AbilityDisplay.XP_BAR);
        }
    }

    /** Milliseconds left on a saved (inactive) cooldown, or 0. For tests and diagnostics. */
    public long savedRemainingMillis(UUID player, String abilityId) {
        Saved entry = saved.get(new Key(player, abilityId));
        return entry == null ? 0 : Math.max(0, entry.expiresAt() - clock.getAsLong());
    }

    /** Number of saved entries, expired ones included until the next save/restore. */
    public int size() {
        return saved.size();
    }

    private void pruneExpired(long now) {
        saved.values().removeIf(entry -> now >= entry.expiresAt());
    }
}
