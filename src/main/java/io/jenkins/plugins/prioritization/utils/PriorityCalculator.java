package io.jenkins.plugins.prioritization.utils;

import hudson.model.Queue;
import hudson.model.Run;
import hudson.model.Job;
import io.jenkins.plugins.prioritization.model.JobPriority;
import io.jenkins.plugins.prioritization.config.GlobalConfiguration;
import io.jenkins.plugins.prioritization.properties.PriorityJobProperty;

import java.util.logging.Logger;

/**
 * Calculates effective priority for queue items
 */
public class PriorityCalculator {
    private static final Logger LOGGER = Logger.getLogger(PriorityCalculator.class.getName());
    
    /**
     * Calculate effective priority considering:
     * - Base priority from job configuration
     * - Code change analysis
     * - Time in queue (aging)
     */
    public int calculateEffectivePriority(Queue.Item item) {
        int basePriority = getBasePriority(item);
        
        // Apply code change analysis if enabled
        if (GlobalConfiguration.get().isEnableCodeAnalysis()) {
            basePriority = adjustForCodeChanges(item, basePriority);
        }
        
        // Apply aging factor (items waiting longer get slight boost)
        basePriority = applyAgingBoost(item, basePriority);
        
        return basePriority;
    }
    
    /**
     * Get base priority from job property
     */
    private int getBasePriority(Queue.Item item) {
        if (item.task instanceof Job) {
            Job<?, ?> job = (Job<?, ?>) item.task;
            PriorityJobProperty property = job.getProperty(PriorityJobProperty.class);
            if (property != null) {
                return property.getPriority().getWeight();
            }
        }
        return JobPriority.P2_NORMAL.getWeight();
    }
    
    /**
     * Adjust priority based on code changes
     * If changes are mostly docs/comments, reduce priority
     */
    private int adjustForCodeChanges(Queue.Item item, int basePriority) {
        // This would be implemented with actual SCM change analysis
        // For now, return base priority
        // TODO: Implement CodeChangeAnalyzer integration
        return basePriority;
    }
    
    /**
     * Apply aging boost to items waiting in queue
     * Each hour in queue adds a small boost
     */
    private int applyAgingBoost(Queue.Item item, int basePriority) {
        long timeInQueue = System.currentTimeMillis() - item.getInQueueSince();
        long hoursInQueue = timeInQueue / (1000 * 60 * 60);
        
        // Add 1% boost per hour, max 20%
        int agingBoost = (int) Math.min(hoursInQueue, 20);
        return basePriority + (basePriority * agingBoost / 100);
    }
    
    /**
     * Get average duration of recent builds for this job
     */
    public long getAverageDuration(Queue.Item item) {
        if (!(item.task instanceof Job)) {
            return 0;
        }
        
        Job<?, ?> job = (Job<?, ?>) item.task;
        
        // Calculate average from last 5 successful builds
        long totalDuration = 0;
        int count = 0;
        int maxBuilds = 5;
        
        Run<?, ?> run = job.getLastSuccessfulBuild();
        while (run != null && count < maxBuilds) {
            totalDuration += run.getDuration();
            count++;
            run = run.getPreviousSuccessfulBuild();
        }
        
        if (count == 0) {
            return 0;
        }
        
        return totalDuration / count;
    }
    
    /**
     * Check if a job is considered "short" based on build history
     */
    public boolean isShortJob(Queue.Item item) {
        long avgDuration = getAverageDuration(item);
        int threshold = GlobalConfiguration.get().getShortJobThresholdSeconds() * 1000;
        return avgDuration > 0 && avgDuration < threshold;
    }
}
