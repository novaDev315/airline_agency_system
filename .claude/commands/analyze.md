# /analyze Command

**USAGE**: `/analyze [--artifacts=spec,plan,tasks] [--depth=quick|standard|comprehensive]`

**PURPOSE**: Perform a non-destructive cross-artifact consistency and quality analysis across spec.md, plan.md, and tasks.md after task generation.

## Description

The `/analyze` command validates consistency and quality across all project artifacts, identifying gaps, inconsistencies, and quality issues without making changes. This ensures project coherence before implementation.

## Parameters

- `--artifacts`: Comma-separated list of artifacts to analyze (default: all available)
- `--depth`: Analysis depth (quick=basic checks, standard=detailed analysis, comprehensive=full validation)

## Workflow

1. **Artifact Discovery**: Locate and inventory available project documents
2. **Consistency Analysis**: Check alignment between spec, plan, and tasks
3. **Completeness Check**: Identify missing requirements or tasks
4. **Quality Assessment**: Evaluate artifact quality and clarity
5. **Gap Identification**: Find inconsistencies or missing elements
6. **Generate Report**: Create comprehensive analysis report

## Output

Generates analysis report with:
- **Consistency Score**: Overall alignment rating across artifacts
- **Gap Analysis**: Missing requirements, tasks, or design elements
- **Quality Assessment**: Clarity, completeness, and actionability ratings
- **Recommendations**: Specific improvements for each artifact
- **Risk Indicators**: Potential issues that could impact implementation

## Analysis Categories

### Consistency Checks
- Requirements traceability from spec to tasks
- Plan alignment with specification
- Task coverage of planned components

### Quality Metrics
- Specification clarity and completeness
- Plan detail and feasibility
- Task actionability and estimates

### Completeness Validation
- All requirements addressed in plan
- All plan components have tasks
- Success criteria defined and measurable

## Example Usage

```bash
/analyze
/analyze --depth=comprehensive
/analyze --artifacts=spec,tasks
```

## Analysis Output Format

```
📊 PROJECT ANALYSIS REPORT
=========================
Artifacts Analyzed: spec.md, plan.md, tasks.md
Analysis Depth: Standard

CONSISTENCY SCORE: 85/100
- Spec → Plan: 90/100 ✅
- Plan → Tasks: 85/100 ⚠️
- Overall Alignment: 85/100

GAP ANALYSIS:
🔴 CRITICAL: 2 requirements in spec not addressed in tasks
🟡 MEDIUM: 3 plan components lack detailed tasks
🟢 LOW: 5 minor inconsistencies in terminology

RECOMMENDATIONS:
1. Add tasks for authentication error handling
2. Detail database migration tasks
3. Standardize terminology across artifacts
```

## Next Steps

After analysis, typically use:
- `/clarify` - Address identified gaps
- `/tasks` - Update task breakdown
- `/plan` - Refine implementation plan