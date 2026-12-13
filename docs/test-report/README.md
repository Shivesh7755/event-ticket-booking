# Test report

This folder is filled by running, from the repository root (Windows CMD):

```
tools\generate-test-report.cmd
```

It writes:

| File / folder | Content |
|---|---|
| `SUMMARY.txt` | Exit codes and the pass/fail counts of both suites |
| `backend-test-output.txt` | Full `mvn test` output (JUnit 5 + Mockito + integration tests) |
| `backend-surefire-reports/` | Per-class XML and text results |
| `backend-coverage/index.html` | JaCoCo coverage report (open in a browser) |
| `frontend-test-output.txt` | Full Vitest output |
| `frontend-coverage-output.txt` | Vitest coverage table |

Commit the generated files so reviewers can see real results without running anything.
