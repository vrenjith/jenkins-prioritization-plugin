# Configuration Guide

## Initial Setup

After installing the Job Prioritization Plugin, follow these steps to configure it:

### 1. Global Configuration

Navigate to: **Manage Jenkins** → **Configure System** → **Job Prioritization Configuration**

#### Basic Settings

Enable the features you want to use:
- ✅ **Enable Priority Queues**: Core prioritization feature
- ✅ **Enable Metrics Collection**: Track performance metrics
- ✅ **Enable Concurrency Limits**: Enforce fair-share scheduling
- ✅ **Enable Token Bucket Rate Limiting**: Prevent excessive builds
- ✅ **Enable Code Change Analysis**: Auto-adjust priorities based on changes
- ✅ **Enable Audit Logging**: Complete audit trail

#### Concurrency Settings

Configure limits to ensure fair resource sharing:

```
Max Concurrent Builds per Repository: 3
  └─ Prevents any single repository from monopolizing executors

Max Concurrent Builds per Branch: 1
  └─ Ensures different branches can run in parallel

Reserved Slots for P0 Jobs: 2
  └─ Always keep slots available for critical emergencies
```

**Recommendations:**
- Small teams (<10): 2-3 concurrent builds per repo
- Medium teams (10-50): 3-5 concurrent builds per repo
- Large teams (>50): 5-10 concurrent builds per repo

#### Rate Limiting Settings

Control build frequency to encourage local testing:

```
Tokens per Team per Hour: 50
  └─ Limit total builds per team

Tokens per Repository per Hour: 20
  └─ Limit builds for specific repositories
```

**Recommendations:**
- Development teams: 50-100 tokens/hour
- Testing teams: 30-50 tokens/hour
- Production deployments: 10-20 tokens/hour

#### Capacity Management

Set thresholds for alerts and optimizations:

```
Capacity Saturation Threshold: 0.85 (85%)
  └─ Alert when executors are 85% busy

Short Job Threshold: 300 seconds (5 minutes)
  └─ Jobs under this duration get priority boost
```

### 2. Job-Level Configuration

For each job that needs prioritization:

1. Open the job configuration
2. Scroll to **Job Priority Configuration**
3. Configure:

```
Priority: P2 - Normal (Regular builds)
Team: backend-team
Allow Escalation: ✓
```

**Priority Selection Guide:**
- **P0 - Critical**: Only via escalation, production outages
- **P1 - High**: Security fixes, critical bugs
- **P2 - Normal**: Regular feature development (default)
- **P3 - Low**: Documentation, minor fixes
- **P4 - Background**: Maintenance, cleanup tasks

### 3. Pipeline Configuration

For pipeline jobs, add this to your Jenkinsfile:

```groovy
properties([
    jobPriority(
        priority: 'P2_NORMAL',
        team: 'backend-team',
        allowEscalation: true
    )
])

pipeline {
    agent any
    
    stages {
        stage('Build') {
            steps {
                // Your build steps
            }
        }
    }
}
```

### 4. Team Configuration

Create a team mapping file to organize teams:

**teams.yaml:**
```yaml
teams:
  backend-team:
    tokens_per_hour: 60
    members:
      - user1
      - user2
      - user3
    repositories:
      - backend-api
      - backend-service
      
  frontend-team:
    tokens_per_hour: 40
    members:
      - user4
      - user5
    repositories:
      - frontend-app
      - mobile-app
```

### 5. Escalation Approvers

Configure who can approve escalation requests:

**Manage Jenkins** → **Configure Global Security** → **Authorization**

Create roles:
- **escalation-manager**: Can approve Manager-level escalations
- **escalation-director**: Can approve Director-level escalations
- **escalation-cto**: Can approve CTO-level escalations

### 6. Prometheus Integration

To expose metrics:

1. Install Prometheus Plugin (if not already installed)
2. Navigate to **Manage Jenkins** → **Configure System** → **Prometheus**
3. Enable metrics collection
4. Set path to `/prometheus`

Add to your `prometheus.yml`:

```yaml
scrape_configs:
  - job_name: 'jenkins-prioritization'
    static_configs:
      - targets: ['jenkins.example.com:8080']
    metrics_path: '/prometheus'
```

### 7. Alerting Rules

Create alerts for critical conditions:

**alerting-rules.yml:**
```yaml
groups:
  - name: jenkins_prioritization
    rules:
      - alert: HighCapacitySaturation
        expr: jenkins_prioritization_capacity_saturation > 0.9
        for: 10m
        annotations:
          summary: "Jenkins capacity is critically high"
          
      - alert: HighQueueDepth
        expr: jenkins_prioritization_queue_depth > 20
        for: 5m
        annotations:
          summary: "Jenkins queue is backing up"
          
      - alert: RateLimitHit
        expr: rate(jenkins_prioritization_token_bucket_rejections_total[5m]) > 0.1
        annotations:
          summary: "Team {{ $labels.identifier }} is hitting rate limits"
```

## Advanced Configuration

### Custom Priority Rules

Create custom priority rules based on conditions:

```groovy
// In shared library
def calculatePriority(String branch, List<String> changedFiles) {
    if (branch == 'main') {
        return 'P2_NORMAL'
    } else if (changedFiles.any { it.endsWith('.md') }) {
        return 'P3_LOW'
    } else if (changedFiles.any { it.contains('security') }) {
        return 'P1_HIGH'
    }
    return 'P2_NORMAL'
}
```

### Agent Labels

Configure special agent requirements:

```groovy
pipeline {
    agent {
        label 'docker && !windows'
    }
    
    properties([
        jobPriority(
            priority: 'P2_NORMAL',
            team: 'platform-team'
        )
    ])
}
```

## Monitoring & Tuning

### Dashboard Access

Access the dashboard at:
```
https://jenkins.example.com/prioritization-dashboard
```

### Key Metrics to Monitor

1. **Queue Depth**: Should stay < 10 items
2. **Capacity Saturation**: Should stay < 85%
3. **Token Bucket Rejections**: Should be minimal
4. **Build Duration**: Track trends over time

### Tuning Recommendations

**If queue is backing up:**
- Increase executors
- Lower concurrency limits
- Increase short job threshold

**If rate limits are hit frequently:**
- Increase token limits
- Educate teams on local testing
- Review build frequency

**If capacity is underutilized:**
- Lower rate limits to encourage more builds
- Reduce concurrency restrictions
- Review priority distribution

## Troubleshooting

### Common Issues

**Issue: Jobs stuck in queue**
- Check concurrency limits
- Review rate limit status
- Check executor availability

**Issue: Wrong priority assigned**
- Review job configuration
- Check code change analysis
- Review audit log for AI recommendations

**Issue: Escalation not working**
- Verify permissions
- Check escalation request status
- Review approval workflow

## Best Practices

1. **Start Conservative**: Begin with lower limits and increase as needed
2. **Monitor Regularly**: Review dashboard daily
3. **Review Escalations**: Weekly review of escalation patterns
4. **Tune Based on Data**: Use metrics to guide adjustments
5. **Document Decisions**: Keep track of configuration changes

## Support

For questions or issues:
- GitHub: https://github.com/vrenjith/jenkins-prioritization-plugin/issues
- Documentation: https://github.com/vrenjith/jenkins-prioritization-plugin/wiki
