# Contributing

Thank you for your interest in MazeFlux.

## Ground rules

* Game logic belongs exclusively in the `core` module and must not
  contain any Android dependencies.
* Do not copy code from existing games.
* No assets without a traceable free license; document every source
  in `ASSET_LICENSES.md`.
* No new permissions, in particular no internet permission.
* No proprietary dependencies, no tracking or analytics libraries.
* New dependencies only after checking license, maintenance status
  and actual necessity.
* Readable Java code instead of clever shortcuts; avoid unnecessary
  abstractions.
* Small commits with a clear topic.
* Update the documentation in the same change as the code.

## Quality

* Run `./gradlew :core:test :core:balanceTest` before every pull
  request.
* Cover new game logic with unit tests; the simulation must stay
  deterministic and independent of the frame rate.
* Document failed tests and known limitations openly.

## AI assistance

The [AI Policy](AI_POLICY.md) applies: AI may assist, all changes are
reviewed and owned by a human.

## License

Contributions are submitted under GPL-3.0-or-later (see `LICENSE`).
