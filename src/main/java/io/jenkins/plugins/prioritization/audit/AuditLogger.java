package io.jenkins.plugins.prioritization.audit;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;

import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.text.SimpleDateFormat;
import java.util.*;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.logging.Logger;
import java.util.stream.Collectors;

/**
 * Audit logger for tracking all job prioritization decisions and actions
 */
public class AuditLogger {
    private static final Logger LOGGER = Logger.getLogger(AuditLogger.class.getName());
    private static final AuditLogger INSTANCE = new AuditLogger();
    
    private static final String AUDIT_LOG_DIR = "prioritization-audit-logs";
    private static final int MAX_IN_MEMORY_ENTRIES = 1000;
    
    private final Queue<AuditEntry> recentEntries = new ConcurrentLinkedQueue<>();
    private final Gson gson = new GsonBuilder().setPrettyPrinting().create();
    
    private AuditLogger() {
        // Private constructor
    }
    
    public static AuditLogger getInstance() {
        return INSTANCE;
    }
    
    public void initialize() {
        LOGGER.info("Initializing audit logger");
        ensureAuditDirectoryExists();
    }
    
    /**
     * Log a job queued event
     */
    public void logJobQueued(String jobName, String priority, String team, String repository) {
        AuditEntry entry = new AuditEntry(
            AuditEntry.EventType.JOB_QUEUED,
            jobName,
            "Job queued with priority " + priority,
            Map.of(
                "priority", priority,
                "team", team,
                "repository", repository
            )
        );
        
        logEntry(entry);
    }
    
    /**
     * Log a priority change event
     */
    public void logPriorityChange(String jobName, String oldPriority, String newPriority, String reason) {
        AuditEntry entry = new AuditEntry(
            AuditEntry.EventType.PRIORITY_CHANGED,
            jobName,
            "Priority changed from " + oldPriority + " to " + newPriority + ": " + reason,
            Map.of(
                "oldPriority", oldPriority,
                "newPriority", newPriority,
                "reason", reason
            )
        );
        
        logEntry(entry);
    }
    
    /**
     * Log a build started event
     */
    public void logBuildStarted(String jobName, String priority, long queueTime) {
        AuditEntry entry = new AuditEntry(
            AuditEntry.EventType.BUILD_STARTED,
            jobName,
            "Build started after " + (queueTime / 1000) + " seconds in queue",
            Map.of(
                "priority", priority,
                "queueTimeMs", String.valueOf(queueTime)
            )
        );
        
        logEntry(entry);
    }
    
    /**
     * Log a build completed event
     */
    public void logBuildCompleted(String jobName, String priority, long duration, String result) {
        AuditEntry entry = new AuditEntry(
            AuditEntry.EventType.BUILD_COMPLETED,
            jobName,
            "Build completed with result " + result + " in " + (duration / 1000) + " seconds",
            Map.of(
                "priority", priority,
                "durationMs", String.valueOf(duration),
                "result", result
            )
        );
        
        logEntry(entry);
    }
    
    /**
     * Log a rate limit rejection
     */
    public void logRateLimitRejection(String jobName, String limitType, String identifier) {
        AuditEntry entry = new AuditEntry(
            AuditEntry.EventType.RATE_LIMIT_REJECTED,
            jobName,
            "Build rejected due to " + limitType + " rate limit for " + identifier,
            Map.of(
                "limitType", limitType,
                "identifier", identifier
            )
        );
        
        logEntry(entry);
    }
    
    /**
     * Log a concurrency limit rejection
     */
    public void logConcurrencyRejection(String jobName, String limitType, String repository) {
        AuditEntry entry = new AuditEntry(
            AuditEntry.EventType.CONCURRENCY_LIMIT_REJECTED,
            jobName,
            "Build rejected due to " + limitType + " concurrency limit for " + repository,
            Map.of(
                "limitType", limitType,
                "repository", repository
            )
        );
        
        logEntry(entry);
    }
    
