package me.remag501.armor.manager;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class ArmorManagerWorldTest {

    @Test
    void passivesDisabledInHubAndBunkerWorlds() {
        assertTrue(ArmorManager.arePassivesDisabledIn("spawn"));
        assertTrue(ArmorManager.arePassivesDisabledIn("Spawn"));
        assertTrue(ArmorManager.arePassivesDisabledIn("dungeonhub"));
        assertTrue(ArmorManager.arePassivesDisabledIn("honeyclicker"));
        assertTrue(ArmorManager.arePassivesDisabledIn("bunker_42"));
    }

    @Test
    void passivesEnabledElsewhere() {
        assertFalse(ArmorManager.arePassivesDisabledIn("world"));
        assertFalse(ArmorManager.arePassivesDisabledIn("pvp_arena"));
    }
}
