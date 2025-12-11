package io.jenkins.plugins.prioritization.ratelimit;

import hudson.Extension;
import hudson.model.Queue;
import hudson.model.queue.CauseOfBlockage;
import hudson.model.queue.QueueTaskDispatcher;
import io.jenkins.plugins.prioritization.model.BuildContext;
import io.jenkins.plugins.prioritization.utils.BuildContextExtractor;
import io.jenkins.plugins.prioritization.metrics.MetricsCollector;

import java.util.logging.Logger;

/**
 * Queue task dispatcher that enforces token bucket rate limiting
 */
@Extension(ordinal = 90)
public class RateLimitDispatcher extends QueueTaskDispatcher {
    private static final Logger LOGGER = Logger.getLogger(RateLimitDispatcher.class.getName());
    
    private final BuildContextExtractor contextExtractor = new BuildContextExtractor();
    private final RateLimitManager rateLimitManager = RateLimitManager.getInstance();
    
    @Override
    public CauseOfBlockage canRun(Queue.Item item) {
        BuildContext context = contextExtractor.extract(item);
        if (context == null) {
            return null;
        }
        
        // Check team token bucket
        if (!rateLimitManager.tryConsumeTeamToken(context.getTeam())) {
            MetricsCollector.getInstance().recordTokenBucketRejection("team", context.getTeam());
            
            return new CauseOfBlockage() {
                @Override
                public String getShortDescription() {
                    return "Team " + context.getTeam() + " has exceeded their build rate limit. " +
                           "Current tokens: " + rateLimitManager.getTeamTokens(context.getTeam());
                }
            };
        }
        
        // Check repository token bucket
        if (!rateLimitManager.tryConsumeRepoToken(context.getRepository())) {
            MetricsCollector.getInstance().recordTokenBucketRejection("repository", context.getRepository());
            
            return new CauseOfBlockage() {
                @Override
                public String getShortDescription() {
                    return "Repository " + context.getRepository() + " has exceeded its build rate limit. " +
                           "Current tokens: " + rateLimitManager.getRepoTokens(context.getRepository());
                }
            };
        }
        
        return null;
    }
}
