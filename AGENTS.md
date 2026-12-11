# Working on DAYFLOW
Read docs/ARCHITECTURE.md, docs/WINTER-STATUS.md (status) and docs/ROADMAP.md (what is next). Full requirements: docs/SPECIFICATION.md and docs/WINTER-SPECIFICATION.md.

- Java 25 first, no Electron, no mandatory server, no paid API. `build-offline.cmd test` must stay green.
- Never lose profile data; test with `start-dayflow.cmd "--data=<temp folder>"`. Per-item extras go in `State.meta`, not new `Item` fields, so old profiles load.
- Audio, media, weather and location stay opt-in. Never invent media, weather or statistics.
- Change state only through `App.change` on the event thread. Only DAYFLOW's own windows may be touched in `Win`.
- Live tests: check that DAYFLOW owns the foreground before sending any keystroke. Skipping this once typed into the user's desktop.
- Icons are Segoe Fluent glyphs: write them as \\uXXXX escapes, raw characters get stripped.
- Record real evidence in docs/TEST_REPORT.md and update docs/WINTER-STATUS.md. Untested means "unverified".
