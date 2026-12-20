package me.remag501.armor.command;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Arrays;
import java.util.Objects;
import me.remag501.armor.service.ArmorService;
import me.remag501.armor.service.RepairKitService;
import me.remag501.armor.testutil.FakeNamespaceService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.ServerMock;
import org.mockbukkit.mockbukkit.command.ConsoleCommandSenderMock;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

/**
 * {@code /bgs armor ...} is routed by BGSCore straight to this executor, so plugin.yml's
 * {@code permission: customarmorsets.give} on {@code /customarmorsets} doesn't apply there.
 * The executor must check the permission itself.
 */
class CustomArmorSetCommandPermissionTest {

    private static final String[] GIVE_SELF_REPAIR_KIT = {"getrepairkit", "1", "0"};

    private ServerMock server;
    private CustomArmorSetCommand command;

    @BeforeEach
    void setUp() {
        server = MockBukkit.mock();
        FakeNamespaceService namespaces = new FakeNamespaceService();
        command = new CustomArmorSetCommand(new RepairKitService(namespaces, new ArmorService(namespaces)), namespaces);
    }

    @AfterEach
    void tearDown() {
        MockBukkit.unmock();
    }

    private static boolean inventoryEmpty(PlayerMock player) {
        return Arrays.stream(player.getInventory().getContents()).allMatch(Objects::isNull);
    }

    @Test
    void nonOpPlayerIsRefused() {
        PlayerMock player = server.addPlayer();
        player.setOp(false);

        command.onCommand(player, null, "bgs", GIVE_SELF_REPAIR_KIT);

        assertTrue(inventoryEmpty(player), "a non-op must not receive a repair kit");
        String message = player.nextMessage();
        assertNotNull(message);
        assertTrue(message.contains("do not have permission"), message);
    }

    @Test
    void playerWithPermissionGetsTheItem() {
        PlayerMock player = server.addPlayer();
        player.addAttachment(MockBukkit.createMockPlugin(), "customarmorsets.give", true);

        command.onCommand(player, null, "bgs", GIVE_SELF_REPAIR_KIT);

        assertFalse(inventoryEmpty(player));
    }

    @Test
    void consoleGetsPastTheCheck() {
        ConsoleCommandSenderMock console = server.getConsoleSender();

        command.onCommand(console, null, "bgs", new String[0]);

        String message = console.nextMessage();
        assertNotNull(message);
        assertTrue(message.contains("Usage"), message);
    }
}
