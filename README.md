# Gemstone Crab Leaderboard

Compare your Gemstone Crab training with players who choose to share their scores. The plugin also works offline as a countdown, combat tracker and gem log. This release candidate is awaiting submission to the RuneLite Plugin Hub.

![Live leaderboard with a sample score](docs/overlay.png)

## Start training

Enable **Gemstone Crab Leaderboard** in RuneLite and head to the crab. Local tracking starts when you engage it. The estimated burrow timer uses the NPC health bar. **Syncing** means a recent reading is unavailable. Set either warning interval to zero to mute it.

After a burrow, gold marks an eligible shell and mint marks the nearby tunnel. The announced leaders appear for about a minute in chat order. Character history includes completed rounds, top finishes and eight gem types. Open gem bags and filtered or missed messages can leave gaps.

## Join the live leaderboard

1. Read [what gets shared](PRIVACY.md). Viewing and publishing are separate and **both start off**.
2. Enable **Show shared leaderboard** for up to ten players. Live shows the current world and site. Day, week, month and year combine all worlds. Calendar periods use UTC and weeks begin Monday.
3. Choose the sort column. The overlay shows estimated damage, total XP, Attack, Strength, Defence, Ranged and Magic together. The highlighted column sets the ranking. Large numbers use K, M or B.
4. To participate, enter your exact in-game name in **Character to share**, then enable **Publish my scores**. Only the matching standard character uploads new gains. Your name, current world and crab site can become public. If you change characters or rename, check the name before sharing again.

The [public board](https://crab-compass.3dprintpioneers.workers.dev) runs on the existing Crab Compass service. The live view updates about every 15 seconds during play. Only consenting participants appear. Scores and names are self-reported and unverified. Your rank can differ from the three players announced by the game. Multiple installations of one character can have separate entries.

## Stop sharing or remove scores

Disable **Publish my scores** to stop new submissions. To erase published scores, keep the plugin enabled, log into the same character on the same installation, and enter `::gcldelete` followed by `::gclconfirm` within about 30 seconds. Wait for the result in chat. The local gem log remains. Disabling viewing stops ranking requests.

## How the numbers work

Damage is an estimate. Each tick with positive non-HP combat XP contributes the result of dividing XP by 3.5 and rounding to the nearest integer, with a minimum of one. Total XP includes Hitpoints and the five listed skills. Base spell XP and unrelated XP drops around combat can inflate estimates. Missed XP, capped skills and interruptions can reduce them. Session XP per hour includes idle and travel time. Live results group by world and site until shortly after the estimated burrow. The server retains calendar scores across sessions.

## Development

Use JDK 17. Run `./gradlew build` for tests or `./gradlew run` for a standalone developer profile under build/dev-profile. On Windows use `gradlew.bat`. The launcher does not load other development plugins. Plugin Hub uses its standard Java 11 build. See [review notes](docs/REVIEW.md) and [license](LICENSE).
