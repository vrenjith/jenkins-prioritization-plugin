# Architecture Diagrams

## System Architecture

```
┌─────────────────────────────────────────────────────────────────┐
│                         Jenkins Core                            │
│                                                                 │
│  ┌──────────────┐      ┌──────────────┐      ┌──────────────┐ │
│  │   Projects   │      │  Build Queue │      │  Executors   │ │
│  │              │─────▶│              │─────▶│              │ │
│  └──────────────┘      └──────┬───────┘      └──────────────┘ │
│                               │                                │
└───────────────────────────────┼────────────────────────────────┘
                                │
                                ▼
┌─────────────────────────────────────────────────────────────────┐
│               Job Prioritization Plugin                         │
│                                                                 │
│  ┌──────────────────────────────────────────────────────────┐  │
│  │                   Queue Processing                        │  │
│  │  ┌────────────────────────────────────────────────────┐  │  │
│  │  │ 1. PriorityQueueSorter                             │  │  │
│  │  │    • Extract job properties                        │  │  │
│  │  │    • Calculate effective priority                  │  │  │
│  │  │    • Apply code change analysis                    │  │  │
│  │  │    • Consider build history                        │  │  │
│  │  │    • Apply aging factor                            │  │  │
│  │  │    • Sort queue items                              │  │  │
│  │  └────────────────────────────────────────────────────┘  │  │
│  └──────────────────────────────────────────────────────────┘  │
│                                                                 │
│  ┌──────────────────────────────────────────────────────────┐  │
│  │              QueueTaskDispatchers                         │  │
│  │  ┌──────────────────────┐  ┌──────────────────────┐     │  │
│  │  │ ConcurrencyLimiter   │  │ RateLimitDispatcher  │     │  │
│  │  │                      │  │                      │     │  │
│  │  │ • Check repo limit   │  │ • Check team tokens  │     │  │
│  │  │ • Check branch limit │  │ • Check repo tokens  │     │  │
│  │  │ • Block if exceeded  │  │ • Consume tokens     │     │  │
│  │  │                      │  │ • Block if depleted  │     │  │
│  │  └──────────────────────┘  └──────────────────────┘     │  │
│  └──────────────────────────────────────────────────────────┘  │
│                                                                 │
│  ┌──────────────────────────────────────────────────────────┐  │
│  │                  Supporting Services                      │  │
│  │                                                           │  │
│  │  ┌───────────────┐  ┌────────────────┐  ┌────────────┐  │  │
│  │  │ MetricsCollector│ │ AuditLogger    │  │ Escalation │  │  │
│  │  │               │  │                │  │ Manager    │  │  │
│  │  │ • Queue depth │  │ • Event logging│  │ • Requests │  │  │
│  │  │ • Build time  │  │ • JSON files   │  │ • Approval │  │  │
│  │  │ • Capacity    │  │ • Search       │  │ • Workflow │  │  │
│  │  │ • Prometheus  │  │                │  │            │  │  │
│  │  └───────────────┘  └────────────────┘  └────────────┘  │  │
│  │                                                           │  │
│  │  ┌───────────────┐  ┌────────────────┐  ┌────────────┐  │  │
│  │  │ CodeChange    │  │ AI Engine      │  │ Token      │  │  │
│  │  │ Analyzer      │  │                │  │ Bucket     │  │  │
│  │  │               │  │ • Heuristics   │  │ Manager    │  │  │
│  │  │ • File types  │  │ • Patterns     │  │            │  │  │
│  │  │ • Doc ratio   │  │ • Recommend    │  │ • Refill   │  │  │
│  │  │ • Adjust pri  │  │ • Confidence   │  │ • Track    │  │  │
│  │  └───────────────┘  └────────────────┘  └────────────┘  │  │
│  └──────────────────────────────────────────────────────────┘  │
│                                                                 │
│  ┌──────────────────────────────────────────────────────────┐  │
│  │                      User Interface                       │  │
│  │  ┌──────────────────────────────────────────────────┐    │  │
│  │  │ PrioritizationDashboard                          │    │  │
│  │  │                                                  │    │  │
│  │  │ • Queue statistics                               │    │  │
│  │  │ • Pending escalations                            │    │  │
│  │  │ • Audit log viewer                               │    │  │
│  │  │ • Token bucket status                            │    │  │
│  │  │ • Approve/Reject escalations                     │    │  │
│  │  └──────────────────────────────────────────────────┘    │  │
│  └──────────────────────────────────────────────────────────┘  │
└─────────────────────────────────────────────────────────────────┘
                                │
                                ▼
                    ┌───────────────────────┐
                    │   External Systems    │
                    │                       │
                    │ • Prometheus          │
                    │ • Grafana             │
                    │ • Alert Manager       │
                    └───────────────────────┘
```

## Queue Processing Flow

