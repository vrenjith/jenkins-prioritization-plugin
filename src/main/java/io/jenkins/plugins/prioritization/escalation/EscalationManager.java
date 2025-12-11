package io.jenkins.plugins.prioritization.escalation;

import io.jenkins.plugins.prioritization.metrics.MetricsCollector;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.logging.Logger;
import java.util.stream.Collectors;

/**
 * Manages priority escalation requests
 */
public class EscalationManager {
    private static final Logger LOGGER = Logger.getLogger(EscalationManager.class.getName());
    private static final EscalationManager INSTANCE = new EscalationManager();
    
    private static final long ESCALATION_TIMEOUT_HOURS = 4;
    
    private final Map<String, EscalationRequest> requests = new ConcurrentHashMap<>();
    private final ScheduledExecutorService scheduler = Executors.newScheduledThreadPool(1);
    
    private EscalationManager() {
        // Start expiration checker
        scheduler.scheduleAtFixedRate(this::expireOldRequests, 1, 1, TimeUnit.HOURS);
    }
    
    public static EscalationManager getInstance() {
        return INSTANCE;
    }
    
    /**
     * Submit an escalation request
     */
    public EscalationRequest submitRequest(String jobName, String requestedBy, 
                                          EscalationRequest.EscalationLevel level, 
                                          String justification) {
        String id = UUID.randomUUID().toString();
        EscalationRequest request = new EscalationRequest(id, jobName, requestedBy, level, justification);
        
        requests.put(id, request);
        
        MetricsCollector.getInstance().recordEscalationRequest(
            level.name(),
            EscalationRequest.EscalationStatus.PENDING.name()
        );
        
        LOGGER.info("Escalation request submitted: " + id + " for job " + jobName + 
                   " to level " + level.getDisplayName() + " by " + requestedBy);
        
        // TODO: Send notification to approvers
        
        return request;
    }
    
    /**
     * Approve an escalation request
     */
    public boolean approveRequest(String requestId, String approver, String response) {
        EscalationRequest request = requests.get(requestId);
        if (request == null || !request.isPending()) {
            return false;
        }
        
        request.approve(approver, response);
        
        MetricsCollector.getInstance().recordEscalationRequest(
            request.getLevel().name(),
            EscalationRequest.EscalationStatus.APPROVED.name()
        );
        
        LOGGER.info("Escalation request approved: " + requestId + " by " + approver);
        
        // TODO: Apply priority change to the job
        
        return true;
    }
    
    /**
     * Reject an escalation request
     */
    public boolean rejectRequest(String requestId, String approver, String response) {
        EscalationRequest request = requests.get(requestId);
        if (request == null || !request.isPending()) {
            return false;
        }
        
        request.reject(approver, response);
        
        MetricsCollector.getInstance().recordEscalationRequest(
            request.getLevel().name(),
            EscalationRequest.EscalationStatus.REJECTED.name()
        );
        
        LOGGER.info("Escalation request rejected: " + requestId + " by " + approver);
        
        return true;
    }
    
    /**
     * Get a specific escalation request
     */
    public EscalationRequest getRequest(String requestId) {
        return requests.get(requestId);
    }
    
    /**
     * Get all pending escalation requests
     */
    public Map<String, EscalationRequest> getPendingRequests() {
        return requests.entrySet().stream()
            .filter(e -> e.getValue().isPending())
            .collect(Collectors.toMap(Map.Entry::getKey, Map.Entry::getValue));
    }
    
    /**
     * Get all escalation requests for a specific job
     */
    public Map<String, EscalationRequest> getRequestsForJob(String jobName) {
        return requests.entrySet().stream()
            .filter(e -> e.getValue().getJobName().equals(jobName))
            .collect(Collectors.toMap(Map.Entry::getKey, Map.Entry::getValue));
    }
    
    /**
     * Expire old pending requests
     */
    private void expireOldRequests() {
        long expirationTime = System.currentTimeMillis() - 
                             TimeUnit.HOURS.toMillis(ESCALATION_TIMEOUT_HOURS);
        
        requests.values().stream()
            .filter(r -> r.isPending())
            .filter(r -> r.getRequestTime().getTime() < expirationTime)
            .forEach(r -> {
                r.expire();
                LOGGER.info("Escalation request expired: " + r.getId());
                
                MetricsCollector.getInstance().recordEscalationRequest(
                    r.getLevel().name(),
                    EscalationRequest.EscalationStatus.EXPIRED.name()
                );
            });
    }
    
    /**
     * Check if a job has an approved escalation
     */
    public boolean hasApprovedEscalation(String jobName) {
        return requests.values().stream()
            .anyMatch(r -> r.getJobName().equals(jobName) && r.isApproved());
    }
    
    /**
     * Shutdown the scheduler
     */
    public void shutdown() {
        scheduler.shutdown();
    }
}
