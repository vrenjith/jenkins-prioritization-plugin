package io.jenkins.plugins.prioritization.utils;

import hudson.model.Queue;
import hudson.model.Job;
import hudson.plugins.git.GitSCM;
import hudson.plugins.git.BranchSpec;
import hudson.scm.SCM;
import io.jenkins.plugins.prioritization.model.BuildContext;
import io.jenkins.plugins.prioritization.properties.PriorityJobProperty;
import org.jenkinsci.plugins.workflow.job.WorkflowJob;

import java.util.List;
import java.util.logging.Logger;

/**
 * Extracts build context (repository, branch, team) from queue items
 */
public class BuildContextExtractor {
    private static final Logger LOGGER = Logger.getLogger(BuildContextExtractor.class.getName());
    
    /**
     * Extract build context from a queue item
     */
    public BuildContext extract(Queue.Item item) {
        if (!(item.task instanceof Job)) {
            return null;
        }
        
        Job<?, ?> job = (Job<?, ?>) item.task;
        
        String repository = extractRepository(job);
        String branch = extractBranch(job);
        String team = extractTeam(job);
        
        if (repository == null) {
            return null;
        }
        
        return new BuildContext(repository, branch != null ? branch : "unknown", team);
    }
    
    /**
     * Extract repository name from SCM configuration
     */
    private String extractRepository(Job<?, ?> job) {
        if (job instanceof WorkflowJob) {
            WorkflowJob wfJob = (WorkflowJob) job;
            
            // Try to get from SCM
            SCM scm = wfJob.getTypicalSCM();
            if (scm instanceof GitSCM) {
                GitSCM gitSCM = (GitSCM) scm;
                if (!gitSCM.getUserRemoteConfigs().isEmpty()) {
                    String url = gitSCM.getUserRemoteConfigs().get(0).getUrl();
                    return extractRepoFromUrl(url);
                }
            }
        }
        
        // Fallback to job name
        return job.getFullName();
    }
    
    /**
     * Extract branch name from SCM configuration
     */
    private String extractBranch(Job<?, ?> job) {
        if (job instanceof WorkflowJob) {
            WorkflowJob wfJob = (WorkflowJob) job;
            
            SCM scm = wfJob.getTypicalSCM();
            if (scm instanceof GitSCM) {
                GitSCM gitSCM = (GitSCM) scm;
                List<BranchSpec> branches = gitSCM.getBranches();
                if (!branches.isEmpty()) {
                    return branches.get(0).getName();
                }
            }
        }
        
        return "main"; // Default
    }
    
    /**
     * Extract team name from job property
     */
    private String extractTeam(Job<?, ?> job) {
        PriorityJobProperty property = job.getProperty(PriorityJobProperty.class);
        if (property != null && property.getTeam() != null) {
            return property.getTeam();
        }
        
        return "default";
    }
    
    /**
     * Extract repository name from Git URL
     */
    private String extractRepoFromUrl(String url) {
        if (url == null) {
            return null;
        }
        
        // Handle various Git URL formats
        // https://github.com/user/repo.git
        // git@github.com:user/repo.git
        
        String repo = url;
        
        // Remove .git suffix
        if (repo.endsWith(".git")) {
            repo = repo.substring(0, repo.length() - 4);
        }
        
        // Extract last two parts (org/repo)
        String[] parts = repo.split("[:/]");
        if (parts.length >= 2) {
            return parts[parts.length - 2] + "/" + parts[parts.length - 1];
        }
        
        return repo;
    }
}
