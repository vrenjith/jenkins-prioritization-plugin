package io.jenkins.plugins.prioritization.ai;

import io.jenkins.plugins.prioritization.audit.AuditEntry;
import io.jenkins.plugins.prioritization.audit.AuditLogger;
import io.jenkins.plugins.prioritization.model.JobPriority;

import java.util.List;
import java.util.logging.Logger;

/**
 * AI-based priority recommendation engine
 * 
 * This is a placeholder implementation. In a real scenario, this would:
 * - Integrate with an ML model trained on historical build data
 * - Analyze patterns in successful vs failed builds
 * - Consider time of day, team, repository patterns
 * - Use natural language processing on commit messages
 * - Integrate with external AI services (Azure OpenAI, etc.)
 */
public class PriorityRecommendationEngine {
    private static final Logger LOGGER = Logger.getLogger(PriorityRecommendationEngine.class.getName());
    
    /**
     * Recommendation result
     */
    public static class Recommendation {
        private final JobPriority recommendedPriority;
        private final String reason;
        private final double confidence;
        
        public Recommendation(JobPriority recommendedPriority, String reason, double confidence) {
            this.recommendedPriority = recommendedPriority;
            this.reason = reason;
            this.confidence = confidence;
        }
        
        public JobPriority getRecommendedPriority() {
            return recommendedPriority;
        }
        
        public String getReason() {
            return reason;
        }
        
        public double getConfidence() {
            return confidence;
        }
    }
    
    /**
     * Analyze build history and recommend priority
     */
    public Recommendation recommendPriority(String jobName, String repository, String branch, 
                                           String team, List<AuditEntry> history) {
        
        // Simple heuristic-based recommendation for demonstration
        // In production, this would use a trained ML model
        
        JobPriority recommended = JobPriority.P2_NORMAL;
        String reason = "Default priority based on heuristics";
        double confidence = 0.5;
        
        // Analyze recent history
        if (history != null && !history.isEmpty()) {
            long recentFailures = history.stream()
                .filter(e -> e.getEventType() == AuditEntry.EventType.BUILD_COMPLETED)
                .filter(e -> e.getMetadata().getOrDefault("result", "").equals("FAILURE"))
                .count();
            
            if (recentFailures > 3) {
                recommended = JobPriority.P3_LOW;
                reason = "Multiple recent failures detected, recommending lower priority for debugging";
                confidence = 0.75;
            }
        }
        
        // Check for critical keywords in job name
        if (jobName.toLowerCase().contains("hotfix") || 
            jobName.toLowerCase().contains("security") ||
            jobName.toLowerCase().contains("critical")) {
            recommended = JobPriority.P1_HIGH;
            reason = "Job name indicates critical/security work";
            confidence = 0.85;
        }
        
        // Main branch builds get higher priority
        if (branch.equals("main") || branch.equals("master")) {
            if (recommended.getWeight() < JobPriority.P2_NORMAL.getWeight()) {
                recommended = JobPriority.P2_NORMAL;
                reason = "Main branch builds should have at least normal priority";
                confidence = 0.8;
            }
        }
        
        // Log the recommendation
        AuditLogger.getInstance().logAIRecommendation(
            jobName,
            JobPriority.P2_NORMAL.name(),
            recommended.name(),
            reason,
            confidence
        );
        
        LOGGER.info("AI recommendation for " + jobName + ": " + recommended.name() + 
                   " (confidence: " + confidence + ") - " + reason);
        
        return new Recommendation(recommended, reason, confidence);
    }
    
    /**
     * Analyze build patterns and suggest optimizations
     */
    public String analyzeBuildPatterns(String jobName, List<AuditEntry> history) {
        if (history == null || history.isEmpty()) {
            return "Insufficient data for pattern analysis";
        }
        
        StringBuilder analysis = new StringBuilder();
        
        // Analyze build frequency
        long buildCount = history.stream()
            .filter(e -> e.getEventType() == AuditEntry.EventType.BUILD_STARTED)
            .count();
        
        analysis.append("Total builds: ").append(buildCount).append("\n");
        
        // Analyze success rate
        long completed = history.stream()
            .filter(e -> e.getEventType() == AuditEntry.EventType.BUILD_COMPLETED)
            .count();
        
        long successful = history.stream()
            .filter(e -> e.getEventType() == AuditEntry.EventType.BUILD_COMPLETED)
            .filter(e -> e.getMetadata().getOrDefault("result", "").equals("SUCCESS"))
            .count();
        
        if (completed > 0) {
            double successRate = (double) successful / completed * 100;
            analysis.append("Success rate: ").append(String.format("%.1f%%", successRate)).append("\n");
            
            if (successRate < 50) {
                analysis.append("⚠ Low success rate detected. Consider fixing issues before queuing more builds.\n");
            }
        }
        
        // Analyze rate limit hits
        long rateLimitRejections = history.stream()
            .filter(e -> e.getEventType() == AuditEntry.EventType.RATE_LIMIT_REJECTED)
            .count();
        
        if (rateLimitRejections > 0) {
            analysis.append("⚠ ").append(rateLimitRejections)
                   .append(" builds rejected due to rate limits. Consider local testing.\n");
        }
        
        return analysis.toString();
    }
}
