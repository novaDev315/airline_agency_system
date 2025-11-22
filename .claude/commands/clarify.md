# /clarify Command

**USAGE**: `/clarify [--max-questions=5] [--focus=requirements|technical|acceptance]`

**PURPOSE**: Identify underspecified areas in the current feature spec by asking up to 5 highly targeted clarification questions and encoding answers back into the spec.

## Description

The `/clarify` command identifies ambiguous or underspecified areas in project artifacts and generates targeted questions to resolve gaps. Answers are automatically integrated back into the relevant documents.

## Parameters

- `--max-questions`: Maximum number of clarification questions (default: 5)
- `--focus`: Area of focus for clarification (requirements, technical, acceptance, or all)

## Workflow

1. **Gap Detection**: Scan spec.md, plan.md, and tasks.md for ambiguities
2. **Question Generation**: Create targeted clarification questions
3. **Priority Ranking**: Order questions by impact and importance
4. **Interactive Clarification**: Present questions and collect responses
5. **Integration**: Update artifacts with clarification responses
6. **Validation**: Ensure clarity improvements maintain consistency

## Output

- **Clarification Questions**: Prioritized list of specific questions
- **Interactive Session**: Guided clarification process
- **Updated Artifacts**: Automatically updated spec.md/plan.md/tasks.md
- **Clarity Report**: Summary of improvements made

## Question Categories

### Requirements Clarification
- Functional behavior specifications
- Business rule definitions
- User experience details
- Integration requirements

### Technical Clarification
- Architecture decisions
- Technology choices
- Performance requirements
- Security considerations

### Acceptance Clarification
- Success criteria definitions
- Testing approaches
- Validation methods
- Quality standards

## Example Usage

```bash
/clarify
/clarify --max-questions=3 --focus=technical
```

## Clarification Process

```
🔍 CLARIFICATION SESSION
=======================
Found 5 areas needing clarification in spec.md

QUESTION 1/5 [Requirements]:
The spec mentions "user authentication" but doesn't specify:
- Which authentication methods should be supported?
- Should it integrate with existing identity providers?
- What's the session management approach?

Your response: [User provides clarification]

✅ Updating spec.md with authentication details...

QUESTION 2/5 [Technical]:
...
```

## Integration Rules

- **Spec Updates**: Add clarifications to relevant requirement sections
- **Plan Updates**: Incorporate technical decisions into design sections
- **Task Updates**: Add or modify tasks based on new requirements
- **Consistency**: Ensure all updates maintain cross-artifact alignment

## Next Steps

After clarification, typically use:
- `/analyze` - Validate consistency of updates
- `/tasks` - Regenerate tasks if requirements changed
- `/plan` - Update plan if technical decisions changed