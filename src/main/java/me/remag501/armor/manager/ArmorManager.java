package me.remag501.armor.manager;

import me.remag501.core.api.task.TaskService;
import me.remag501.armor.armor.ArmorRegistry;
import me.remag501.armor.armor.ArmorSet;
import me.remag501.armor.armor.ArmorSetType;
import me.remag501.armor.service.AbilityCooldownKeeper;
import me.remag501.armor.service.ArmorStateService;
import me.remag501.armor.service.CosmeticService;
import org.bukkit.Color;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.util.List;
import java.util.Locale;
import java.util.UUID;

public class ArmorManager {

    private final TaskService taskService;
    private final ArmorRegistry registry;
    private final ArmorStateService stateService;
    private final CosmeticService cosmeticService;
    private final AbilityCooldownKeeper cooldownKeeper;

    private static final List<String> BANNED_WORLDS = List.of("spawn", "dungeonhub", "honeyclicker");
    private static final String BUNKER_PREFIX = "bunker";

    public ArmorManager(TaskService taskService,
                        ArmorRegistry registry,
                        ArmorStateService stateService,
                        CosmeticService cosmeticService,
                        AbilityCooldownKeeper cooldownKeeper) {
        this.taskService = taskService;
        this.registry = registry;
        this.stateService = stateService;
        this.cosmeticService = cosmeticService;
        this.cooldownKeeper = cooldownKeeper;
    }

    public boolean equipArmor(Player player, ArmorSetType type) {
        // 1. Cosmetic Update
        taskService.delay(1, () -> {
            ItemStack helmet = player.getInventory().getHelmet();
            if (helmet != null) {
                player.getInventory().setHelmet(cosmeticService.makeCosmeticHelmet(helmet, type.getHeadUrl()));
            }
        });

        // 2. World Check
        if (arePassivesDisabledIn(player.getWorld().getName())) {
            // Keep the helmet type so the cosmetic helmet is restored on unequip, but don't activate the passive
            stateService.setState(player.getUniqueId(), null, type);
            return false;
        }

        // 3. Activate Passive
        ArmorSet set = registry.get(type);
        if (set != null) {
            stateService.setState(player.getUniqueId(), set, type);
            set.applyPassive(player);
            // applyPassive sets the ability up fresh; put back a cooldown that was running when the set came off
            cooldownKeeper.restore(player.getUniqueId(), type.getId());
            return true;
        }
        return false;
    }

    /**
     * True if armor passives are disabled in the named world (the cosmetic helmet is still applied).
     */
    public static boolean arePassivesDisabledIn(String worldName) {
        String name = worldName.toLowerCase(Locale.ROOT);
        return BANNED_WORLDS.contains(name) || name.startsWith(BUNKER_PREFIX);
    }

    /**
     * True if the plugin is tracking any armor state (active passive or cosmetic helmet) for the player.
     */
    public boolean isTracked(Player player) {
        UUID uuid = player.getUniqueId();
        return stateService.getActiveSet(uuid) != null || stateService.getActiveType(uuid) != null;
    }

    /**
     * Re-evaluates the player's armor after a world change: removes the old world's passive and
     * applies the set again if they still wear one. Does nothing if the same passive stays active,
     * so ability cooldowns and per-player state (e.g. NPCs) aren't reset or duplicated.
     */
    public void refreshArmor(Player player, ArmorSetType wearing) {
        ArmorSet active = stateService.getActiveSet(player.getUniqueId());
        if (wearing != null && active != null && active.getType() == wearing
                && !arePassivesDisabledIn(player.getWorld().getName())) {
            return;
        }
        if (isTracked(player)) {
            unequipArmor(player);
        }
        if (wearing != null) {
            equipArmor(player, wearing);
        }
    }

    public void unequipArmor(Player player) {
        ArmorSet set = stateService.getActiveSet(player.getUniqueId());
        ArmorSetType type = stateService.getActiveType(player.getUniqueId());

        if (set != null) {
            // removePassive resets the ability in core; remember its cooldown so re-equipping doesn't skip it
            cooldownKeeper.save(player.getUniqueId(), set.getType().getId(), set.stackRefillTime());
            set.removePassive(player);
        }

        if (type != null) {
            ItemStack helmet = player.getInventory().getHelmet();
            if (helmet != null) {
                player.getInventory().setHelmet(cosmeticService.restoreOriginalHelmet(helmet, Color.fromRGB(type.getLeatherColor())));
            }
        }

        stateService.setState(player.getUniqueId(), null, null);
    }
}