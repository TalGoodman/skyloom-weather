# Security Policy

## Reporting a vulnerability

Please report security vulnerabilities **privately**. Do not describe a
suspected vulnerability in a public issue, discussion or pull request.

1. Go to the repository's **Security** tab.
2. Click **Report a vulnerability** (GitHub private vulnerability reporting).
3. Describe the issue, the affected version, and steps to reproduce it.

A report made this way is visible only to the maintainer.

If the **Report a vulnerability** button is not available, open a public issue
that only asks the maintainer for a private way to contact them. Do not include
any details of the vulnerability in that issue.

Once a fix is available, it will be published in a new release and, where
appropriate, a GitHub security advisory.

## Supported versions

Only the [latest release](https://github.com/TalGoodman/skyloom-weather/releases/latest)
receives security fixes. Please update to it before reporting an issue.

| Version        | Supported |
| -------------- | --------- |
| Latest release | Yes       |
| Older releases | No        |

## Automated security checks

The following checks run automatically in GitHub Actions: secret scanning with
gitleaks over the full git history and with detect-secrets over the tracked
files; linting of the GitHub workflows with zizmor and actionlint; Gradle
wrapper validation; an OSV-Scanner vulnerability scan of the dependencies on
the release runtime classpath; CodeQL code scanning (once the repository is
public); Dependabot version updates; Android security unit tests; and, for
every release, checks that the release APK is signed (APK Signature Scheme
v2+) by a single non-debug certificate — pinned to `RELEASE_CERT_SHA256` when
that variable is set — not debuggable, and versionName matches the tag. These
checks reduce risk but do not guarantee the absence of vulnerabilities, so
reports are always welcome.
