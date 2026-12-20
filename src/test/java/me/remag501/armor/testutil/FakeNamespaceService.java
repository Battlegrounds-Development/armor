package me.remag501.armor.testutil;

import java.util.Locale;
import me.remag501.core.api.namespace.NamespaceService;
import org.bukkit.NamespacedKey;

/** {@link NamespaceService} that returns fixed {@code bgs:<name>} keys. */
public final class FakeNamespaceService implements NamespaceService {

    @Override
    public NamespacedKey key(String key) {
        return new NamespacedKey("bgs", key.toLowerCase(Locale.ROOT));
    }

    @Override public NamespacedKey getPerkIdKey() { return key("perk_id"); }
    @Override public NamespacedKey getRarityKey() { return key("rarity"); }
    @Override public NamespacedKey getItemIdKey() { return key("item_id"); }
    @Override public NamespacedKey getArmorSetKey() { return key("armor_set"); }
    @Override public NamespacedKey getRepairKitKey() { return key("repair_kit"); }
    @Override public NamespacedKey getRepairKitTierKey() { return key("repair_kit_tier"); }
    @Override public NamespacedKey getDurabilityKey() { return key("durability"); }
    @Override public NamespacedKey getMaxDurabilityKey() { return key("max_durability"); }
    @Override public NamespacedKey getVampireKillMarkKey() { return key("vampire_kill_mark"); }
    @Override public NamespacedKey getBatFormOwnerKey() { return key("bat_form_owner"); }
    @Override public NamespacedKey getNecromancerNamespace(String uuid) { return key("necromancer_" + uuid); }
    @Override public NamespacedKey getMapVersionKey() { return key("map_version"); }
    @Override public NamespacedKey getWorldIdKey() { return key("world_id"); }
    @Override public NamespacedKey getCustomItemKey() { return key("custom_item"); }
    @Override public NamespacedKey getMapVersionNamespace(String worldName) { return key("map_version_" + worldName); }
}
