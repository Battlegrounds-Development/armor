package me.remag501.armor.util;

import java.util.Map;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

public final class InventoryUtil {

    private InventoryUtil() {
    }

    /**
     * Adds the items to the player's inventory and drops whatever doesn't fit at their feet,
     * instead of silently deleting it like {@code Inventory#addItem} does.
     *
     * @return true if everything fit in the inventory
     */
    public static boolean giveOrDrop(Player player, ItemStack... items) {
        Map<Integer, ItemStack> leftover = player.getInventory().addItem(items);
        for (ItemStack item : leftover.values()) {
            player.getWorld().dropItemNaturally(player.getLocation(), item);
        }
        return leftover.isEmpty();
    }
}
