package me.remag501.armor.service;

import me.remag501.armor.armor.ArmorSet;
import me.remag501.armor.armor.ArmorSetType;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Tracks, per player, the armor set whose passive is active and the set type whose cosmetic helmet is shown.
 *
 * <p>The two can differ: in worlds where armor passives are disabled the player still wears the
 * cosmetic helmet (type is set) but no passive is active (set is {@code null}).
 */
public class ArmorStateService {
    private final Map<UUID, ArmorSet> equippedArmor = new HashMap<>();
    private final Map<UUID, ArmorSetType> equippedHelmetTypes = new HashMap<>();

    /**
     * Records the player's state.
     *
     * @param set  the set whose passive is active, or {@code null} if none
     * @param type the set type whose cosmetic helmet is shown, or {@code null} if none
     */
    public void setState(UUID uuid, ArmorSet set, ArmorSetType type) {
        if (set == null) {
            equippedArmor.remove(uuid);
        } else {
            equippedArmor.put(uuid, set);
        }
        if (type == null) {
            equippedHelmetTypes.remove(uuid);
        } else {
            equippedHelmetTypes.put(uuid, type);
        }
    }

    public ArmorSet getActiveSet(UUID uuid) {
        return equippedArmor.get(uuid);
    }

    public ArmorSetType getActiveType(UUID uuid) {
        return equippedHelmetTypes.get(uuid);
    }

    /**
     * True if the player's passive for {@code type} is active (not just its cosmetic helmet).
     */
    public boolean isWearing(UUID uuid, ArmorSetType type) {
        ArmorSet set = equippedArmor.get(uuid);
        return set != null && set.getType() == type;
    }

    public Map<UUID, ArmorSet> getEquippedArmorMap() {
        return equippedArmor;
    }
}
