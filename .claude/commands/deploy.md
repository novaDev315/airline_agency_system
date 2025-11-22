# /deploy Command

**USAGE**: `/deploy [--tier=1|2|3] [--environment=dev|staging|production] [--strategy=blue-green|rolling|canary]`

Execute systematic deployment workflow with comprehensive validation, rollback capabilities, and environment-specific optimizations.

# 🚀 Deployment Workflow (COMPREHENSIVE AUTOMATION)

**OVERVIEW**: 8-step systematic deployment process with comprehensive validation, rollback capabilities, and environment-specific optimizations. Ensures safe, reliable deployments across all environments from development to production.

## 🎯 Adaptive Tier Selection for Deployment

### **📊 Automatic Deployment Complexity Detection**

```bash
# Deployment Complexity Analysis Prompt
"Analyze deployment complexity for tier selection:

DEPLOYMENT SCOPE:
- Services to deploy: [number and names]
- Environment target: [dev/staging/production]
- Database changes: [schema migrations required]
- Infrastructure changes: [new resources needed]
- Dependencies updated: [breaking/non-breaking changes]
- Rollback complexity: [simple/complex/critical]
- User impact: [zero-downtime/maintenance-window/breaking]

TIER RECOMMENDATION:
- Tier 1 (Simple): Single service, dev/staging, no DB changes, low risk
- Tier 2 (Standard): Multiple services, staging/prod, minor DB changes, medium risk
- Tier 3 (Complex): Infrastructure changes, major DB migrations, production, high risk

OUTPUT:
RECOMMENDED TIER: [1/2/3]
DEPLOYMENT STRATEGY: [Blue-Green/Rolling/Canary/Maintenance]
ESTIMATED DOWNTIME: [zero/minimal/<5min/<30min]
ROLLBACK PLAN: [automatic/manual/complex]"
```

### **⚙️ Deployment Tier Override Prompts**

```bash
# Force Tier 1 (Simple Deployment)
"Override to Tier 1 Simple Deployment:
STEPS: Pre-check → Deploy → Verify (3 steps)
USE WHEN: Single service, dev environment, low risk
AGENTS: deployment-orchestrator → monitoring-configurator
DURATION: <15 minutes"

# Force Tier 2 (Standard Deployment)
"Override to Tier 2 Standard Deployment:
STEPS: 6-step comprehensive process
USE WHEN: Multiple services, production ready, standard risk
AGENTS: Full deployment pipeline with validation
DURATION: 30-90 minutes"

# Force Tier 3 (Complex Deployment)
"Override to Tier 3 Complex Deployment:
STEPS: Full 8-step workflow with comprehensive validation
USE WHEN: Infrastructure changes, high-risk production deployments
AGENTS: All deployment agents with full safety protocols
DURATION: >90 minutes"
```

## 📋 8-Step Deployment Workflow

### **Step 1: Pre-Deployment Analysis (deployment-orchestrator agent)**
```bash
# Use deployment-orchestrator agent to analyze deployment requirements
Task: deployment-orchestrator
Prompt: "Analyze deployment requirements and create comprehensive deployment plan. Assess: 1) Services and dependencies to deploy, 2) Environment readiness and prerequisites, 3) Database migration requirements, 4) Infrastructure changes needed, 5) Rollback strategy and checkpoints, 6) Zero-downtime deployment feasibility, 7) Risk assessment and mitigation"
```

**Expected Output:**
- Detailed deployment phases with timing estimates
- Infrastructure requirements and capacity planning
- Database migration strategy and validation
- Risk assessment with mitigation strategies
- Rollback plan with automated triggers
- Environment-specific deployment configuration

### **Step 2: Security Pre-Deployment Audit (security-auditor agent)**
```bash
# Use security-auditor agent for pre-deployment security validation
Task: security-auditor
Prompt: "Conduct pre-deployment security audit of all components. Analyze: 1) Container image security scanning, 2) Configuration security validation, 3) Network security configuration, 4) Access control and authentication, 5) Secrets management validation, 6) Compliance requirements check, 7) Security policy adherence"
```

**Expected Output:**
- Container security scan results (no critical vulnerabilities)
- Configuration security validation report
- Network security assessment
- Access control verification
- Secrets management compliance
- Security policy adherence confirmation

