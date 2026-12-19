package me.remag501.armor.listener;

import me.remag501.core.api.event.EventService;
import me.remag501.armor.armor.ArmorSetType;
import me.remag501.armor.manager.ArmorManager;
import me.remag501.armor.service.ArmorService;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;

public class DisconnectReconnectListener {

    public DisconnectReconnectListener(ArmorManager armorManager, ArmorService armorService, EventService eventService) {

        // 1. Handle Join - Re-equip if wearing a set
        eventService.subscribe(PlayerJoinEvent.class)
                .handler(e -> {
                    ArmorSetType set = armorService.isFullArmorSet(e.getPlayer());
                    if (set != null) {
                        armorManager.equipArmor(e.getPlayer(), set);
                    }
                });

        // 2. Handle Quit - Unequip to clean up passives/attributes
        eventService.subscribe(PlayerQuitEvent.class)
                .handler(e -> {
                    // Check the tracked state, not the worn armor: while a Necromancer controls a mob
                    // their armor slots hold the mob's gear, and removePassive must still run to give
                    // their own inventory back before the player data is saved.
                    if (armorManager.isTracked(e.getPlayer())) {
                        armorManager.unequipArmor(e.getPlayer());
                    }
                });
    }
}