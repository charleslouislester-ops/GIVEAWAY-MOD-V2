# Twitch Giveaway (Minecraft 26.3, Fabric, client-side)

Press **L** in game to open the dashboard.

## Build the jar with GitHub Actions
1. Put every file from this folder in a GitHub repo (keep the `.github/workflows/build.yml` file).
2. Open the repo's **Actions** tab, open the latest "build" run, wait for the green tick.
3. Download **Artifacts**, unzip it, and take `twitchgiveaway-1.0.0.jar` (NOT the `-sources` one).
4. Put the jar in your mods folder next to **Fabric API** (Fabric Loader for 26.3).

## Use it
1. Press **L**, type your Twitch channel, click **Connect** (read-only, no login or token).
2. Pick a game, type the prize and how many minutes viewers have to join, click **Start giveaway**.
3. Viewers type `!join` (or `!join TheirName`) in your Twitch chat.
4. When the timer ends the game starts, plays on your screen, and the winner is shown.

Use **+5 test viewers** to try it without a live chat. Settings are saved in `config/twitchgiveaway.properties`.
