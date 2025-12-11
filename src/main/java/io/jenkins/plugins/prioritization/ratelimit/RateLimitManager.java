package io.jenkins.plugins.prioritization.ratelimit;

import io.jenkins.plugins.prioritization.config.GlobalConfiguration;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.logging.Logger;

/**
 * Token bucket manager for rate limiting builds
 */
public class RateLimitManager {
    private static final Logger LOGGER = Logger.getLogger(RateLimitManager.class.getName());
    private static final RateLimitManager INSTANCE = new RateLimitManager();
    
    private final Map<String, TokenBucket> teamBuckets = new ConcurrentHashMap<>();
    private final Map<String, TokenBucket> repoBuckets = new ConcurrentHashMap<>();
    private final ScheduledExecutorService scheduler = Executors.newScheduledThreadPool(1);
    
    private RateLimitManager() {
        scheduler.scheduleAtFixedRate(this::refillTokens, 1, 1, TimeUnit.MINUTES);
    }
    
    public static RateLimitManager getInstance() {
        return INSTANCE;
    }
    
    public boolean tryConsumeTeamToken(String team) {
        if (!GlobalConfiguration.get().isEnableTokenBuckets()) {
            return true;
        }
        
        TokenBucket bucket = teamBuckets.computeIfAbsent(team, k -> 
            new TokenBucket(GlobalConfiguration.get().getTokensPerTeamPerHour())
        );
        
        return bucket.tryConsume();
    }
    
    public boolean tryConsumeRepoToken(String repository) {
        if (!GlobalConfiguration.get().isEnableTokenBuckets()) {
            return true;
        }
        
        TokenBucket bucket = repoBuckets.computeIfAbsent(repository, k -> 
            new TokenBucket(GlobalConfiguration.get().getTokensPerRepoPerHour())
        );
        
        return bucket.tryConsume();
    }
    
    public int getTeamTokens(String team) {
        TokenBucket bucket = teamBuckets.get(team);
        return bucket != null ? bucket.getTokens() : GlobalConfiguration.get().getTokensPerTeamPerHour();
    }
    
    public int getRepoTokens(String repository) {
        TokenBucket bucket = repoBuckets.get(repository);
        return bucket != null ? bucket.getTokens() : GlobalConfiguration.get().getTokensPerRepoPerHour();
    }
    
    private void refillTokens() {
        int teamTokens = GlobalConfiguration.get().getTokensPerTeamPerHour();
        int repoTokens = GlobalConfiguration.get().getTokensPerRepoPerHour();
        
        for (TokenBucket bucket : teamBuckets.values()) {
            bucket.refill(teamTokens / 60);
        }
        
        for (TokenBucket bucket : repoBuckets.values()) {
            bucket.refill(repoTokens / 60);
        }
    }
    
    private static class TokenBucket {
        private final int capacity;
        private int tokens;
        
        TokenBucket(int capacity) {
            this.capacity = capacity;
            this.tokens = capacity;
        }
        
        synchronized boolean tryConsume() {
            if (tokens > 0) {
                tokens--;
                return true;
            }
            return false;
        }
        
        synchronized void refill(int amount) {
            tokens = Math.min(capacity, tokens + amount);
        }
        
        synchronized int getTokens() {
            return tokens;
        }
    }
}
