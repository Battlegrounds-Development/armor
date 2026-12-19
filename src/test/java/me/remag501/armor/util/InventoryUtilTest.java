package me.remag501.armor.util;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.bukkit.Material;
import org.bukkit.entity.Item;
import org.bukkit.inventory.ItemStack;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.ServerMock;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

class InventoryUtilTest {

    private ServerMock server;
    private PlayerMock player;

    @BeforeEach
    void setUp() {
        server = MockBukkit.mock();
        player = server.addPlayer();
    }

    @AfterEach
    void tearDown() {
        MockBukkit.unmock();
    }

    @Test
    void itemGoesIntoInventoryWhenThereIsRoom() {
        assertTrue(InventoryUtil.giveOrDrop(player, new ItemStack(Material.LEATHER_HELMET)));

        assertTrue(player.getInventory().contains(Material.LEATHER_HELMET));
        assertEquals(0, player.getWorld().getEntitiesByClass(Item.class).size());
    }

    @Test
    void itemIsDroppedWhenInventoryIsFull() {
        // Fill every slot (MockBukkit's addItem also considers armor and off-hand slots)
        for (int slot = 0; slot < player.getInventory().getSize(); slot++) {
            player.getInventory().setItem(slot, new ItemStack(Material.STONE, 64));
        }

        assertFalse(InventoryUtil.giveOrDrop(player, new ItemStack(Material.LEATHER_HELMET)));

        assertFalse(player.getInventory().contains(Material.LEATHER_HELMET));
        var dropped = player.getWorld().getEntitiesByClass(Item.class);
        assertEquals(1, dropped.size());
        assertEquals(Material.LEATHER_HELMET, dropped.iterator().next().getItemStack().getType());
    }
}