### **Step 3: Infrastructure Preparation (deployment-orchestrator agent)**
```bash
# Use deployment-orchestrator agent for infrastructure setup
Task: deployment-orchestrator
Prompt: "Prepare deployment infrastructure and validate readiness. Execute: 1) Infrastructure provisioning and validation, 2) Load balancer and networking configuration, 3) Database preparation and migration testing, 4) Service discovery and configuration setup, 5) Monitoring and logging infrastructure, 6) Backup creation and validation, 7) Deployment environment validation"
```

**Expected Output:**
- Infrastructure provisioning confirmation
- Network and load balancer readiness
- Database migration validation in staging
- Service configuration deployment
- Monitoring infrastructure setup
- Backup creation and verification

### **Step 4: Service Deployment Execution (deployment-orchestrator agent)**
```bash
# Use deployment-orchestrator agent for service deployment
Task: deployment-orchestrator
Prompt: "Execute service deployment with comprehensive validation. Deploy: 1) Database migrations with rollback capability, 2) Service containers with health checks, 3) Configuration updates with validation, 4) Load balancer configuration updates, 5) Service discovery registration, 6) Inter-service communication validation, 7) Deployment verification checkpoints"
```

**Expected Output:**
- Database migration execution results
- Service deployment status with health checks
- Configuration deployment verification
- Load balancer and routing updates
- Service mesh and discovery validation
- Deployment checkpoint confirmations

### **Step 5: Health Validation (monitoring-configurator agent)**
```bash
# Use monitoring-configurator agent for comprehensive health validation
Task: monitoring-configurator
Prompt: "Validate deployment health and establish monitoring. Monitor: 1) Service health checks and readiness probes, 2) Database connectivity and performance, 3) Inter-service communication validation, 4) Load balancer health and routing, 5) Application performance metrics, 6) Error rate and latency monitoring, 7) System resource utilization"
```

**Expected Output:**
- Service health check status (all green)
- Database performance validation
- Inter-service communication verification
- Load balancer health confirmation
- Application performance baseline
- Monitoring dashboard setup
- Alert configuration validation

### **Step 6: Performance Validation (performance-optimizer agent)**
```bash
# Use performance-optimizer agent for performance testing
Task: performance-optimizer
Prompt: "Validate deployment performance and optimize if needed. Test: 1) Load testing with expected traffic patterns, 2) Response time and latency validation, 3) Database query performance verification, 4) Memory and CPU usage optimization, 5) Throughput and concurrency testing, 6) Performance regression detection, 7) Scalability validation"
```

**Expected Output:**
- Load testing results meeting SLA requirements
- Response time validation (within thresholds)
- Database performance verification
- Resource usage optimization
- Throughput and scalability confirmation
- Performance regression analysis
- Optimization recommendations implemented

### **Step 7: Security Post-Deployment Validation (security-auditor agent)**
```bash
# Use security-auditor agent for post-deployment security verification
Task: security-auditor
Prompt: "Conduct post-deployment security validation and runtime security setup. Verify: 1) Runtime security configuration, 2) Network segmentation and firewall rules, 3) Authentication and authorization functionality, 4) Secrets rotation and access validation, 5) Security logging and monitoring, 6) Vulnerability scanning of running services, 7) Compliance validation"
```

**Expected Output:**
- Runtime security configuration verification
- Network security validation
- Authentication system functionality
- Secrets management validation
- Security monitoring setup
- Vulnerability scan results (clean)
- Compliance requirement verification

### **Step 8: Production Readiness Confirmation (deployment-orchestrator agent)**
```bash
# Use deployment-orchestrator agent for final production readiness
Task: deployment-orchestrator
Prompt: "Confirm production readiness and complete deployment workflow. Validate: 1) All health checks passing consistently, 2) Performance meeting SLA requirements, 3) Security validation completed successfully, 4) Monitoring and alerting fully operational, 5) Rollback procedures tested and ready, 6) Documentation updated and accessible, 7) Team notification and handoff"
```

**Expected Output:**
- Production readiness checklist (100% complete)
- SLA compliance confirmation
- Security validation summary
- Monitoring operational status
- Rollback readiness confirmation
- Documentation update verification
- Team handoff completion

## 🎯 Deployment Success Metrics

**Measure deployment effectiveness by:**
- **Deployment Success Rate**: 99%+ successful deployments
- **Zero-Downtime Achievement**: Minimal to no service interruption
- **Security Validation**: No critical vulnerabilities in production
- **Performance SLA**: All metrics within defined thresholds
- **Rollback Readiness**: Tested and validated rollback procedures
- **Monitoring Coverage**: 100% service and infrastructure monitoring
- **Team Confidence**: Clear handoff and operational readiness