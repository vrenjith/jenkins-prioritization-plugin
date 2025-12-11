package io.jenkins.plugins.prioritization.queue;

import hudson.Extension;
import hudson.model.Queue;
import hudson.model.queue.QueueSorter;
import io.jenkins.plugins.prioritization.config.GlobalConfiguration;
import io.jenkins.plugins.prioritization.model.JobPriority;
import io.jenkins.plugins.prioritization.utils.PriorityCalculator;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.logging.Logger;

/**
 * Custom queue sorter that prioritizes jobs based on multiple factors:
 * - Job priority level
 * - Build history (shorter jobs first within same priority)
 * - Code change analysis (doc-heavy changes get lower priority)
 * - Time in queue
 */
@Extension(ordinal = 100)
public class PriorityQueueSorter extends QueueSorter {
    private static final Logger LOGGER = Logger.getLogger(PriorityQueueSorter.class.getName());
    
    private final PriorityCalculator priorityCalculator = new PriorityCalculator();
    
    @Override
    public void sortBuildableItems(List<Queue.BuildableItem> buildables) {
        if (!GlobalConfiguration.get().isEnablePriorityQueues()) {
            return;
        }
        
        List<Queue.BuildableItem> mutableList = new ArrayList<>(buildables);
        
        Collections.sort(mutableList, new Comparator<Queue.BuildableItem>() {
            @Override
            public int compare(Queue.BuildableItem item1, Queue.BuildableItem item2) {
                // Calculate effective priority for each item
                int priority1 = priorityCalculator.calculateEffectivePriority(item1);
                int priority2 = priorityCalculator.calculateEffectivePriority(item2);
                
                // Higher priority comes first
                int priorityComparison = Integer.compare(priority2, priority1);
                if (priorityComparison != 0) {
                    return priorityComparison;
                }
                
                // If same priority, prefer shorter jobs
                long avgDuration1 = priorityCalculator.getAverageDuration(item1);
                long avgDuration2 = priorityCalculator.getAverageDuration(item2);
                
                if (avgDuration1 > 0 && avgDuration2 > 0) {
                    int durationComparison = Long.compare(avgDuration1, avgDuration2);
                    if (durationComparison != 0) {
                        return durationComparison;
                    }
                }
                
                // Finally, use time in queue (older items first)
                return Long.compare(item1.getInQueueSince(), item2.getInQueueSince());
            }
        });
        
        buildables.clear();
        buildables.addAll(mutableList);
        
        LOGGER.fine("Sorted " + buildables.size() + " buildable items by priority");
    }
}
