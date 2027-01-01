# Donut Profit (Fabric 26.3)

Shows "PROFIT OF THE DAY" for DonutSMP. It only reads server messages and sends nothing.

## Commands
- Key `H`, tab "Auction": host an auction, players bid with `/pay`
- Key `H`, tab "Settings": show/hide or move the HUD, debug
- `/profit reset`
- Key `J` adds 1 to the win streak, key `K` resets it
- Key `H`  opens your /pay history with player names (change it under Options > Controls)

The profit also resets when you close the game.

## Build on GitHub (nothing to install)
1. Create a repository and upload the whole folder, including `.github`.
2. Open the "Actions" tab and wait for "build" to finish.
3. Download "Artifacts" and unzip it. The mod is `donut-profit-1.0.0+26.3.jar`
   (not the `-sources` file).
4. Put the jar and Fabric API into your `mods` folder.

## Wrong or missing amounts
Edit the regexes in `config/donutprofit.json` and restart the game.
