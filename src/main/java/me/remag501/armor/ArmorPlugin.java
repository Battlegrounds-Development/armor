package me.remag501.armor;

import me.remag501.core.api.BGSApi;
import me.remag501.core.api.ability.AbilityService;
import me.remag501.core.api.combat.AttributeService;
import me.remag501.core.api.combat.CombatStatsService;
import me.remag501.core.api.command.CommandService;
import me.remag501.core.api.event.EventService;
import me.remag501.core.api.namespace.NamespaceService;
import me.remag501.core.api.task.TaskService;
import me.remag501.armor.armor.ArmorRegistry;
import me.remag501.armor.command.CustomArmorSetCommand;
import me.remag501.armor.manager.*;
import me.remag501.armor.listener.*;
import me.remag501.armor.lib.armorequipevent.ArmorListener;
import me.remag501.armor.lib.armorequipevent.DispenserArmorListener;
import me.remag501.armor.service.*;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;

public class ArmorPlugin extends JavaPlugin {

    private ArmorManager armorManager;

    @Override
    public void onEnable() {
        // Plugin startup logic
        getLogger().info("Custom Armor Sets have started up!");

        // 1. Get the API sevices from core
        TaskService taskService = BGSApi.tasks();
        EventService eventService = BGSApi.events();
        CommandService commandService = BGSApi.commands();
        NamespaceService namespaceService = BGSApi.namespaces();
        AttributeService attributeService = BGSApi.attribute();
        CombatStatsService combatStatsService = BGSApi.combat();
        AbilityService abilityService = BGSApi.ability();

        // 2. Initialize services and managers

        // Setup services
        CosmeticService cosmeticService = new CosmeticService();
        ArmorService armorService = new ArmorService(namespaceService);
        RepairKitService repairKitService = new RepairKitService(namespaceService, armorService);
        ArmorStateService armorStateService = new ArmorStateService();

        // Setup managers
        PlayerSyncManager playerSyncManager = new PlayerSyncManager(attributeService);
        ArmorRegistry armorRegistry = new ArmorRegistry(taskService, eventService, attributeService, abilityService,
                combatStatsService, playerSyncManager, namespaceService, armorStateService);
        armorManager = new ArmorManager(taskService, armorRegistry, armorStateService, cosmeticService,
                new AbilityCooldownKeeper(abilityService));

        // 3. Register command to plugin
        CustomArmorSetCommand armorSetCommand = new CustomArmorSetCommand(repairKitService, namespaceService);
        getCommand("customarmorsets").setExecutor(armorSetCommand);
        commandService.registerSubcommand("armor", armorSetCommand);

        // 4. Register all listeners to plugin

        // Listeners fo equipping and using armor set
        getServer().getPluginManager().registerEvents(new ArmorEquipListener(armorManager, armorService, repairKitService), this);
        new ArmorInteractListener(armorService, eventService);
        new OffHandAbilityListener(armorStateService, eventService);
        new DurabilityListener(armorService, cosmeticService, namespaceService, eventService);

        // Listeners for world change and connection
        new DisconnectReconnectListener(armorManager, armorService, eventService);
        new WorldChangeListener(armorManager, armorService, eventService);

        // Listener for broken items
        new BrokenItemListener(repairKitService, eventService);
        new RepairListener(armorService, cosmeticService, repairKitService, namespaceService, eventService);

        // Mythic mobs
        getServer().getPluginManager().registerEvents(new MythicMobsListener(this), this);

        // Libraries
        getServer().getPluginManager().registerEvents(new ArmorListener(getConfig().getStringList("blocked")), this);
        getServer().getPluginManager().registerEvents(new DispenserArmorListener(), this);

    }

    @Override
    public void onDisable() {
        // Remove passives and restore leather helmets (and Necromancer inventories) before player data
        // is saved: quit events aren't delivered to this plugin once it is disabled.
        if (armorManager != null) {
            for (Player player : Bukkit.getOnlinePlayers()) {
                if (armorManager.isTracked(player)) {
                    armorManager.unequipArmor(player);
                }
            }
        }
        getLogger().info("Custom Armor Sets have shut down!");
    }

}
