package me.remag501.armor.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Duration;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicLong;
import me.remag501.armor.testutil.FakeAbilityService;
import me.remag501.core.api.ability.AbilityDisplay;
import org.junit.jupiter.api.Test;

class AbilityCooldownKeeperTest {

    private static final String SET = "archer";
    private static final UUID ALICE = UUID.randomUUID();
    private static final UUID BOB = UUID.randomUUID();

    private final AtomicLong now = new AtomicLong(5_000);
    private final FakeAbilityService abilities = new FakeAbilityService(now::get);
    private final AbilityCooldownKeeper keeper = new AbilityCooldownKeeper(abilities, now::get);

    @Test
    void nothingIsSavedWhenNoCooldownIsRunning() {
        keeper.save(ALICE, SET, Duration.ZERO);
        assertEquals(0, keeper.size());
    }

    @Test
    void ultimateChargeIsNotSaved() {
        abilities.setupUltimate(ALICE, SET, 100, AbilityDisplay.XP_BAR);
        abilities.setCharge(ALICE, SET, 40);
        keeper.save(ALICE, SET, Duration.ZERO);
        assertEquals(0, keeper.size());
    }

    @Test
    void activePhaseCountsTowardsTheSavedCooldown() {
        // e.g. Infernus: 3 s channel then 10 s cooldown, taken off 1 s in
        abilities.start(ALICE, SET, Duration.ofSeconds(3), Duration.ofSeconds(10), AbilityDisplay.XP_BAR);
        now.addAndGet(1_000);
        keeper.save(ALICE, SET, Duration.ZERO);
        abilities.reset(ALICE, SET);

        keeper.restore(ALICE, SET);

        assertEquals(12_000, abilities.getRemainingMillis(ALICE, SET));
        assertTrue(!abilities.isActive(ALICE, SET), "the restored ability is on cooldown, not channelling");
    }

    @Test
    void restoreIsKeyedByPlayer() {
        abilities.startCooldown(ALICE, SET, Duration.ofSeconds(10), AbilityDisplay.XP_BAR);
        keeper.save(ALICE, SET, Duration.ZERO);
        abilities.reset(ALICE, SET);

        keeper.restore(BOB, SET);

        assertTrue(abilities.isReady(BOB, SET));
        assertEquals(10_000, keeper.savedRemainingMillis(ALICE, SET));
    }

    @Test
    void expiredEntriesOfPlayersWhoNeverReturnArePruned() {
        abilities.startCooldown(ALICE, SET, Duration.ofSeconds(10), AbilityDisplay.XP_BAR);
        keeper.save(ALICE, SET, Duration.ZERO); // Alice logs out and never comes back
        assertEquals(1, keeper.size());

        now.addAndGet(10_001);
        abilities.startCooldown(BOB, SET, Duration.ofSeconds(10), AbilityDisplay.XP_BAR);
        keeper.save(BOB, SET, Duration.ZERO);

        assertEquals(1, keeper.size(), "Alice's expired entry is dropped");
        assertEquals(0, keeper.savedRemainingMillis(ALICE, SET));
    }

    @Test
    void restoreRemovesTheEntry() {
        abilities.startCooldown(ALICE, SET, Duration.ofSeconds(10), AbilityDisplay.XP_BAR);
        keeper.save(ALICE, SET, Duration.ZERO);
        abilities.reset(ALICE, SET);

        keeper.restore(ALICE, SET);

        assertEquals(0, keeper.size());
    }

    @Test
    void fullStacksAreNotSaved() {
        abilities.setupStocks(ALICE, SET, 3, Duration.ofSeconds(5), AbilityDisplay.XP_BAR);
        keeper.save(ALICE, SET, Duration.ofSeconds(5));
        assertEquals(0, keeper.size());
    }
}
