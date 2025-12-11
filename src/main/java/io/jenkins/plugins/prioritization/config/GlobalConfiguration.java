package io.jenkins.plugins.prioritization.config;

import hudson.Extension;
import hudson.model.Descriptor;
import jenkins.model.GlobalConfiguration;
import net.sf.json.JSONObject;
import org.kohsuke.stapler.DataBoundSetter;
import org.kohsuke.stapler.StaplerRequest;

import edu.umd.cs.findbugs.annotations.NonNull;

/**
 * Global configuration for the Job Prioritization Plugin
 */
@Extension
public class GlobalConfiguration extends jenkins.model.GlobalConfiguration {
    
    private boolean enablePriorityQueues = true;
    private boolean enableMetrics = true;
    private boolean enableConcurrencyLimits = true;
    private boolean enableTokenBuckets = true;
    private boolean enableCodeAnalysis = true;
    private boolean enableAuditLogging = true;
    
    private int maxConcurrentBuildsPerRepo = 3;
    private int maxConcurrentBuildsPerBranch = 1;
    private int reservedSlotsForP0 = 2;
    
    private int tokensPerTeamPerHour = 50;
    private int tokensPerRepoPerHour = 20;
    
    private double capacitySaturationThreshold = 0.85;
    private int shortJobThresholdSeconds = 300; // 5 minutes
    
    public GlobalConfiguration() {
        load();
    }
    
    @NonNull
    public static GlobalConfiguration get() {
        GlobalConfiguration config = GlobalConfiguration.all().get(GlobalConfiguration.class);
        if (config == null) {
            throw new IllegalStateException("GlobalConfiguration not found");
        }
        return config;
    }
    
    @Override
    public boolean configure(StaplerRequest req, JSONObject json) throws Descriptor.FormException {
        req.bindJSON(this, json);
        save();
        return true;
    }
    
    // Getters and setters
    
    public boolean isEnablePriorityQueues() {
        return enablePriorityQueues;
    }
    
    @DataBoundSetter
    public void setEnablePriorityQueues(boolean enablePriorityQueues) {
        this.enablePriorityQueues = enablePriorityQueues;
    }
    
    public boolean isEnableMetrics() {
        return enableMetrics;
    }
    
    @DataBoundSetter
    public void setEnableMetrics(boolean enableMetrics) {
        this.enableMetrics = enableMetrics;
    }
    
    public boolean isEnableConcurrencyLimits() {
        return enableConcurrencyLimits;
    }
    
    @DataBoundSetter
    public void setEnableConcurrencyLimits(boolean enableConcurrencyLimits) {
        this.enableConcurrencyLimits = enableConcurrencyLimits;
    }
    
    public boolean isEnableTokenBuckets() {
        return enableTokenBuckets;
    }
    
    @DataBoundSetter
    public void setEnableTokenBuckets(boolean enableTokenBuckets) {
        this.enableTokenBuckets = enableTokenBuckets;
    }
    
    public boolean isEnableCodeAnalysis() {
        return enableCodeAnalysis;
    }
    
    @DataBoundSetter
    public void setEnableCodeAnalysis(boolean enableCodeAnalysis) {
        this.enableCodeAnalysis = enableCodeAnalysis;
    }
    
    public boolean isEnableAuditLogging() {
        return enableAuditLogging;
    }
    
    @DataBoundSetter
    public void setEnableAuditLogging(boolean enableAuditLogging) {
        this.enableAuditLogging = enableAuditLogging;
    }
    
    public int getMaxConcurrentBuildsPerRepo() {
        return maxConcurrentBuildsPerRepo;
    }
    
    @DataBoundSetter
    public void setMaxConcurrentBuildsPerRepo(int maxConcurrentBuildsPerRepo) {
        this.maxConcurrentBuildsPerRepo = maxConcurrentBuildsPerRepo;
    }
    
    public int getMaxConcurrentBuildsPerBranch() {
        return maxConcurrentBuildsPerBranch;
    }
    
    @DataBoundSetter
    public void setMaxConcurrentBuildsPerBranch(int maxConcurrentBuildsPerBranch) {
        this.maxConcurrentBuildsPerBranch = maxConcurrentBuildsPerBranch;
    }
    
    public int getReservedSlotsForP0() {
        return reservedSlotsForP0;
    }
    
    @DataBoundSetter
    public void setReservedSlotsForP0(int reservedSlotsForP0) {
        this.reservedSlotsForP0 = reservedSlotsForP0;
    }
    
    public int getTokensPerTeamPerHour() {
        return tokensPerTeamPerHour;
    }
    
    @DataBoundSetter
    public void setTokensPerTeamPerHour(int tokensPerTeamPerHour) {
        this.tokensPerTeamPerHour = tokensPerTeamPerHour;
    }
    
    public int getTokensPerRepoPerHour() {
        return tokensPerRepoPerHour;
    }
    
    @DataBoundSetter
    public void setTokensPerRepoPerHour(int tokensPerRepoPerHour) {
        this.tokensPerRepoPerHour = tokensPerRepoPerHour;
    }
    
    public double getCapacitySaturationThreshold() {
        return capacitySaturationThreshold;
    }
    
    @DataBoundSetter
    public void setCapacitySaturationThreshold(double capacitySaturationThreshold) {
        this.capacitySaturationThreshold = capacitySaturationThreshold;
    }
    
    public int getShortJobThresholdSeconds() {
        return shortJobThresholdSeconds;
    }
    
    @DataBoundSetter
    public void setShortJobThresholdSeconds(int shortJobThresholdSeconds) {
        this.shortJobThresholdSeconds = shortJobThresholdSeconds;
    }
}
