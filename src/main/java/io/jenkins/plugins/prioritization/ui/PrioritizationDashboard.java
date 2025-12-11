package io.jenkins.plugins.prioritization.ui;

import hudson.Extension;
import hudson.model.RootAction;
import io.jenkins.plugins.prioritization.audit.AuditLogger;
import io.jenkins.plugins.prioritization.audit.AuditEntry;
import io.jenkins.plugins.prioritization.escalation.EscalationManager;
import io.jenkins.plugins.prioritization.escalation.EscalationRequest;
import io.jenkins.plugins.prioritization.metrics.MetricsCollector;
import io.jenkins.plugins.prioritization.ratelimit.RateLimitManager;
import jenkins.model.Jenkins;
import org.kohsuke.stapler.StaplerRequest;
import org.kohsuke.stapler.StaplerResponse;

import javax.servlet.ServletException;
import java.io.IOException;
import java.util.List;
import java.util.Map;

/**
 * Main dashboard for job prioritization observability
 */
@Extension
public class PrioritizationDashboard implements RootAction {
    
    @Override
    public String getIconFileName() {
        return "graph.png";
    }
    
    @Override
    public String getDisplayName() {
        return "Job Prioritization Dashboard";
    }
    
    @Override
    public String getUrlName() {
        return "prioritization-dashboard";
    }
    
    /**
     * Get recent audit entries
     */
    public List<AuditEntry> getRecentAuditEntries() {
        return AuditLogger.getInstance().getRecentEntries(100);
    }
    
    /**
     * Get pending escalation requests
     */
    public Map<String, EscalationRequest> getPendingEscalations() {
        return EscalationManager.getInstance().getPendingRequests();
    }
    
    /**
     * Get token bucket status for teams
     */
    public Map<String, Integer> getTeamTokenStatus() {
        // This would return current token levels for all teams
        // For now, return empty map
        return Map.of();
    }
    
    /**
     * Get current queue statistics
     */
    public QueueStatistics getQueueStatistics() {
        Jenkins jenkins = Jenkins.getInstanceOrNull();
        if (jenkins == null) {
            return new QueueStatistics(0, 0, 0, 0);
        }
        
        int queueSize = jenkins.getQueue().getItems().length;
        int totalExecutors = jenkins.getNumExecutors();
        int busyExecutors = jenkins.toComputer().countBusy();
        int idleExecutors = totalExecutors - busyExecutors;
        
        return new QueueStatistics(queueSize, totalExecutors, busyExecutors, idleExecutors);
    }
    
    /**
     * Handle escalation approval
     */
    public void doApproveEscalation(StaplerRequest req, StaplerResponse rsp) 
            throws ServletException, IOException {
        String requestId = req.getParameter("requestId");
        String approver = Jenkins.getAuthentication2().getName();
        String response = req.getParameter("response");
        
        EscalationManager.getInstance().approveRequest(requestId, approver, response);
        
        rsp.sendRedirect(".");
    }
    
    /**
     * Handle escalation rejection
     */
    public void doRejectEscalation(StaplerRequest req, StaplerResponse rsp) 
            throws ServletException, IOException {
        String requestId = req.getParameter("requestId");
        String approver = Jenkins.getAuthentication2().getName();
        String response = req.getParameter("response");
        
        EscalationManager.getInstance().rejectRequest(requestId, approver, response);
        
        rsp.sendRedirect(".");
    }
    
    /**
     * Queue statistics data class
     */
    public static class QueueStatistics {
        private final int queueSize;
        private final int totalExecutors;
        private final int busyExecutors;
        private final int idleExecutors;
        
        public QueueStatistics(int queueSize, int totalExecutors, int busyExecutors, int idleExecutors) {
            this.queueSize = queueSize;
            this.totalExecutors = totalExecutors;
            this.busyExecutors = busyExecutors;
            this.idleExecutors = idleExecutors;
        }
        
        public int getQueueSize() {
            return queueSize;
        }
        
        public int getTotalExecutors() {
            return totalExecutors;
        }
        
        public int getBusyExecutors() {
            return busyExecutors;
        }
        
        public int getIdleExecutors() {
            return idleExecutors;
        }
        
        public double getCapacityUtilization() {
            return totalExecutors > 0 ? (double) busyExecutors / totalExecutors : 0;
        }
    }
}
