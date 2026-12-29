# Donut Profit (Fabric 1.21.11)

Shows "PROFIT OF THE DAY" for DonutSMP. It only reads server messages and sends nothing.

## Commands
- `/profit move`  drag the HUD, ESC saves
- `/profit hide` / `/profit show`
- `/profit reset`
- `/profit debug`  writes every message containing `$` to logs/latest.log

The profit also resets when you close the game.

## Build on GitHub (nothing to install)
1. Create a repository and upload the whole folder, including `.github`.
2. Open the "Actions" tab and wait for "build" to finish.
3. Download "Artifacts" and unzip it. The mod is `donut-profit-1.0.0.jar`
   (not the `-sources` file).
4. Put the jar and Fabric API into your `mods` folder.

## Wrong or missing amounts
Edit the regexes in `config/donutprofit.json` and restart the game.
