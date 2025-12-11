package io.jenkins.plugins.prioritization.properties;

import hudson.Extension;
import hudson.model.Job;
import hudson.model.JobProperty;
import hudson.model.JobPropertyDescriptor;
import io.jenkins.plugins.prioritization.model.JobPriority;
import org.kohsuke.stapler.DataBoundConstructor;
import org.kohsuke.stapler.DataBoundSetter;

/**
 * Job property to define priority for a job
 */
public class PriorityJobProperty extends JobProperty<Job<?, ?>> {
    
    private JobPriority priority;
    private String team;
    private boolean allowEscalation;
    
    @DataBoundConstructor
    public PriorityJobProperty() {
        this.priority = JobPriority.P2_NORMAL;
        this.allowEscalation = false;
    }
    
    public JobPriority getPriority() {
        return priority;
    }
    
    @DataBoundSetter
    public void setPriority(JobPriority priority) {
        this.priority = priority;
    }
    
    public String getTeam() {
        return team;
    }
    
    @DataBoundSetter
    public void setTeam(String team) {
        this.team = team;
    }
    
    public boolean isAllowEscalation() {
        return allowEscalation;
    }
    
    @DataBoundSetter
    public void setAllowEscalation(boolean allowEscalation) {
        this.allowEscalation = allowEscalation;
    }
    
    @Extension
    public static class DescriptorImpl extends JobPropertyDescriptor {
        @Override
        public String getDisplayName() {
            return "Job Priority Configuration";
        }
    }
}
