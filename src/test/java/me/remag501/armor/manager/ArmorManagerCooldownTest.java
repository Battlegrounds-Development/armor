package me.remag501.armor.manager;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Duration;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicLong;
import me.remag501.armor.armor.ArmorRegistry;
import me.remag501.armor.armor.ArmorSet;
import me.remag501.armor.armor.ArmorSetType;
import me.remag501.armor.service.AbilityCooldownKeeper;
import me.remag501.armor.service.ArmorStateService;
import me.remag501.armor.service.CosmeticService;
import me.remag501.armor.testutil.FakeAbilityService;
import me.remag501.armor.testutil.FakeTaskService;
import me.remag501.core.api.ability.AbilityDisplay;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.ServerMock;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

/**
 * Taking armor off (or relogging, or passing through a world where passives are disabled) must not reset
 * ability cooldowns. The stub sets below reset their ability in removePassive / applyPassive exactly like
 * the real sets do (e.g. ArcherArmorSet, LastSpartanArmorSet, BanditArmorSet).
 */
class ArmorManagerCooldownTest {

    private static final String ARCHER = ArmorSetType.ARCHER.getId();
    private static final String BANDIT = ArmorSetType.BANDIT.getId();

    private final AtomicLong now = new AtomicLong(1_000_000);
    private ServerMock server;
    private FakeAbilityService abilities;
    private AbilityCooldownKeeper keeper;
    private ArmorManager manager;
    private PlayerMock player;

    /** Cooldown ability: 10 s, reset on both apply (like Last Spartan) and remove (like Archer). */
    private final class CooldownSet extends ArmorSet {
        CooldownSet() {
            super(ArmorSetType.ARCHER);
        }

        @Override
        public void applyPassive(Player p) {
            abilities.reset(p.getUniqueId(), ARCHER);
        }

        @Override
        public void removePassive(Player p) {
            abilities.reset(p.getUniqueId(), ARCHER);
        }

        @Override
        public void triggerAbility(Player p) {
            abilities.startCooldown(p.getUniqueId(), ARCHER, Duration.ofSeconds(10), AbilityDisplay.XP_BAR);
        }
    }

    /** Stack ability like Bandit dodges: 3 stacks, one refills every 5 s. */
    private final class StackSet extends ArmorSet {
        StackSet() {
            super(ArmorSetType.BANDIT);
        }

        @Override
        public void applyPassive(Player p) {
            abilities.setupStocks(p.getUniqueId(), BANDIT, 3, Duration.ofSeconds(5), AbilityDisplay.XP_BAR);
        }

        @Override
        public void removePassive(Player p) {
            abilities.reset(p.getUniqueId(), BANDIT);
        }

        @Override
        public void triggerAbility(Player p) {
            abilities.consumeStack(p.getUniqueId(), BANDIT);
        }

        @Override
        public Duration stackRefillTime() {
            return Duration.ofSeconds(5);
        }
    }

    private CooldownSet cooldownSet;
    private StackSet stackSet;

    @BeforeEach
    void setUp() {
        server = MockBukkit.mock();
        abilities = new FakeAbilityService(now::get);
        keeper = new AbilityCooldownKeeper(abilities, now::get);
        cooldownSet = new CooldownSet();
        stackSet = new StackSet();
        ArmorRegistry registry = new ArmorRegistry(Map.of(
                ArmorSetType.ARCHER, cooldownSet,
                ArmorSetType.BANDIT, stackSet));
        manager = new ArmorManager(new FakeTaskService(), registry, new ArmorStateService(), new CosmeticService(), keeper);
        player = server.addPlayer();
    }

    @AfterEach
    void tearDown() {
        MockBukkit.unmock();
    }

    private void advanceSeconds(long seconds) {
        now.addAndGet(seconds * 1000);
    }

    @Test
    void cooldownSurvivesTakingArmorOffAndOn() {
        UUID id = player.getUniqueId();
        manager.equipArmor(player, ArmorSetType.ARCHER);
        cooldownSet.triggerAbility(player);

        manager.unequipArmor(player);
        advanceSeconds(3);
        manager.equipArmor(player, ArmorSetType.ARCHER);

        assertFalse(abilities.isReady(id, ARCHER), "re-equipping must not reset the cooldown");
        assertEquals(7_000, abilities.getRemainingMillis(id, ARCHER));
    }

    @Test
    void cooldownSurvivesRelog() {
        UUID id = player.getUniqueId();
        manager.equipArmor(player, ArmorSetType.ARCHER);
        cooldownSet.triggerAbility(player);

        // DisconnectReconnectListener: quit -> unequipArmor, join -> equipArmor
        manager.unequipArmor(player);
        advanceSeconds(4);
        manager.equipArmor(player, ArmorSetType.ARCHER);

        assertEquals(6_000, abilities.getRemainingMillis(id, ARCHER));
    }

    @Test
    void cooldownSurvivesPassingThroughDisabledWorld() {
        UUID id = player.getUniqueId();
        World spawn = server.addSimpleWorld("spawn");
        World arena = server.addSimpleWorld("arena");
        player.teleport(new Location(arena, 0, 64, 0));
        manager.equipArmor(player, ArmorSetType.ARCHER);
        cooldownSet.triggerAbility(player);

        player.teleport(new Location(spawn, 0, 64, 0));
        manager.refreshArmor(player, ArmorSetType.ARCHER);
        advanceSeconds(2);
        player.teleport(new Location(arena, 0, 64, 0));
        manager.refreshArmor(player, ArmorSetType.ARCHER);

        assertEquals(8_000, abilities.getRemainingMillis(id, ARCHER));
    }

    @Test
    void cooldownThatEndedWhileOffIsNotRestoredAndIsForgotten() {
        UUID id = player.getUniqueId();
        manager.equipArmor(player, ArmorSetType.ARCHER);
        cooldownSet.triggerAbility(player);

        manager.unequipArmor(player);
        advanceSeconds(11);
        manager.equipArmor(player, ArmorSetType.ARCHER);

        assertTrue(abilities.isReady(id, ARCHER));
        assertEquals(0, keeper.size());
    }

    @Test
    void usedStacksStayUsedButRefillWhileOff() {
        UUID id = player.getUniqueId();
        manager.equipArmor(player, ArmorSetType.BANDIT);
        stackSet.triggerAbility(player);
        stackSet.triggerAbility(player);
        stackSet.triggerAbility(player);
        assertEquals(0, abilities.getAvailableStacks(id, BANDIT));

        manager.unequipArmor(player);
        advanceSeconds(6); // one stack's worth of refill time
        manager.equipArmor(player, ArmorSetType.BANDIT);

        assertEquals(1, abilities.getAvailableStacks(id, BANDIT), "re-equipping must not refill every dodge");
    }

    @Test
    void cooldownsAreKeptPerSet() {
        UUID id = player.getUniqueId();
        manager.equipArmor(player, ArmorSetType.ARCHER);
        cooldownSet.triggerAbility(player);
        manager.unequipArmor(player);

        manager.equipArmor(player, ArmorSetType.BANDIT);
        assertEquals(3, abilities.getAvailableStacks(id, BANDIT));
        manager.unequipArmor(player);

        manager.equipArmor(player, ArmorSetType.ARCHER);
        assertFalse(abilities.isReady(id, ARCHER));
    }
}
