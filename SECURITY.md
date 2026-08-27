# Security Policy

## Supported Versions

| Version | Supported          |
| ------- | ------------------ |
| 1.0.x   | :white_check_mark: |
| < 1.0   | :x:                |

## Reporting a Vulnerability

We take the security of Lumio very seriously. Because Lumio is a local-first application handling user media, safe file parsing and credential management (e.g. SMB) are paramount.

If you discover a security vulnerability:

1. **Do not** create a public GitHub issue.
2. Send an email describing the vulnerability, proof of concept, and affected versions to `security@lumio-player.org` (or create a private GitHub Security Advisory).
3. We will acknowledge receipt within 48 hours and work with you to patch the vulnerability responsibly before public disclosure.

## Security Practices
- **Credentials at Rest:** All network and share credentials are encrypted with hardware-backed Android Keystore MasterKeys.
- **Diagnostics Redaction:** Diagnostics exporters are hardened against leaking file paths, filenames, or IP addresses.
- **No Remote Telemetry:** The app makes zero external network requests by default.
