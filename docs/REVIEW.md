# Reviewer notes

The local timer and history are independent from both network options. No game inputs, clicks, hops, automatic movement or chat submissions are generated. Burrow results come from local game messages. The public board is free, unofficial and limited to participants.

- **LeaderboardConfig** defines the two off-by-default switches and disclosure warnings.
- **GemstoneCrabLeaderboardPlugin** limits tracking to three crab areas, checks the selected profile, handles live and UTC period queries and requires two local removal commands. Reading another plugin's existing gem counters is local and read-only.
- **BoardClient** uses RuneLite's injected HTTP client, JSON parser and executor. It disables redirects, restricts the destination to a fixed HTTPS host, limits response size and checks row fields. A per-profile key uses RuneLite's plugin directory. Reports do not serialize the local profile identifier.
- **GET /api/ranks** reads rows. **POST /api/report** sends cumulative per-visit totals split at midnight UTC. **DELETE /api/report** deletes the publishing identity's scores. Only POST and DELETE carry the reporting credential.
- During a visit the normal interval is 25 ticks. Changes of view and round boundaries can trigger extra requests. Unchanged snapshots are skipped. Retries keep the newest snapshot per stream in memory, capped at 150. The service deduplicates by identity and stream. A failed upload can be lost on shutdown.
- The server does not authenticate game identities or verify damage. Live world and site visibility and the frequency of self-reporting need explicit maintainer review.

See [privacy details](../PRIVACY.md). No external library is added to the distributed plugin. The standalone developer build includes JUnit and Mockito only in the test configuration. Tests use synthetic characters and intercepted HTTP responses. No live player data is needed to run the suite.
