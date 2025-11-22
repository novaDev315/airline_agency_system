# /security-audit Command

**USAGE**: `/security-audit [--tier=1|2|3] [--scope=code|infrastructure|compliance] [--compliance=SOX|GDPR|HIPAA|PCI-DSS]`

Execute comprehensive security audit workflow ensuring robust security posture across all components, from code analysis to runtime security validation.

# 🔒 Security Audit Workflow (SYSTEMATIC SECURITY)

**OVERVIEW**: 7-step comprehensive security audit process ensuring robust security posture across all components, from code analysis to runtime security validation.

## 🎯 Security Audit Tier Selection

### **📊 Security Audit Complexity Detection**

```bash
# Security Audit Complexity Analysis Prompt
"Analyze security audit scope for tier selection:

AUDIT SCOPE:
- Components to audit: [applications, infrastructure, data, network]
- Environment: [development, staging, production]
- Compliance requirements: [SOX, GDPR, HIPAA, PCI-DSS]
- Risk level: [low, medium, high, critical]
- Integration complexity: [standalone, microservices, distributed]
- Data sensitivity: [public, internal, confidential, restricted]

TIER RECOMMENDATION:
- Tier 1 (Basic): Single application, low risk, development environment
- Tier 2 (Standard): Multiple services, medium risk, production ready
- Tier 3 (Comprehensive): Enterprise-grade, high risk, compliance required

OUTPUT:
RECOMMENDED TIER: [1/2/3]
AUDIT STRATEGY: [Basic/Standard/Comprehensive Security Review]
COMPLIANCE SCOPE: [applicable regulations]
ESTIMATED DURATION: [hours/days]"
```

## 📋 7-Step Security Audit Workflow

### **Step 1: Security Scope Analysis (security-auditor agent)**
```bash
# Use security-auditor agent for comprehensive security scope analysis
Task: security-auditor
Prompt: "Conduct comprehensive security scope analysis and audit planning. Analyze: 1) Application architecture and attack surface, 2) Data flows and sensitive information handling, 3) Authentication and authorization mechanisms, 4) Network topology and segmentation, 5) Infrastructure security configuration, 6) Compliance requirements and regulations, 7) Risk assessment and threat modeling"
```

**Expected Output:**
- Attack surface analysis with risk ratings
- Data classification and flow mapping
- Authentication mechanism evaluation
- Network security assessment
- Infrastructure security baseline
- Compliance gap analysis
- Threat model with mitigation priorities

### **Step 2: Static Code Security Analysis (security-auditor agent)**
```bash
# Use security-auditor agent for static code security analysis
Task: security-auditor
Prompt: "Perform comprehensive static code security analysis. Scan for: 1) SQL injection vulnerabilities and database security, 2) Cross-site scripting (XSS) and input validation, 3) Authentication and session management flaws, 4) Authorization and access control issues, 5) Cryptographic implementation weaknesses, 6) Information disclosure vulnerabilities, 7) Business logic security flaws"
```

**Expected Output:**
- Vulnerability assessment by severity (Critical/High/Medium/Low)
- SQL injection and database security analysis
- XSS and input validation findings
- Authentication mechanism security review
- Authorization model evaluation
- Cryptography implementation audit
- Business logic security assessment

### **Step 3: Dependency and Supply Chain Security (dependency-manager agent)**
```bash
# Use dependency-manager agent for dependency security analysis
Task: dependency-manager
Prompt: "Conduct comprehensive dependency and supply chain security analysis. Audit: 1) Third-party library vulnerability scanning, 2) License compliance and legal risk assessment, 3) Supply chain integrity and provenance verification, 4) Outdated dependency identification and update planning, 5) Transitive dependency security evaluation, 6) Package integrity and signature verification, 7) Open source security policy compliance"
```

**Expected Output:**
- Vulnerability scan results for all dependencies
- License compliance report with risk assessment
- Supply chain security validation
- Outdated dependency inventory with upgrade plan
- Transitive dependency security analysis
- Package integrity verification results
- Open source policy compliance status

