package me.remag501.armor.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.UUID;
import me.remag501.armor.armor.ArmorSet;
import me.remag501.armor.armor.ArmorSetType;
import org.bukkit.entity.Player;
import org.junit.jupiter.api.Test;

class ArmorStateServiceTest {

    private static final UUID PLAYER = UUID.randomUUID();

    private static ArmorSet stubSet(ArmorSetType type) {
        return new ArmorSet(type) {
            @Override
            public void applyPassive(Player player) { }

            @Override
            public void removePassive(Player player) { }

            @Override
            public void triggerAbility(Player player) { }
        };
    }

    @Test
    void activeSetAndTypeAreTracked() {
        ArmorStateService state = new ArmorStateService();
        ArmorSet set = stubSet(ArmorSetType.INFERNUS);

        state.setState(PLAYER, set, ArmorSetType.INFERNUS);

        assertSame(set, state.getActiveSet(PLAYER));
        assertEquals(ArmorSetType.INFERNUS, state.getActiveType(PLAYER));
        assertTrue(state.isWearing(PLAYER, ArmorSetType.INFERNUS));
    }

    @Test
    void cosmeticOnlyStateKeepsTypeWithoutActivePassive() {
        ArmorStateService state = new ArmorStateService();

        // Passives disabled in this world: helmet type is kept so it can be restored on unequip
        state.setState(PLAYER, null, ArmorSetType.INFERNUS);

        assertNull(state.getActiveSet(PLAYER));
        assertEquals(ArmorSetType.INFERNUS, state.getActiveType(PLAYER));
        assertFalse(state.isWearing(PLAYER, ArmorSetType.INFERNUS));
    }

    @Test
    void clearingStateRemovesBoth() {
        ArmorStateService state = new ArmorStateService();
        state.setState(PLAYER, stubSet(ArmorSetType.BANDIT), ArmorSetType.BANDIT);

        state.setState(PLAYER, null, null);

        assertNull(state.getActiveSet(PLAYER));
        assertNull(state.getActiveType(PLAYER));
        assertFalse(state.isWearing(PLAYER, ArmorSetType.BANDIT));
    }
}
