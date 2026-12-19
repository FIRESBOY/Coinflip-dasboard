# CoinFlip Assistant (Fabric 1.21.11) - made by IamSilentYT

Auto coinflip tracker: dark dashboard GUI, live W/L pattern strip, pattern detector, custom pattern alerts, sounds.

## Get the .jar (pick one)

### A) GitHub Actions - no installs
1. Make a free repo on github.com and upload ALL files of this folder (keep the `.github` folder).
2. Open the repo -> **Actions** tab -> "Build mod" -> wait ~3 min.
3. Open the finished run -> **Artifacts** -> download `CoinFlipAssistant-jar`. Unzip -> your `.jar`.

### B) Locally
Install JDK 21 and Gradle (https://gradle.org/install), then in this folder: `gradle build`
The jar is in `build/libs/CoinFlipAssistant-1.0.0+1.21.11.jar` (not the `-sources` one).

## Install
Put the jar in `.minecraft/mods` with Fabric Loader 0.18.1+ and Fabric API for 1.21.11.

## Use
- Press **K** or type **/cfa** to open the window.
- Tracking is automatic (reads server messages for coinflip results).
- `/cfa stats`, `/cfa pattern add LLL`, `/cfa pattern remove LLL`, `/cfa pattern list`, `/cfa debug`
- Data: `.minecraft/config/cfassistant/data.json` - server rules: `servers.json`

## Servers
BananaSMP's "GAME SUMMARY" block (Winner / Loser / Amount) is built in and tested.
BlockFun, AppleMC and FireMC use generic rules ("You won $X", "X won the coinflip against Y for $Z").
If one of them doesn't track: turn on Settings -> Debug log, flip once, then send me `config/cfassistant/debug.log`
and I'll add the exact format (or edit the regex lists in servers.json yourself).
