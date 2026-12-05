# Security

## Security scans

Two security scans run in GitHub Actions on every push and pull request to
`main`. You can also start either one by hand from
**GitHub → Actions → (pick the workflow) → Run workflow**, or with the `gh` CLI:

| Scan | What it checks | Run by hand | Setup needed |
|------|----------------|-------------|--------------|
| **Security - Snyk** | Known vulnerabilities in backend (Maven) and frontend (npm) dependencies, plus Snyk Code static analysis | `gh workflow run security-snyk.yml` | One-time: add a `SNYK_TOKEN` repo secret (free token from <https://app.snyk.io/account>). Until then it skips the scan and passes with a warning. |
| **Security - SonarQube (self-hosted)** | Code quality, bugs, and security hotspots across backend (with JaCoCo coverage) and frontend | `gh workflow run security-sonarqube.yml` | None. It boots a throwaway SonarQube server inside the job, with no account and no secret. |

Both are **report-only**: findings appear in the run logs and never fail the run.
The SonarQube server is ephemeral (discarded when the run ends), so its results
live in that run's logs rather than a persistent dashboard.

Workflow files:
[.github/workflows/security-snyk.yml](.github/workflows/security-snyk.yml) ·
[.github/workflows/security-sonarqube.yml](.github/workflows/security-sonarqube.yml)

## Dependency CVE scan (Maven, already available)

The backend also ships an OWASP dependency-check profile you can run on demand,
locally or in CI:

```bash
cd backend && ./mvnw -Psecurity verify
```

It is deliberately kept out of the default build because the first run downloads
the full NVD database (slow). See the `security` profile in
[backend/pom.xml](backend/pom.xml).

## Reporting a vulnerability

Please report security issues privately rather than opening a public issue: use
GitHub's **Security → Advisories → Report a vulnerability**, or contact the
repository maintainer directly.
