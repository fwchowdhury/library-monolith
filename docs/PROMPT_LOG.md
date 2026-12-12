# AI prompt log: Part 1 (library checkout)

Tool: Claude (Anthropic), used in chat sessions. Sessions were on Dec 11, 2026.

## Prompts and what they were used for

1. Read the final project spec and plan Parts 1 and 2.
2. Chose Java for both parts and the library checkout app for Part 1.
3. Wrote the project context, requirements, use cases, and architecture (kept in the project doc).
4. Built the Part 1 app: plain Java 21 with no framework, because Maven was not available. Asked for seven design patterns, unit tests, and HTTP acceptance tests.
5. Revised the doc to match the code after the framework change (Spring Boot and H2 were replaced).
6. Built a first-draft version of the app, then refactored it, so the before and after can be compared. The assistant wrote the first draft to show the design path. It was not output from a generation prompt on the original spec.
7. Asked for PlantUML class and sequence diagrams generated from the code.

## What I checked and changed by hand

- Ran all unit and acceptance tests locally (14 passing on the refactored code).
- Reviewed the refactor steps and confirmed each one against the code.
- Checked that the doc matched the code.

## Known limits

- Tests use a small built-in runner, not JUnit, because Maven Central was not reachable in the build environment.
