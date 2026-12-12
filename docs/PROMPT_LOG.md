# AI prompt log: Part 1 (library checkout)

Tool: Claude (Anthropic), in chat sessions on Dec 11, 2026.

## What I did

- Chose Java and the library checkout app, and set the scope before any code.
- Reviewed the requirements and architecture doc before building.
- Asked for the Part 1 app and its tests, then directed changes when Maven wasn't available.
- Asked for the doc to be revised to match the code after dropping Spring Boot.
- Asked for a first-draft version and a refactor, so the design path can be shown and explained.
- Set up the Git history, reset commit authors, and pushed the repo to GitHub.

## Prompts used

1. Read the spec and planned both parts.
2. Chose Java and the library checkout app.
3. Wrote the requirements, use cases, and architecture doc.
4. Built the app in plain Java 21 with seven patterns and HTTP acceptance tests.
5. Updated the doc to match the code after dropping Spring Boot.
6. Wrote a first-draft version and refactored it. The assistant wrote the first draft to show the design path, not from a prompt on the spec.
7. Generated PlantUML class and sequence diagrams from the code.

Tests use a built-in runner, not JUnit.
