# Workflow
- Never push to `main`. Create `feature/<member>-<topic>` branches and open a pull request; one other member reviews.
- Only edit your own folders (see `docs/TASK-SPLIT.md`). To change a contract or a shared annotation, open a PR touching `contracts/` or `dawaa-common` and tag the affected members.
- Small commits, clear messages, pull/rebase `main` daily.
- Never commit secrets (`.env`, passwords, JWT secret); use environment variables.
