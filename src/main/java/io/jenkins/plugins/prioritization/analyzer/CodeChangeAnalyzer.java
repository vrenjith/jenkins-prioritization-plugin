package io.jenkins.plugins.prioritization.analyzer;

import hudson.model.Queue;
import hudson.model.Job;
import hudson.plugins.git.GitSCM;
import hudson.scm.SCM;
import io.jenkins.plugins.prioritization.model.JobPriority;
import org.jenkinsci.plugins.workflow.job.WorkflowJob;

import java.util.logging.Logger;
import java.util.regex.Pattern;

/**
 * Analyzes code changes to determine if they are documentation-heavy
 * and should be deprioritized
 */
public class CodeChangeAnalyzer {
    private static final Logger LOGGER = Logger.getLogger(CodeChangeAnalyzer.class.getName());
    
    // Patterns for documentation files
    private static final Pattern DOC_FILE_PATTERN = Pattern.compile(
        ".*\\.(md|txt|rst|adoc|html|pdf|doc|docx)$",
        Pattern.CASE_INSENSITIVE
    );
    
    // Patterns for code files
    private static final Pattern CODE_FILE_PATTERN = Pattern.compile(
        ".*\\.(java|py|js|ts|go|cpp|c|h|cs|rb|php|scala|kt)$",
        Pattern.CASE_INSENSITIVE
    );
    
    // Patterns for test files
    private static final Pattern TEST_FILE_PATTERN = Pattern.compile(
        ".*(test|spec|Tests?)\\.(java|py|js|ts|go|cpp|cs|rb|php)$",
        Pattern.CASE_INSENSITIVE
    );
    
    // Patterns for configuration files
    private static final Pattern CONFIG_FILE_PATTERN = Pattern.compile(
        ".*\\.(json|yaml|yml|xml|properties|conf|cfg|ini|toml)$",
        Pattern.CASE_INSENSITIVE
    );
    
    /**
     * Analyze the code changes and determine if priority should be adjusted
     */
    public ChangeAnalysisResult analyze(Queue.Item item) {
        if (!(item.task instanceof Job)) {
            return new ChangeAnalysisResult(ChangeType.UNKNOWN, 1.0, false);
        }
        
        Job<?, ?> job = (Job<?, ?>) item.task;
        
        // In a real implementation, this would:
        // 1. Get the actual changeset from the SCM
        // 2. Analyze the files changed
        // 3. Calculate code vs documentation ratio
        // 4. Determine if priority should be adjusted
        
        // For now, return a placeholder
        return new ChangeAnalysisResult(ChangeType.MIXED, 0.5, false);
    }
    
    /**
     * Analyze a specific file to determine its type
     */
    public FileType classifyFile(String filename) {
        if (DOC_FILE_PATTERN.matcher(filename).matches()) {
            return FileType.DOCUMENTATION;
        } else if (TEST_FILE_PATTERN.matcher(filename).matches()) {
            return FileType.TEST;
        } else if (CODE_FILE_PATTERN.matcher(filename).matches()) {
            return FileType.CODE;
        } else if (CONFIG_FILE_PATTERN.matcher(filename).matches()) {
            return FileType.CONFIGURATION;
        } else {
            return FileType.OTHER;
        }
    }
    
    /**
     * Calculate the recommended priority adjustment based on change analysis
     */
    public int calculatePriorityAdjustment(ChangeAnalysisResult result, int basePriority) {
        if (!result.shouldAdjustPriority()) {
            return basePriority;
        }
        
        switch (result.getChangeType()) {
            case DOCUMENTATION_ONLY:
                // Documentation-only changes get lower priority
                return (int) (basePriority * 0.5);
                
            case DOCUMENTATION_HEAVY:
                // Documentation-heavy (>70% docs) gets reduced priority
                return (int) (basePriority * 0.7);
                
            case CODE_ONLY:
            case CODE_HEAVY:
                // Code changes maintain or increase priority
                return basePriority;
                
            case TEST_ONLY:
                // Test-only changes get slightly lower priority
                return (int) (basePriority * 0.8);
                
            case CONFIGURATION_ONLY:
                // Config changes maintain priority (could be critical)
                return basePriority;
                
            default:
                return basePriority;
        }
    }
    
    /**
     * Type of changes in the commit
     */
    public enum ChangeType {
        DOCUMENTATION_ONLY,
        DOCUMENTATION_HEAVY,
        CODE_ONLY,
        CODE_HEAVY,
        TEST_ONLY,
        CONFIGURATION_ONLY,
        MIXED,
        UNKNOWN
    }
    
    /**
     * Type of file
     */
    public enum FileType {
        CODE,
        DOCUMENTATION,
        TEST,
        CONFIGURATION,
        OTHER
    }
    
    /**
     * Result of change analysis
     */
    public static class ChangeAnalysisResult {
        private final ChangeType changeType;
        private final double codeToDocRatio;
        private final boolean shouldAdjustPriority;
        
        public ChangeAnalysisResult(ChangeType changeType, double codeToDocRatio, boolean shouldAdjustPriority) {
            this.changeType = changeType;
            this.codeToDocRatio = codeToDocRatio;
            this.shouldAdjustPriority = shouldAdjustPriority;
        }
        
        public ChangeType getChangeType() {
            return changeType;
        }
        
        public double getCodeToDocRatio() {
            return codeToDocRatio;
        }
        
        public boolean shouldAdjustPriority() {
            return shouldAdjustPriority;
        }
    }
}
