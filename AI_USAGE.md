# AI usage

## Agent setup

The work ran in two phases.

1. **Implementation:** one GitHub Copilot coding agent in the IDE. It reviewed the requirements,
   implemented the Java service, and added tests and run instructions.
2. **Review and fixes:** Claude Code in the terminal.
   - One main agent applied fixes, ran the Maven and Testcontainers suites, and committed each
     change separately.
   - Reviews ran as subagents: Claude Code's `/code-review`, and a two-axis review skill that runs
     two parallel subagents. One checks code standards against a code-smell baseline; the other
     checks spec compliance against this README.
   - Every review finding was triaged by the main agent, and the selected fixes were applied with
     tests.

## Models

- **Copilot phase:** Copilot Auto mode picked the model; the exact model was not exposed.
- **Claude Code main agent:** Claude Sonnet 5.5, then Claude Opus 5.5.
- **Claude Code reviews:** the subagents ran on Claude Sonnet 5.5, Claude Opus 5.5 and
  Claude Fable 5.2. The final spec-compliance review used Fable 5.2.

## Cost

- **Copilot:** the existing Copilot subscription. No per-task spend or token count was available.
- **Claude Code:** Claude Pro subscription. No per-task spend or token count was tracked.
