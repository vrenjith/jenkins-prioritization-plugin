package io.jenkins.plugins.prioritization.utils;

import hudson.model.Queue;
import io.jenkins.plugins.prioritization.model.JobPriority;
import org.junit.Test;
import org.mockito.Mockito;

import static org.junit.Assert.*;
import static org.mockito.Mockito.*;

/**
 * Tests for PriorityCalculator
 */
public class PriorityCalculatorTest {
    
    @Test
    public void testCalculateBasePriority() {
        PriorityCalculator calculator = new PriorityCalculator();
        Queue.Item item = mock(Queue.Item.class);
        
        int priority = calculator.calculateEffectivePriority(item);
        
        // Should return default priority for items without configuration
        assertEquals(JobPriority.P2_NORMAL.getWeight(), priority);
    }
    
    @Test
    public void testIsShortJob() {
        PriorityCalculator calculator = new PriorityCalculator();
        Queue.Item item = mock(Queue.Item.class);
        
        // Mock item should return 0 for average duration (no history)
        assertFalse(calculator.isShortJob(item));
    }
    
    @Test
    public void testGetAverageDuration() {
        PriorityCalculator calculator = new PriorityCalculator();
        Queue.Item item = mock(Queue.Item.class);
        
        long avgDuration = calculator.getAverageDuration(item);
        
        // Should return 0 for items without job history
        assertEquals(0, avgDuration);
    }
}