```
Job Triggered
     │
     ▼
┌─────────────────┐
│ Add to Queue    │
└────────┬────────┘
         │
         ▼
┌──────────────────────────────┐
│ Extract Build Context        │
│ • Repository                 │
│ • Branch                     │
│ • Team                       │
└────────┬─────────────────────┘
         │
         ▼
┌──────────────────────────────┐
│ Calculate Priority           │
│ • Base priority (P0-P4)      │
│ • Code change analysis       │
│ • Build history              │
│ • Aging factor               │
└────────┬─────────────────────┘
         │
         ▼
┌──────────────────────────────┐
│ Check Rate Limits            │
│ • Team token available?      │
│ • Repo token available?      │
└────────┬─────────────────────┘
         │
         ├─No──▶ BLOCKED (Rate Limit)
         │
         Yes
         │
         ▼
┌──────────────────────────────┐
│ Check Concurrency Limits     │
│ • Repo builds < limit?       │
│ • Branch builds < limit?     │
└────────┬─────────────────────┘
         │
         ├─No──▶ BLOCKED (Concurrency)
         │
         Yes
         │
         ▼
┌──────────────────────────────┐
│ Sort Queue by Priority       │
│ • Higher priority first      │
│ • Shorter jobs first         │
│ • Older items first          │
└────────┬─────────────────────┘
         │
         ▼
┌──────────────────────────────┐
│ Wait for Executor            │
└────────┬─────────────────────┘
         │
         ▼
┌──────────────────────────────┐
│ Build Starts                 │
│ • Update metrics             │
│ • Log audit entry            │
│ • Track concurrency          │
└────────┬─────────────────────┘
         │
         ▼
┌──────────────────────────────┐
│ Build Completes              │
│ • Record duration            │
│ • Release concurrency slot   │
│ • Log result                 │
│ • Update metrics             │
└──────────────────────────────┘
```

## Escalation Workflow

```
User Needs Higher Priority
         │
         ▼
┌──────────────────────────────┐
│ Submit Escalation Request    │
│ • Job name                   │
│ • Level (Manager/Dir/CTO)    │
│ • Justification              │
└────────┬─────────────────────┘
         │
         ▼
┌──────────────────────────────┐
│ Create EscalationRequest     │
│ Status: PENDING              │
└────────┬─────────────────────┘
         │
         ├──────────────────────────┐
         │                          │
         ▼                          ▼
┌─────────────────┐      ┌──────────────────┐
│ Notify Approver │      │ Show in Dashboard│
└─────────────────┘      └──────────────────┘
         │
         ▼
┌──────────────────────────────┐
│ Awaiting Approval            │
│ (Max 4 hours)                │
└────────┬─────────────────────┘
         │
         ├──Timeout──▶ EXPIRED
         │
         ├──Rejected──▶ REJECTED (stays at current priority)
         │
         ▼
     APPROVED
         │
         ▼
┌──────────────────────────────┐
│ Update Job Priority          │
│ • Apply new priority         │
│ • Re-sort queue              │
│ • Log audit entry            │
└────────┬─────────────────────┘
         │
         ▼
┌──────────────────────────────┐
│ Job Gets Reserved Slot       │
│ (If P0)                      │
└──────────────────────────────┘
```

## Token Bucket Flow

```
Build Request Arrives
         │
         ▼
┌──────────────────────────────┐
│ Get Team Token Bucket        │
└────────┬─────────────────────┘
         │
         ▼
    ┌────────┐
    │Tokens>0│
    └───┬────┘
        │
        ├─No──▶ REJECT (Rate Limited)
        │      │
        │      ▼
        │   Log Rejection
        │   Show Token Count
        │
        Yes
        │
        ▼
┌──────────────────────────────┐
│ Consume 1 Token              │
│ tokens--                     │
└────────┬─────────────────────┘
         │
         ▼
┌──────────────────────────────┐
│ Get Repo Token Bucket        │
└────────┬─────────────────────┘
         │
         ▼
    ┌────────┐
    │Tokens>0│
    └───┬────┘
        │
        ├─No──▶ REJECT (Rate Limited)
        │      Return Team Token
        │
        Yes
        │
        ▼
┌──────────────────────────────┐
│ Consume 1 Token              │
│ tokens--                     │
└────────┬─────────────────────┘
         │
         ▼
    PROCEED TO BUILD
         │
         ▼
  (Every minute)
┌──────────────────────────────┐
│ Refill Tokens                │
│ tokens += rate/60            │
│ (up to capacity)             │
└──────────────────────────────┘
```

## Data Flow Diagram

```
┌──────────────┐
│ Job Config   │
│ (Priority,   │
│  Team)       │
└──────┬───────┘
       │
       ▼
┌──────────────────┐     ┌─────────────────┐
│ Queue Item       │────▶│ Build Context   │
│                  │     │ Extractor       │
└──────┬───────────┘     └─────────────────┘
       │                          │
       │                          ▼
       │                 ┌─────────────────┐
       │                 │ Repository      │
       │                 │ Branch          │
       │                 │ Team            │
       │                 └────────┬────────┘
       │                          │
       ▼                          ▼
┌──────────────────┐     ┌─────────────────┐
│ Priority         │     │ Token Bucket    │
│ Calculator       │     │ Manager         │
└──────┬───────────┘     └─────────────────┘
       │                          │
       │                          ▼
       │                 ┌─────────────────┐
       │                 │ Concurrency     │
       │                 │ Limiter         │
       │                 └─────────────────┘
       │                          │
       │                          │
       └──────────┬───────────────┘
                  │
                  ▼
         ┌─────────────────┐
         │ Sorted Queue    │
         └────────┬────────┘
                  │
                  ▼
         ┌─────────────────┐
         │ Executor        │
         └────────┬────────┘
                  │
                  ├──────────────┬──────────────┐
                  │              │              │
                  ▼              ▼              ▼
         ┌─────────────┐ ┌──────────┐  ┌──────────┐
         │ Metrics     │ │ Audit    │  │ AI       │
         │ Collector   │ │ Logger   │  │ Engine   │
         └─────────────┘ └──────────┘  └──────────┘
                  │              │              │
                  │              │              │
                  └──────────┬───┴──────────────┘
                             │
                             ▼
                    ┌─────────────────┐
                    │ Dashboard       │
                    │ & Metrics       │
                    └─────────────────┘
```
