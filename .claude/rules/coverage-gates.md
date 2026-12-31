# Test & Coverage Gates

- Every new use case requires:
    - Unit tests for use case and service (happy path + key errors).
    - Web layer test asserting status codes and error payloads.
    - ArchUnit verification if architecture rules are touched.
- JaCoCo target: >= 60% line coverage on new/modified classes.
    - In case of doubt, coverage rules are described under the .github/workflows github actions for
      testing.
- Report coverage numbers and uncovered critical branches; never claim done on failing tests.
