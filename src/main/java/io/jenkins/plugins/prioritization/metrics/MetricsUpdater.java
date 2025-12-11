package io.jenkins.plugins.prioritization.metrics;

import hudson.Extension;
import hudson.model.PeriodicWork;
import hudson.model.Queue;
import hudson.model.Computer;
import io.jenkins.plugins.prioritization.config.GlobalConfiguration;
import io.jenkins.plugins.prioritization.model.JobPriority;
import jenkins.model.Jenkins;

import java.util.logging.Logger;

/**
 * Periodic task to collect and update metrics
 */
@Extension
public class MetricsUpdater extends PeriodicWork {
    private static final Logger LOGGER = Logger.getLogger(MetricsUpdater.class.getName());
    
    @Override
    public long getRecurrencePeriod() {
        return 15000; // Run every 15 seconds
    }
    
    @Override
    protected void doRun() {
        if (!GlobalConfiguration.get().isEnableMetrics()) {
            return;
        }
        
        updateQueueMetrics();
        updateCapacityMetrics();
    }
    
    private void updateQueueMetrics() {
        Jenkins jenkins = Jenkins.getInstanceOrNull();
        if (jenkins == null) return;
        
        Queue queue = jenkins.getQueue();
        
        // Count items by priority
        int[] priorityCounts = new int[JobPriority.values().length];
        long[] priorityWaitTimes = new long[JobPriority.values().length];
        
        for (Queue.Item item : queue.getItems()) {
            // This would need proper priority extraction
            // For now, use default
            int priorityIndex = 2; // P2_NORMAL
            priorityCounts[priorityIndex]++;
            priorityWaitTimes[priorityIndex] += System.currentTimeMillis() - item.getInQueueSince();
        }
        
        // Update metrics
        MetricsCollector collector = MetricsCollector.getInstance();
        for (int i = 0; i < JobPriority.values().length; i++) {
            JobPriority priority = JobPriority.values()[i];
            collector.setQueueDepth(priority.name(), priorityCounts[i]);
            
            if (priorityCounts[i] > 0) {
                double avgWaitSeconds = (priorityWaitTimes[i] / priorityCounts[i]) / 1000.0;
                collector.setQueueWaitTime(priority.name(), avgWaitSeconds);
            }
        }
    }
    
    private void updateCapacityMetrics() {
        Jenkins jenkins = Jenkins.getInstanceOrNull();
        if (jenkins == null) return;
        
        // Calculate capacity saturation
        int totalExecutors = 0;
        int busyExecutors = 0;
        
        for (Computer computer : jenkins.getComputers()) {
            if (computer.isOnline()) {
                totalExecutors += computer.getNumExecutors();
                busyExecutors += computer.countBusy();
            }
        }
        
        if (totalExecutors > 0) {
            double saturation = (double) busyExecutors / totalExecutors;
            MetricsCollector.getInstance().setCapacitySaturation(saturation);
            
            // Check if saturation is above threshold
            if (saturation >= GlobalConfiguration.get().getCapacitySaturationThreshold()) {
                LOGGER.warning("Capacity saturation is high: " + (saturation * 100) + "%");
            }
        }
        
        // Update reserved slots
        int reservedSlots = GlobalConfiguration.get().getReservedSlotsForP0();
        int availableReserved = Math.max(0, totalExecutors - busyExecutors - reservedSlots);
        MetricsCollector.getInstance().setReservedSlotsAvailable(availableReserved);
    }
}
