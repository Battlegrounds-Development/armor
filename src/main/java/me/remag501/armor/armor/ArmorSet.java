package me.remag501.armor.armor;

import org.bukkit.entity.Player;

import java.time.Duration;

public abstract class ArmorSet {
    protected final ArmorSetType type;
    public ArmorSet(ArmorSetType type) {
        this.type = type;
    }
    public ArmorSetType getType() {
        return type;
    }
    public abstract void applyPassive(Player player);
    public abstract void removePassive(Player player);
    public abstract void triggerAbility(Player player);

    /**
     * For sets whose ability uses stacks ({@code AbilityService.setupStocks}): the time one stack takes
     * to refill. Used to keep missing stacks while the set is off. {@link Duration#ZERO} for other sets.
     */
    public Duration stackRefillTime() {
        return Duration.ZERO;
    }
}

