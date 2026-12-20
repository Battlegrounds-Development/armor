package me.remag501.armor.testutil;

import java.time.Duration;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.function.LongSupplier;
import me.remag501.core.api.ability.AbilityDisplay;
import me.remag501.core.api.ability.AbilityService;

/**
 * In-memory {@link AbilityService} on a manual clock, following core's {@code AbilityManager} semantics
 * for cooldowns, stacks and ultimates (no XP bar).
 */
public final class FakeAbilityService implements AbilityService {

    private enum Mode { COOLDOWN, STACKS, ULTIMATE }

    private static final class State {
        Mode mode;
        long activeEnd;
        long cooldownEnd;
        int stacks;
        int maxStacks;
        long refillMillis;
        long lastRefill;
        double charge;
        double maxCharge;
    }

    private final LongSupplier clock;
    private final Map<String, State> states = new HashMap<>();

    public FakeAbilityService(LongSupplier clock) {
        this.clock = clock;
    }

    private static String key(UUID player, String id) {
        return player + ":" + id;
    }

    private State get(UUID player, String id) {
        State state = states.get(key(player, id));
        if (state != null && state.mode == Mode.STACKS) {
            long now = clock.getAsLong();
            while (state.stacks < state.maxStacks && now - state.lastRefill >= state.refillMillis) {
                state.stacks++;
                state.lastRefill += state.refillMillis;
            }
        }
        return state;
    }

    @Override
    public void startCooldown(UUID player, String id, Duration time, AbilityDisplay display) {
        start(player, id, Duration.ZERO, time, display);
    }

    @Override
    public void start(UUID player, String id, Duration activeTime, Duration cooldownTime, AbilityDisplay display) {
        State state = new State();
        state.mode = Mode.COOLDOWN;
        state.activeEnd = clock.getAsLong() + activeTime.toMillis();
        state.cooldownEnd = state.activeEnd + cooldownTime.toMillis();
        states.put(key(player, id), state);
    }

    @Override
    public void reduceCooldown(UUID player, String id, Duration amount) {
        State state = get(player, id);
        if (state != null) state.cooldownEnd -= amount.toMillis();
    }

    @Override
    public void stopChanneling(UUID player, String id) {
        State state = get(player, id);
        long now = clock.getAsLong();
        if (state != null && state.mode == Mode.COOLDOWN && now < state.activeEnd) {
            state.cooldownEnd -= state.activeEnd - now;
            state.activeEnd = now;
        }
    }

    @Override
    public boolean isActive(UUID player, String id) {
        State state = get(player, id);
        return state != null && state.mode == Mode.COOLDOWN && clock.getAsLong() < state.activeEnd;
    }

    @Override
    public long getRemainingMillis(UUID player, String id) {
        State state = get(player, id);
        if (state == null || state.mode != Mode.COOLDOWN) return 0;
        return Math.max(0, state.cooldownEnd - clock.getAsLong());
    }

    @Override
    public void setupUltimate(UUID player, String id, double max, AbilityDisplay display) {
        State state = new State();
        state.mode = Mode.ULTIMATE;
        state.maxCharge = max;
        states.put(key(player, id), state);
    }

    @Override
    public void addCharge(UUID player, String id, double amount) {
        State state = get(player, id);
        if (state != null) state.charge = Math.min(state.maxCharge, state.charge + amount);
    }

    @Override
    public void setCharge(UUID player, String id, double value) {
        State state = get(player, id);
        if (state != null) state.charge = value;
    }

    @Override
    public double getCurrentCharge(UUID player, String id) {
        State state = get(player, id);
        return state == null ? 0 : state.charge;
    }

    @Override
    public double getMaxCharge(UUID player, String id) {
        State state = get(player, id);
        return state == null ? 0 : state.maxCharge;
    }

    @Override
    public void setupStocks(UUID player, String id, int maxStacks, Duration refillTime, AbilityDisplay display) {
        State state = new State();
        state.mode = Mode.STACKS;
        state.maxStacks = maxStacks;
        state.stacks = maxStacks;
        state.refillMillis = refillTime.toMillis();
        state.lastRefill = clock.getAsLong();
        states.put(key(player, id), state);
    }

    @Override
    public boolean consumeStack(UUID player, String id) {
        State state = get(player, id);
        if (state == null || state.mode != Mode.STACKS || state.stacks <= 0) return false;
        if (state.stacks == state.maxStacks) state.lastRefill = clock.getAsLong();
        state.stacks--;
        return true;
    }

    @Override
    public int getAvailableStacks(UUID player, String id) {
        State state = get(player, id);
        return state == null ? 0 : state.stacks;
    }

    @Override
    public int getMaxStacks(UUID player, String id) {
        State state = get(player, id);
        return state == null ? 0 : state.maxStacks;
    }

    @Override
    public boolean isReady(UUID player, String id) {
        State state = get(player, id);
        if (state == null) return true;
        return switch (state.mode) {
            case COOLDOWN -> clock.getAsLong() >= state.cooldownEnd;
            case ULTIMATE -> state.charge >= state.maxCharge;
            case STACKS -> state.stacks > 0;
        };
    }

    @Override
    public double getPercentage(UUID player, String id) {
        return 0;
    }

    @Override
    public void reset(UUID player, String id) {
        states.remove(key(player, id));
    }
}
