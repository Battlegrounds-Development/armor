package me.remag501.armor.testutil;

import java.util.UUID;
import java.util.function.Predicate;
import me.remag501.core.api.task.KeyedTickable;
import me.remag501.core.api.task.TaskService;

/** {@link TaskService} that never runs anything (ArmorManager only uses it for the delayed cosmetic helmet). */
public final class FakeTaskService implements TaskService {

    @Override
    public void subscribe(UUID ownerId, String category, int delay, int interval, boolean allowDuplicates,
                          Predicate<Integer> logic) { }

    @Override
    public void subscribe(UUID ownerId, String category, int delay, int interval, Predicate<Integer> logic) { }

    @Override
    public void subscribe(UUID id, int delay, int interval, Predicate<Integer> logic) { }

    @Override
    public void subscribe(UUID id, int interval, Predicate<Integer> logic) { }

    @Override
    public void subscribe(UUID id, Predicate<Integer> logic) { }

    @Override
    public void delay(int delayTicks, Runnable logic) { }

    @Override
    public void stopTask(UUID ownerId, String namespace) { }

    @Override
    public void subscribe(KeyedTickable tickable) { }
}
