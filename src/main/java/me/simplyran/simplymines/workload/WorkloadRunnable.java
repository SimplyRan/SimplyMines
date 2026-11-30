package me.simplyran.simplymines.workload;

/*
thx for https://www.spigotmc.org/threads/guide-on-workload-distribution-or-how-to-handle-heavy-splittable-tasks.409003/
fot the guide!
 */


import me.simplyran.simplymines.managers.ConfigManager;
import me.simplyran.simplymines.objects.ConfigData;
import me.simplyran.simplymines.factories.ConfigFactory;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayDeque;
import java.util.Deque;

public class WorkloadRunnable implements Runnable{

    private final ConfigData<Integer> maxWorkloads = ConfigFactory.newConfigData("max_workload", 20_000_000);
    private final ConfigData<Double> maxMillisPerTick = ConfigFactory.newConfigData("max_milles_per_tick", 2.5);

    private final Deque<Workload> workloadDeque = new ArrayDeque<>();

    public WorkloadRunnable(@NotNull ConfigManager configManager){
        configManager.register(maxWorkloads);
        configManager.register(maxMillisPerTick);
    }

    /** Queues a workload. Returns false when the queue is full (max_workload) and it was dropped. */
    public boolean addWorkload(Workload workload){
        if (workloadDeque.size() >= maxWorkloads.getValue()) return false;

        this.workloadDeque.add(workload);
        return true;
    }

    /** Puts a running workload back at the end of the queue. Never dropped, it was already counted. */
    public void requeue(Workload workload){
        this.workloadDeque.add(workload);
    }

    @Override
    public void run() {
        long maxNanosPerTick = (long) (maxMillisPerTick.getValue() * 1E6);
        long stopTime = System.nanoTime() + maxNanosPerTick;

        Workload nextLoad;
        while (System.nanoTime() <= stopTime && (nextLoad = this.workloadDeque.poll()) != null){
            nextLoad.compute();
        }
    }
}
