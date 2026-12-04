# Security Policy

## Reporting a vulnerability

Please report security vulnerabilities **privately**. Do not open a public
issue, discussion or pull request for a suspected vulnerability.

1. Go to the repository's **Security** tab.
2. Click **Report a vulnerability** (GitHub private vulnerability reporting).
3. Describe the issue, the affected version, and steps to reproduce it.

The report is visible only to the maintainer. Once a fix is available, it
will be published in a new release and, where appropriate, a GitHub security
advisory.

## Supported versions

Only the [latest release](https://github.com/TalGoodman/skyloom-weather/releases/latest)
receives security fixes. Please update to it before reporting an issue.

| Version        | Supported |
| -------------- | --------- |
| Latest release | Yes       |
| Older releases | No        |

## Automated security checks

The following checks run automatically in GitHub Actions: secret scanning with
gitleaks over the full git history; linting of the GitHub workflows with zizmor
and actionlint; Gradle wrapper validation; an OSV-Scanner vulnerability scan of
the dependencies on the release runtime classpath; CodeQL code scanning (once
the repository is public); Dependabot version updates; Android security unit
tests; and, for every release, checks that the release APK is signed with the
expected certificate and is not debuggable. These checks reduce risk but do not
guarantee the absence of vulnerabilities, so reports are always welcome.
