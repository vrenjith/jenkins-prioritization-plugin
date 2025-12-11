package io.jenkins.plugins.prioritization.audit;

import java.util.Date;
import java.util.Map;

/**
 * Represents a single audit log entry
 */
public class AuditEntry {
    
    public enum EventType {
        JOB_QUEUED,
        PRIORITY_CHANGED,
        BUILD_STARTED,
        BUILD_COMPLETED,
        RATE_LIMIT_REJECTED,
        CONCURRENCY_LIMIT_REJECTED,
        ESCALATION,
        AI_RECOMMENDATION,
        CONFIG_CHANGED
    }
    
    private final EventType eventType;
    private final String jobName;
    private final Date timestamp;
    private final String description;
    private final Map<String, String> metadata;
    
    public AuditEntry(EventType eventType, String jobName, String description, Map<String, String> metadata) {
        this.eventType = eventType;
        this.jobName = jobName;
        this.timestamp = new Date();
        this.description = description;
        this.metadata = metadata;
    }
    
    public EventType getEventType() {
        return eventType;
    }
    
    public String getJobName() {
        return jobName;
    }
    
    public Date getTimestamp() {
        return timestamp;
    }
    
    public String getDescription() {
        return description;
    }
    
    public Map<String, String> getMetadata() {
        return metadata;
    }
}
