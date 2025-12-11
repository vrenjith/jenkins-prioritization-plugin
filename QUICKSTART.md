# Quick Start Guide

Get the Job Prioritization Plugin up and running in 10 minutes.

## Prerequisites

- Jenkins 2.401.3 or later
- Java 11 or later
- Maven 3.8+ (for building from source)

## Installation

### Option 1: Build from Source

```bash
# Clone the repository
git clone https://github.com/vrenjith/jenkins-prioritization-plugin.git
cd jenkins-prioritization-plugin

# Build the plugin
mvn clean package

# The plugin file will be at: target/job-prioritization.hpi
```

### Option 2: Download Release

Download the latest `.hpi` file from [Releases](https://github.com/vrenjith/jenkins-prioritization-plugin/releases)

## Install in Jenkins

1. Go to **Jenkins** → **Manage Jenkins** → **Manage Plugins**
2. Click **Advanced** tab
3. Under "Upload Plugin", choose the `.hpi` file
4. Click **Upload**
5. Restart Jenkins when prompted

## Basic Configuration (5 minutes)

### Step 1: Configure Global Settings

1. Navigate to **Manage Jenkins** → **Configure System**
2. Find **Job Prioritization Configuration** section
3. Enable features (recommended defaults):
   ```
   ✅ Enable Priority Queues
   ✅ Enable Metrics Collection
   ✅ Enable Concurrency Limits
   ✅ Enable Token Bucket Rate Limiting
   ✅ Enable Audit Logging
   ```
4. Set limits:
   ```
   Max Concurrent Builds per Repository: 3
   Max Concurrent Builds per Branch: 1
   Reserved Slots for P0 Jobs: 2
   Tokens per Team per Hour: 50
   Tokens per Repository per Hour: 20
   ```
5. Click **Save**

### Step 2: Configure a Test Job

1. Open any existing job or create a new Freestyle project
2. Scroll to **Job Properties** section
3. Check **Job Priority Configuration**
4. Set:
   ```
   Priority: P2 - Normal (Regular builds)
   Team: test-team
   Allow Escalation: ✓
   ```
5. **Save** the job

### Step 3: Test the Configuration

1. Queue multiple builds of your test job
2. Observe the prioritization in action
3. Check **Job Prioritization Dashboard** for metrics

## Pipeline Usage

Add this to your `Jenkinsfile`:

```groovy
properties([
    jobPriority(
        priority: 'P2_NORMAL',
        team: 'your-team-name',
        allowEscalation: true
    )
])

pipeline {
    agent any
    
    stages {
        stage('Build') {
            steps {
                echo 'Building with priority ${env.JOB_PRIORITY}'
                // Your build steps
            }
        }
    }
}
```

## Verify Installation

### 1. Check Dashboard

Navigate to: `http://your-jenkins/prioritization-dashboard`

You should see:
- Queue statistics
- Recent audit entries
- (If any) Pending escalations

### 2. Check Metrics

Visit: `http://your-jenkins/prometheus`

Look for metrics starting with `jenkins_prioritization_*`

### 3. Test Priority Sorting

1. Create 3 jobs with different priorities:
   - Job A: P1 (High)
   - Job B: P2 (Normal)  
   - Job C: P3 (Low)

2. Queue all three simultaneously

3. Observe execution order: A → B → C

## Common Use Cases

### Use Case 1: Limit Team Build Frequency

```
Problem: Team pushing too many builds to Jenkins
Solution: Set tokens per team per hour to 30

Result: Team gets 30 builds/hour, encourages local testing
```

### Use Case 2: Prevent Repository Monopolization

```
Problem: One repo consuming all executors
Solution: Set max concurrent builds per repo to 2

Result: Other repos can run even when popular repo has queue
```

### Use Case 3: Emergency Production Fix

```
Problem: Need to deploy hotfix immediately
Solution: Request P0 escalation via dashboard

Steps:
1. Go to Prioritization Dashboard
2. Submit escalation request
3. Manager approves
4. Build jumps to front of queue with reserved slot
```

## Testing Priority Features

### Test 1: Priority Order

```bash
# Queue jobs in reverse priority order
curl -X POST http://jenkins/job/p3-job/build
curl -X POST http://jenkins/job/p2-job/build
curl -X POST http://jenkins/job/p1-job/build

# Expected execution order: p1 → p2 → p3
```

### Test 2: Rate Limiting

```bash
# Trigger 25 builds rapidly (assuming 20 token limit)
for i in {1..25}; do
  curl -X POST http://jenkins/job/test-job/build
done

# Expected: First 20 succeed, last 5 blocked
# Check dashboard for rate limit rejections
```

### Test 3: Concurrency Limits

```bash
# Start 5 builds for same repo (assuming limit of 3)
for i in {1..5}; do
  curl -X POST http://jenkins/job/repo-a-job/build &
done

# Expected: 3 running, 2 queued
```

## Monitoring

### Grafana Dashboard (Optional)

If you have Grafana, import this dashboard:

```json
{
  "dashboard": {
    "title": "Jenkins Prioritization",
    "panels": [
      {
        "title": "Queue Depth by Priority",
        "targets": [{
          "expr": "jenkins_prioritization_queue_depth"
        }]
      },
      {
        "title": "Capacity Saturation",
        "targets": [{
          "expr": "jenkins_prioritization_capacity_saturation"
        }]
      }
    ]
  }
}
```

### Alert Rules

Add to Prometheus `alerts.yml`:

```yaml
groups:
  - name: jenkins
    rules:
      - alert: JenkinsCapacityHigh
        expr: jenkins_prioritization_capacity_saturation > 0.9
        for: 10m
        annotations:
          summary: "Jenkins is at {{ $value }}% capacity"
```

## Troubleshooting

### Issue: Plugin not appearing in Jenkins

**Solution**: Check Jenkins logs for errors
```bash
tail -f /var/log/jenkins/jenkins.log | grep -i prioritization
```

### Issue: Jobs not being prioritized

**Checklist**:
- [ ] Is "Enable Priority Queues" checked in global config?
- [ ] Does the job have Priority configuration?
- [ ] Are there enough executors for difference to be visible?

### Issue: Metrics not appearing

**Solution**: 
1. Verify "Enable Metrics" is checked
2. Restart Jenkins
3. Check `/prometheus` endpoint

## Next Steps

1. **Read Full Documentation**: Check [README.md](README.md) for all features
2. **Configure Your Teams**: Set up team-specific token limits
3. **Set Up Monitoring**: Integrate with Prometheus & Grafana
4. **Configure Escalations**: Define approval roles
5. **Review Audit Logs**: Check `prioritization-audit-logs/` directory

## Getting Help

- **Documentation**: [README.md](README.md)
- **Configuration**: [CONFIGURATION.md](CONFIGURATION.md)
- **Issues**: [GitHub Issues](https://github.com/vrenjith/jenkins-prioritization-plugin/issues)

## Sample Jenkinsfile with All Features

```groovy
@Library('shared-library') _

properties([
    jobPriority(
        priority: env.BRANCH_NAME == 'main' ? 'P2_NORMAL' : 'P3_LOW',
        team: 'platform-team',
        allowEscalation: true
    )
])

pipeline {
    agent {
        label 'docker'
    }
    
    environment {
        PRIORITY = getPriority()
    }
    
    stages {
        stage('Build') {
            steps {
                echo "Building with priority: ${PRIORITY}"
                sh './build.sh'
            }
        }
        
        stage('Test') {
            steps {
                sh './test.sh'
            }
        }
        
        stage('Deploy') {
            when {
                branch 'main'
            }
            steps {
                // Automatically gets higher priority for main branch
                sh './deploy.sh'
            }
        }
    }
    
    post {
        failure {
            // On failure, future builds might get lower priority
            // automatically via AI recommendations
            echo "Build failed - AI may suggest lower priority for debugging"
        }
    }
}
```

---

**Congratulations!** Your Jenkins instance now has intelligent job prioritization. 🎉
