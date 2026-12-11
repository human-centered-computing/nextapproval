# NextApproval · Decision tied to the reviewed revision

[English](WORKFLOW.md) · [Türkçe](WORKFLOW.tr.md) · [Module page](../README.md)

Proposed workflow. This repository documents the approval contract; it does not provide a deployed decision service or confer approval authority.

![Workflow and stop condition](../assets/workflow.en.svg)

## Algorithm

1. **Prepare a decision brief.** Record the request, exact project or release revision, evidence, material risks and requested action.
2. **Identify the authorized decision owner.** Resolve the current authorized role and scope. Separate author and reviewer where required; a connector's permission to merge is not a release decision.
3. **Review the exact version.** Present the verified evidence, open objections and unresolved issues; do not convert an AI recommendation into approval.
4. **Record the human decision.** Record approve, reject, or request changes, with actor, scope, rationale and time. Link to the exact revision.
5. **Check scope again before use.** Only a valid decision covering the same revision and action may be used. A revised artifact needs a new review.

## Stop conditions

Missing, superseded or out-of-scope approval never authorizes release. Do not infer consent from a PR merge, silence, or adjacent task.

## Proposed acceptance checks

- A decision on revision A does not authorize revision B.
- A reviewer without decision authority cannot approve.
- Rejected or returned releases remain blocked.

This documentation change is not evidence of a new runtime test or deployment.

## Sources and scope

- Reviewed `main` commit: `f34f18c755cd04f429fe52f7f139db154d58eeed`.
- [nextrole](https://github.com/human-centered-computing/nextrole)
- [nextcouncil](https://github.com/human-centered-computing/nextcouncil)
