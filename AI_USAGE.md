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
- **Claude Code reviews:** the subagents ran on Claude Sonnet 5.5 and Claude Opus 5.5. Two
  reviews were requested on Claude Fable 5.2, but the session transcripts show that Opus 5.5
  answered them.

## Cost

- **Copilot:** the existing Copilot subscription, about 140,000 tokens as reported by Copilot.
- **Claude Code:** Claude Pro subscription, so there was no per-token charge. The session,
  including review subagents, used about 1.35M input tokens and 309,000 output tokens across
  257 requests on Opus 5.5 and Sonnet 5.5.
