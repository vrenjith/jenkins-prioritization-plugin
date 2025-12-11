package io.jenkins.plugins.prioritization.model;

import java.util.Objects;

/**
 * Build context containing repository and branch information
 */
public class BuildContext {
    private final String repository;
    private final String branch;
    private final String team;
    
    public BuildContext(String repository, String branch, String team) {
        this.repository = repository;
        this.branch = branch;
        this.team = team;
    }
    
    public String getRepository() {
        return repository;
    }
    
    public String getBranch() {
        return branch;
    }
    
    public String getTeam() {
        return team;
    }
    
    public String getKey() {
        return repository + "/" + branch;
    }
    
    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        BuildContext that = (BuildContext) o;
        return Objects.equals(repository, that.repository) &&
               Objects.equals(branch, that.branch) &&
               Objects.equals(team, that.team);
    }
    
    @Override
    public int hashCode() {
        return Objects.hash(repository, branch, team);
    }
}
