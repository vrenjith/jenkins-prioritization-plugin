package io.jenkins.plugins.prioritization.metrics;

import io.prometheus.client.Counter;
import io.prometheus.client.Gauge;
import io.prometheus.client.Histogram;
import io.prometheus.client.Summary;

import java.util.logging.Logger;

/**
 * Prometheus metrics collector for job prioritization
 */
public class MetricsCollector {
    private static final Logger LOGGER = Logger.getLogger(MetricsCollector.class.getName());
    private static final MetricsCollector INSTANCE = new MetricsCollector();
    
    // Queue metrics
    private final Gauge queueDepth = Gauge.build()
        .name("jenkins_prioritization_queue_depth")
        .help("Number of items in the build queue by priority")
        .labelNames("priority")
        .register();
    
    private final Gauge queueWaitTime = Gauge.build()
        .name("jenkins_prioritization_queue_wait_time_seconds")
        .help("Time items spend in queue by priority")
        .labelNames("priority")
        .register();
    
    // Build metrics
    private final Counter buildsStarted = Counter.build()
        .name("jenkins_prioritization_builds_started_total")
        .help("Total number of builds started")
        .labelNames("priority", "team", "repository")
        .register();
    
    private final Counter buildsCompleted = Counter.build()
        .name("jenkins_prioritization_builds_completed_total")
        .help("Total number of builds completed")
        .labelNames("priority", "team", "repository", "result")
        .register();
    
    private final Histogram buildDuration = Histogram.build()
        .name("jenkins_prioritization_build_duration_seconds")
        .help("Build duration in seconds")
        .labelNames("priority", "team", "repository")
        .buckets(60, 300, 600, 1800, 3600, 7200)
        .register();
    
    // Concurrency metrics
    private final Gauge concurrentBuildsPerRepo = Gauge.build()
        .name("jenkins_prioritization_concurrent_builds_repo")
        .help("Current number of concurrent builds per repository")
        .labelNames("repository")
        .register();
    
    private final Gauge concurrentBuildsPerBranch = Gauge.build()
        .name("jenkins_prioritization_concurrent_builds_branch")
        .help("Current number of concurrent builds per branch")
        .labelNames("repository", "branch")
        .register();
    
    // Agent usage metrics
    private final Counter agentUsage = Counter.build()
        .name("jenkins_prioritization_agent_usage_total")
        .help("Agent usage by job type")
        .labelNames("agent_label", "job_type", "priority")
        .register();
    
    private final Gauge specialAgentMisuse = Gauge.build()
        .name("jenkins_prioritization_special_agent_misuse")
        .help("Number of times special agents are used for generic builds")
        .labelNames("agent_label")
        .register();
    
    // Capacity metrics
    private final Gauge capacitySaturation = Gauge.build()
        .name("jenkins_prioritization_capacity_saturation")
        .help("Current capacity saturation percentage")
        .register();
    
    private final Gauge reservedSlotsAvailable = Gauge.build()
        .name("jenkins_prioritization_reserved_slots_available")
        .help("Number of reserved P0 slots currently available")
        .register();
    
    // Token bucket metrics
    private final Gauge tokenBucketLevel = Gauge.build()
        .name("jenkins_prioritization_token_bucket_level")
        .help("Current token bucket level")
        .labelNames("type", "identifier")
        .register();
    
    private final Counter tokenBucketRejections = Counter.build()
        .name("jenkins_prioritization_token_bucket_rejections_total")
        .help("Number of builds rejected due to token bucket limits")
        .labelNames("type", "identifier")
        .register();
    
    // Code change metrics
    private final Counter codeChangePriorityAdjustments = Counter.build()
        .name("jenkins_prioritization_code_change_adjustments_total")
        .help("Number of priority adjustments based on code changes")
        .labelNames("adjustment_type")
        .register();
    
    private final Summary codeToDocRatio = Summary.build()
        .name("jenkins_prioritization_code_to_doc_ratio")
        .help("Ratio of code changes to documentation changes")
        .labelNames("repository")
        .register();
    
    // Escalation metrics
    private final Counter escalationRequests = Counter.build()
        .name("jenkins_prioritization_escalation_requests_total")
        .help("Number of priority escalation requests")
        .labelNames("level", "status")
        .register();
    
    private MetricsCollector() {
        // Private constructor for singleton
    }
    
    public static MetricsCollector getInstance() {
        return INSTANCE;
    }
    
    public void initialize() {
        LOGGER.info("Initializing metrics collector");
    }
    
    // Queue metrics methods
    public void setQueueDepth(String priority, double value) {
        queueDepth.labels(priority).set(value);
    }
    
    public void setQueueWaitTime(String priority, double seconds) {
        queueWaitTime.labels(priority).set(seconds);
    }
    
    // Build metrics methods
    public void recordBuildStarted(String priority, String team, String repository) {
        buildsStarted.labels(priority, team, repository).inc();
    }
    
    public void recordBuildCompleted(String priority, String team, String repository, String result) {
        buildsCompleted.labels(priority, team, repository, result).inc();
    }
    
    public void recordBuildDuration(String priority, String team, String repository, double seconds) {
        buildDuration.labels(priority, team, repository).observe(seconds);
    }
    
    // Concurrency metrics methods
    public void setConcurrentBuildsPerRepo(String repository, int count) {
        concurrentBuildsPerRepo.labels(repository).set(count);
    }
    
    public void setConcurrentBuildsPerBranch(String repository, String branch, int count) {
        concurrentBuildsPerBranch.labels(repository, branch).set(count);
    }
    
    // Agent usage methods
    public void recordAgentUsage(String agentLabel, String jobType, String priority) {
        agentUsage.labels(agentLabel, jobType, priority).inc();
    }
    
    public void recordSpecialAgentMisuse(String agentLabel) {
        specialAgentMisuse.labels(agentLabel).inc();
    }
    
    // Capacity methods
    public void setCapacitySaturation(double percentage) {
        capacitySaturation.set(percentage);
    }
    
    public void setReservedSlotsAvailable(int count) {
        reservedSlotsAvailable.set(count);
    }
    
    // Token bucket methods
    public void setTokenBucketLevel(String type, String identifier, double level) {
        tokenBucketLevel.labels(type, identifier).set(level);
    }
    
    public void recordTokenBucketRejection(String type, String identifier) {
        tokenBucketRejections.labels(type, identifier).inc();
    }
    
    // Code change methods
    public void recordCodeChangePriorityAdjustment(String adjustmentType) {
        codeChangePriorityAdjustments.labels(adjustmentType).inc();
    }
    
    public void recordCodeToDocRatio(String repository, double ratio) {
        codeToDocRatio.labels(repository).observe(ratio);
    }
    
    // Escalation methods
    public void recordEscalationRequest(String level, String status) {
        escalationRequests.labels(level, status).inc();
    }
}
