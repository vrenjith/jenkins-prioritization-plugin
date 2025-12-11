package io.jenkins.plugins.prioritization.concurrency;

import hudson.Extension;
import hudson.model.Queue;
import hudson.model.queue.CauseOfBlockage;
import hudson.model.queue.QueueTaskDispatcher;
import io.jenkins.plugins.prioritization.config.GlobalConfiguration;
import io.jenkins.plugins.prioritization.model.BuildContext;
import io.jenkins.plugins.prioritization.utils.BuildContextExtractor;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.logging.Logger;

/**
 * Limits concurrent builds per repository and branch to ensure fair share
 */
@Extension
public class ConcurrencyLimiter extends QueueTaskDispatcher {
    private static final Logger LOGGER = Logger.getLogger(ConcurrencyLimiter.class.getName());
    
    private final Map<String, Integer> runningBuildsPerRepo = new ConcurrentHashMap<>();
    private final Map<String, Integer> runningBuildsPerBranch = new ConcurrentHashMap<>();
    private final BuildContextExtractor contextExtractor = new BuildContextExtractor();
    
    @Override
    public CauseOfBlockage canRun(Queue.Item item) {
        if (!GlobalConfiguration.get().isEnableConcurrencyLimits()) {
            return null;
        }
        
        BuildContext context = contextExtractor.extract(item);
        if (context == null) {
            return null; // No context means we can't enforce limits
        }
        
        // Check repository-level concurrency
        int repoLimit = GlobalConfiguration.get().getMaxConcurrentBuildsPerRepo();
        int currentRepoBuilds = runningBuildsPerRepo.getOrDefault(context.getRepository(), 0);
        
        if (currentRepoBuilds >= repoLimit) {
            return new CauseOfBlockage() {
                @Override
                public String getShortDescription() {
                    return "Repository " + context.getRepository() + 
                           " has reached the maximum concurrent builds limit (" + repoLimit + ")";
                }
            };
        }
        
        // Check branch-level concurrency
        int branchLimit = GlobalConfiguration.get().getMaxConcurrentBuildsPerBranch();
        int currentBranchBuilds = runningBuildsPerBranch.getOrDefault(context.getKey(), 0);
        
        if (currentBranchBuilds >= branchLimit) {
            return new CauseOfBlockage() {
                @Override
                public String getShortDescription() {
                    return "Branch " + context.getBranch() + " in " + context.getRepository() + 
                           " has reached the maximum concurrent builds limit (" + branchLimit + ")";
                }
            };
        }
        
        return null; // No blocking
    }
    
    /**
     * Called when a build starts
     */
    public void onBuildStarted(BuildContext context) {
        if (context == null) return;
        
        runningBuildsPerRepo.merge(context.getRepository(), 1, Integer::sum);
        runningBuildsPerBranch.merge(context.getKey(), 1, Integer::sum);
        
        LOGGER.fine("Build started for " + context.getKey() + 
                   ". Repo builds: " + runningBuildsPerRepo.get(context.getRepository()) +
                   ", Branch builds: " + runningBuildsPerBranch.get(context.getKey()));
    }
    
    /**
     * Called when a build completes
     */
    public void onBuildCompleted(BuildContext context) {
        if (context == null) return;
        
        runningBuildsPerRepo.computeIfPresent(context.getRepository(), (k, v) -> v > 1 ? v - 1 : null);
        runningBuildsPerBranch.computeIfPresent(context.getKey(), (k, v) -> v > 1 ? v - 1 : null);
        
        LOGGER.fine("Build completed for " + context.getKey());
    }
    
    /**
     * Get current statistics
     */
    public Map<String, Integer> getRepoStatistics() {
        return new ConcurrentHashMap<>(runningBuildsPerRepo);
    }
    
    public Map<String, Integer> getBranchStatistics() {
        return new ConcurrentHashMap<>(runningBuildsPerBranch);
    }
}
