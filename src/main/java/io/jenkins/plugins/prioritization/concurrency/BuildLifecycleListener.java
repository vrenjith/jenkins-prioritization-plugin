package io.jenkins.plugins.prioritization.concurrency;

import hudson.Extension;
import hudson.model.Run;
import hudson.model.TaskListener;
import hudson.model.listeners.RunListener;
import io.jenkins.plugins.prioritization.model.BuildContext;
import io.jenkins.plugins.prioritization.utils.BuildContextExtractor;
import jenkins.model.Jenkins;

/**
 * Listener to track build lifecycle for concurrency management
 */
@Extension
public class BuildLifecycleListener extends RunListener<Run<?, ?>> {
    
    private final BuildContextExtractor contextExtractor = new BuildContextExtractor();
    
    @Override
    public void onStarted(Run<?, ?> run, TaskListener listener) {
        ConcurrencyLimiter limiter = getConcurrencyLimiter();
        if (limiter != null) {
            BuildContext context = extractContext(run);
            limiter.onBuildStarted(context);
        }
    }
    
    @Override
    public void onCompleted(Run<?, ?> run, TaskListener listener) {
        ConcurrencyLimiter limiter = getConcurrencyLimiter();
        if (limiter != null) {
            BuildContext context = extractContext(run);
            limiter.onBuildCompleted(context);
        }
    }
    
    @Override
    public void onDeleted(Run<?, ?> run) {
        ConcurrencyLimiter limiter = getConcurrencyLimiter();
        if (limiter != null) {
            BuildContext context = extractContext(run);
            limiter.onBuildCompleted(context);
        }
    }
    
    private BuildContext extractContext(Run<?, ?> run) {
        // Create a mock queue item to extract context
        // In real scenario, we'd store this during queue processing
        return new BuildContext(
            run.getParent().getFullName(),
            "unknown",
            "default"
        );
    }
    
    private ConcurrencyLimiter getConcurrencyLimiter() {
        Jenkins jenkins = Jenkins.getInstanceOrNull();
        if (jenkins != null) {
            return jenkins.getExtensionList(ConcurrencyLimiter.class).get(0);
        }
        return null;
    }
}
