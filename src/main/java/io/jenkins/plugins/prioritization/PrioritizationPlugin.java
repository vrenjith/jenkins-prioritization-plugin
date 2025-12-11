package io.jenkins.plugins.prioritization;

import hudson.Plugin;
import hudson.init.InitMilestone;
import hudson.init.Initializer;
import io.jenkins.plugins.prioritization.metrics.MetricsCollector;
import io.jenkins.plugins.prioritization.audit.AuditLogger;
import jenkins.model.Jenkins;

import java.util.logging.Logger;

/**
 * Main plugin class for Job Prioritization Plugin
 */
public class PrioritizationPlugin extends Plugin {
    private static final Logger LOGGER = Logger.getLogger(PrioritizationPlugin.class.getName());
    
    @Override
    public void start() throws Exception {
        LOGGER.info("Starting Job Prioritization Plugin");
        super.start();
    }
    
    @Initializer(after = InitMilestone.PLUGINS_STARTED)
    public static void init() {
        LOGGER.info("Initializing Job Prioritization Plugin components");
        
        // Initialize metrics collection
        MetricsCollector.getInstance().initialize();
        
        // Initialize audit logging
        AuditLogger.getInstance().initialize();
    }
    
    public static PrioritizationPlugin getInstance() {
        return Jenkins.get().getPlugin(PrioritizationPlugin.class);
    }
}
