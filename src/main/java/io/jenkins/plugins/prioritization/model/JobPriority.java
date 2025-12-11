package io.jenkins.plugins.prioritization.model;

/**
 * Priority levels for jobs
 */
public enum JobPriority {
    P0_CRITICAL(1000, "Critical - CTO escalation"),
    P1_HIGH(500, "High - Production issues"),
    P2_NORMAL(100, "Normal - Regular builds"),
    P3_LOW(50, "Low - Doc/minor changes"),
    P4_BACKGROUND(10, "Background - Non-urgent");
    
    private final int weight;
    private final String description;
    
    JobPriority(int weight, String description) {
        this.weight = weight;
        this.description = description;
    }
    
    public int getWeight() {
        return weight;
    }
    
    public String getDescription() {
        return description;
    }
    
    public static JobPriority fromString(String priority) {
        if (priority == null) {
            return P2_NORMAL;
        }
        try {
            return JobPriority.valueOf(priority.toUpperCase());
        } catch (IllegalArgumentException e) {
            return P2_NORMAL;
        }
    }
}
