package io.jenkins.plugins.prioritization.escalation;

import hudson.model.User;
import io.jenkins.plugins.prioritization.model.JobPriority;

import java.util.Date;

/**
 * Represents an escalation request to increase job priority
 */
public class EscalationRequest {
    
    public enum EscalationLevel {
        MANAGER("Manager", JobPriority.P1_HIGH),
        DIRECTOR("Director", JobPriority.P0_CRITICAL),
        CTO("CTO", JobPriority.P0_CRITICAL);
        
        private final String displayName;
        private final JobPriority targetPriority;
        
        EscalationLevel(String displayName, JobPriority targetPriority) {
            this.displayName = displayName;
            this.targetPriority = targetPriority;
        }
        
        public String getDisplayName() {
            return displayName;
        }
        
        public JobPriority getTargetPriority() {
            return targetPriority;
        }
    }
    
    public enum EscalationStatus {
        PENDING,
        APPROVED,
        REJECTED,
        EXPIRED
    }
    
    private final String id;
    private final String jobName;
    private final String requestedBy;
    private final EscalationLevel level;
    private final String justification;
    private final Date requestTime;
    
    private EscalationStatus status;
    private String approver;
    private Date responseTime;
    private String response;
    
    public EscalationRequest(String id, String jobName, String requestedBy, 
                           EscalationLevel level, String justification) {
        this.id = id;
        this.jobName = jobName;
        this.requestedBy = requestedBy;
        this.level = level;
        this.justification = justification;
        this.requestTime = new Date();
        this.status = EscalationStatus.PENDING;
    }
    
    public void approve(String approver, String response) {
        this.status = EscalationStatus.APPROVED;
        this.approver = approver;
        this.response = response;
        this.responseTime = new Date();
    }
    
    public void reject(String approver, String response) {
        this.status = EscalationStatus.REJECTED;
        this.approver = approver;
        this.response = response;
        this.responseTime = new Date();
    }
    
    public void expire() {
        this.status = EscalationStatus.EXPIRED;
    }
    
    // Getters
    
    public String getId() {
        return id;
    }
    
    public String getJobName() {
        return jobName;
    }
    
    public String getRequestedBy() {
        return requestedBy;
    }
    
    public EscalationLevel getLevel() {
        return level;
    }
    
    public String getJustification() {
        return justification;
    }
    
    public Date getRequestTime() {
        return requestTime;
    }
    
    public EscalationStatus getStatus() {
        return status;
    }
    
    public String getApprover() {
        return approver;
    }
    
    public Date getResponseTime() {
        return responseTime;
    }
    
    public String getResponse() {
        return response;
    }
    
    public boolean isPending() {
        return status == EscalationStatus.PENDING;
    }
    
    public boolean isApproved() {
        return status == EscalationStatus.APPROVED;
    }
}