### **Step 4: Infrastructure Security Assessment (security-auditor agent)**
```bash
# Use security-auditor agent for infrastructure security evaluation
Task: security-auditor
Prompt: "Evaluate infrastructure security configuration and hardening. Assess: 1) Container and orchestration security configuration, 2) Network segmentation and firewall rules, 3) Secrets management and key rotation policies, 4) Access control and identity management, 5) Logging and monitoring security coverage, 6) Backup and disaster recovery security, 7) Cloud security configuration and compliance"
```

**Expected Output:**
- Container security configuration audit
- Network security architecture review
- Secrets management evaluation
- Identity and access management assessment
- Security logging and monitoring review
- Backup security validation
- Cloud security posture assessment

### **Step 5: Runtime Security Validation (security-auditor agent)**
```bash
# Use security-auditor agent for runtime security testing
Task: security-auditor
Prompt: "Conduct runtime security validation and penetration testing. Test: 1) Dynamic application security testing (DAST), 2) API security testing and fuzzing, 3) Authentication bypass and privilege escalation, 4) Session management and token security, 5) Input validation and injection attack testing, 6) Business logic abuse and fraud prevention, 7) Security configuration validation"
```

**Expected Output:**
- Dynamic security testing results
- API security assessment with exploit validation
- Authentication and authorization testing results
- Session security validation
- Injection attack testing outcomes
- Business logic security testing
- Security configuration compliance verification

### **Step 6: Security Monitoring and Incident Response (monitoring-configurator + incident-responder agents)**
```bash
# Use monitoring-configurator agent for security monitoring setup
Task: monitoring-configurator
Prompt: "Configure comprehensive security monitoring and alerting. Setup: 1) Security event detection and correlation, 2) Anomaly detection and behavioral analysis, 3) Threat intelligence integration, 4) Security incident alerting and escalation, 5) Compliance monitoring and reporting, 6) Security metrics and dashboard creation, 7) Log aggregation and security analysis"

# Use incident-responder agent for incident response validation
Task: incident-responder
Prompt: "Validate security incident response capabilities. Verify: 1) Incident detection and classification procedures, 2) Response team coordination and escalation, 3) Containment and remediation procedures, 4) Communication and notification protocols, 5) Evidence collection and forensic capabilities, 6) Recovery and business continuity planning, 7) Post-incident review and improvement process"
```

**Expected Output:**
- Security monitoring infrastructure deployment
- Threat detection rule configuration
- Security dashboard and alerting setup
- Incident response procedure validation
- Response team readiness confirmation
- Forensic capability verification
- Business continuity validation

### **Step 7: Security Report and Remediation Plan (security-auditor agent)**
```bash
# Use security-auditor agent for comprehensive security reporting
Task: security-auditor
Prompt: "Generate comprehensive security audit report and remediation plan. Provide: 1) Executive summary with risk assessment, 2) Detailed findings with technical impact analysis, 3) Prioritized remediation roadmap with timelines, 4) Compliance status and gap remediation, 5) Security architecture recommendations, 6) Security policy and procedure updates, 7) Ongoing security program recommendations"
```

**Expected Output:**
- Executive security assessment summary
- Detailed vulnerability findings with CVSS scores
- Prioritized remediation plan with timelines
- Compliance gap analysis and remediation
- Security architecture improvement recommendations
- Policy and procedure update requirements
- Continuous security improvement roadmap

## 🎯 Security Audit Success Metrics

**Measure security audit effectiveness by:**
- **Vulnerability Coverage**: 100% of attack surface analyzed
- **Critical Issue Resolution**: All critical vulnerabilities addressed
- **Compliance Achievement**: All regulatory requirements met
- **Risk Reduction**: Measurable decrease in security risk score
- **Monitoring Coverage**: Complete security event detection
- **Incident Readiness**: Validated response capabilities
- **Security Maturity**: Improved security posture rating