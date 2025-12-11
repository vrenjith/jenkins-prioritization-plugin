package io.jenkins.plugins.prioritization.escalation;

import org.junit.Test;
import static org.junit.Assert.*;

/**
 * Tests for EscalationManager
 */
public class EscalationManagerTest {
    
    @Test
    public void testSubmitEscalationRequest() {
        EscalationManager manager = EscalationManager.getInstance();
        
        EscalationRequest request = manager.submitRequest(
            "test-job",
            "user1",
            EscalationRequest.EscalationLevel.MANAGER,
            "Production issue"
        );
        
        assertNotNull(request);
        assertEquals("test-job", request.getJobName());
        assertEquals("user1", request.getRequestedBy());
        assertTrue(request.isPending());
    }
    
    @Test
    public void testApproveEscalation() {
        EscalationManager manager = EscalationManager.getInstance();
        
        EscalationRequest request = manager.submitRequest(
            "test-job",
            "user1",
            EscalationRequest.EscalationLevel.DIRECTOR,
            "Critical fix needed"
        );
        
        boolean approved = manager.approveRequest(
            request.getId(),
            "manager1",
            "Approved for production fix"
        );
        
        assertTrue(approved);
        assertTrue(request.isApproved());
        assertEquals("manager1", request.getApprover());
    }
    
    @Test
    public void testRejectEscalation() {
        EscalationManager manager = EscalationManager.getInstance();
        
        EscalationRequest request = manager.submitRequest(
            "test-job",
            "user1",
            EscalationRequest.EscalationLevel.CTO,
            "Need urgent deployment"
        );
        
        boolean rejected = manager.rejectRequest(
            request.getId(),
            "cto",
            "Not urgent enough"
        );
        
        assertTrue(rejected);
        assertEquals(EscalationRequest.EscalationStatus.REJECTED, request.getStatus());
    }
}
