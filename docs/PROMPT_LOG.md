# AI prompt log: Part 1 (library checkout)

Tool: Claude (Anthropic), used in chat sessions on Dec 11, 2026.

## Prompts and their purpose

1. Reviewed the final project spec and planned Parts 1 and 2.
2. Chose Java, and the library checkout app for Part 1.
3. Drafted the project context, requirements, use cases, and architecture. These are in the project doc.
4. Built the Part 1 app in plain Java 21, with no framework, since Maven was unavailable. Requested seven design patterns, unit tests, and HTTP acceptance tests.
5. Updated the doc to match the code after the framework change (Spring Boot and H2 were replaced with plain Java).
6. Created a first-draft version of the app, then refactored it, so the before and after can be compared. The first draft was written by the assistant to illustrate the design path. It was not generated from a prompt on the original spec.
7. Requested PlantUML class and sequence diagrams generated from the code.

## Verification

- Ran all unit and acceptance tests locally: 14 passing on the refactored code.
- Reviewed each refactor step against the code.
- Confirmed the doc matches the code.

## Limitations

- Tests use a small built-in runner, not JUnit, because Maven Central was not reachable in the build environment.