    /**
     * Log an escalation event
     */
    public void logEscalation(String jobName, String level, String status, String approver) {
        AuditEntry entry = new AuditEntry(
            AuditEntry.EventType.ESCALATION,
            jobName,
            "Escalation to " + level + " " + status + (approver != null ? " by " + approver : ""),
            Map.of(
                "level", level,
                "status", status,
                "approver", approver != null ? approver : "none"
            )
        );
        
        logEntry(entry);
    }
    
    /**
     * Log an AI priority recommendation
     */
    public void logAIRecommendation(String jobName, String currentPriority, String recommendedPriority, 
                                   String reason, double confidence) {
        AuditEntry entry = new AuditEntry(
            AuditEntry.EventType.AI_RECOMMENDATION,
            jobName,
            "AI recommends priority " + recommendedPriority + " (confidence: " + confidence + "): " + reason,
            Map.of(
                "currentPriority", currentPriority,
                "recommendedPriority", recommendedPriority,
                "reason", reason,
                "confidence", String.valueOf(confidence)
            )
        );
        
        logEntry(entry);
    }
    
    /**
     * Write an entry to the audit log
     */
    private void logEntry(AuditEntry entry) {
        // Add to in-memory queue
        recentEntries.offer(entry);
        if (recentEntries.size() > MAX_IN_MEMORY_ENTRIES) {
            recentEntries.poll();
        }
        
        // Write to file asynchronously
        writeToFile(entry);
        
        LOGGER.fine("Audit entry logged: " + entry.getEventType() + " for " + entry.getJobName());
    }
    
    /**
     * Write entry to daily log file
     */
    private void writeToFile(AuditEntry entry) {
        try {
            String date = new SimpleDateFormat("yyyy-MM-dd").format(entry.getTimestamp());
            File logFile = new File(AUDIT_LOG_DIR, "audit-" + date + ".json");
            
            // Append to file
            try (FileWriter writer = new FileWriter(logFile, true)) {
                writer.write(gson.toJson(entry) + "\n");
            }
        } catch (IOException e) {
            LOGGER.severe("Failed to write audit entry to file: " + e.getMessage());
        }
    }
    
    /**
     * Get recent audit entries
     */
    public List<AuditEntry> getRecentEntries(int limit) {
        return recentEntries.stream()
            .sorted(Comparator.comparing(AuditEntry::getTimestamp).reversed())
            .limit(limit)
            .collect(Collectors.toList());
    }
    
    /**
     * Get audit entries for a specific job
     */
    public List<AuditEntry> getEntriesForJob(String jobName, int limit) {
        return recentEntries.stream()
            .filter(e -> e.getJobName().equals(jobName))
            .sorted(Comparator.comparing(AuditEntry::getTimestamp).reversed())
            .limit(limit)
            .collect(Collectors.toList());
    }
    
    /**
     * Search audit log files
     */
    public List<AuditEntry> searchLogs(String jobName, Date startDate, Date endDate) {
        List<AuditEntry> results = new ArrayList<>();
        
        try {
            File logDir = new File(AUDIT_LOG_DIR);
            if (!logDir.exists()) {
                return results;
            }
            
            SimpleDateFormat dateFormat = new SimpleDateFormat("yyyy-MM-dd");
            
            for (File file : logDir.listFiles((dir, name) -> name.startsWith("audit-") && name.endsWith(".json"))) {
                List<String> lines = Files.readAllLines(Paths.get(file.getPath()));
                for (String line : lines) {
                    AuditEntry entry = gson.fromJson(line, AuditEntry.class);
                    
                    if (jobName != null && !entry.getJobName().equals(jobName)) {
                        continue;
                    }
                    
                    if (startDate != null && entry.getTimestamp().before(startDate)) {
                        continue;
                    }
                    
                    if (endDate != null && entry.getTimestamp().after(endDate)) {
                        continue;
                    }
                    
                    results.add(entry);
                }
            }
        } catch (IOException e) {
            LOGGER.severe("Failed to search audit logs: " + e.getMessage());
        }
        
        return results;
    }
    
    private void ensureAuditDirectoryExists() {
        File dir = new File(AUDIT_LOG_DIR);
        if (!dir.exists()) {
            dir.mkdirs();
        }
    }
}
