package me.remag501.armor.listener;

import me.remag501.core.api.event.EventService;
import me.remag501.armor.manager.ArmorManager;
import me.remag501.armor.service.ArmorService;
import org.bukkit.event.player.PlayerChangedWorldEvent;

public class WorldChangeListener {

    public WorldChangeListener(ArmorManager armorManager, ArmorService armorService, EventService eventService) {

        // Passives are disabled in some worlds, so re-evaluate the set after every world change.
        eventService.subscribe(PlayerChangedWorldEvent.class)
                .handler(e -> armorManager.refreshArmor(e.getPlayer(), armorService.isFullArmorSet(e.getPlayer())));
    }
}
