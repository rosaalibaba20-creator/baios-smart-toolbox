# BAIOS Smart Toolbox — development rules

- Build each new tool as a reusable Android library under tools/ and use modules/tool-api.
- Keep the host app thin; no tool may depend on the host app package.
- Preserve Persian RTL and support host theme/navigation.
- This repository is public. Never upload proprietary source from other repositories, credentials, signing keys, real user data, or backups.
- Work in dev/<topic> branches after initial bootstrap. Do not merge to main or release without owner approval.
- Do not use paid APIs or sensitive Android permissions without authorization.
- Verify Gradle build, unit tests, lint, and device evidence as appropriate. Distinguish code inspection from executed tests.
- Document updates, test outcomes, remaining limitations and integration instructions in PROGRESS.md.
