---
name: implement-use-case
description: Implement a new use case with the required business logic and implements coverage tests.
---

1. Use the Google Login/Logout reference as a guide.
2. Read `openspec/changes/<change>/`.
3. List target files per layer before editing and wait for approval.
4. Implement in order: `domain` -> `application` -> `infrastructure` -> `presentation`.
5. Add unit/integration tests per `../../rules/coverage-gates.md`. Use the corresponding test
   annotations to identify to which aspect (unit/integration) test they belong.
6. Run tests. Do not mark the task as done if the tests or ArchUnit tests fail.
7. Output a concise summary: files changed (grouped by layer), test status, coverage, open gaps.
