# Tree Running

Daily Farming tree runs and herb runs, planned and tracked toward a goal: a level (99 by default) or any XP total up to 200M. The plugin tells you what to bring, ticks off each patch as you do it, and keeps track of your XP, run times and profit.

## Install

In RuneLite, open the **Plugin Hub** (the wrench, then **Plugin Hub** at the bottom of the plugin list), search for **Tree Running** and press **Install**. A tree icon appears in the side bar.

## First-time setup

1. Open the tree icon, then the **gear tab** (Settings). Pick your goal and the crops you plant, untick tree patches you can't use, turn on your herb patches, put your herbs in order under **Herb priority**, and set your compost and diary bonuses.
2. **Open your bank and the Farming Guild seed vault once.** That's how the plugin learns what you have. Each updates every time you open it.
3. Check your route in the **Route editor** and **Herb run route** sections of the Settings tab. Drag a stop or patch by its grip (or use the arrows) to reorder it, and add bank stops where you restock. The travel notes assume a maxed house (jewellery box, portal nexus, spirit trees); type your own where yours differ.
4. Do your run. Patches tick themselves as you go. Press **Finish run** at the end.

## XP tab

<img src="https://raw.githubusercontent.com/Welcm2CostoILY/Tree-Running/main/docs/xp.png" width="242" alt="XP tab">

- **Goal**: XP left, and how many days to get there with the tree and herb runs you do each day, with a goal date.
- **XP per run**: your average tree run, the planned run, the herb run estimate and the run in progress.
- **Profit**: lifetime and last-run profit for tree and herb runs. Harvests are valued at live prices, minus seeds, compost and payments. Tree runs count fruit and bark picked against each sapling's seed and the payments you made.
- **Tree run history**: XP, patches and time for each run, with your best time marked. Delete a run with its ✕.
- **Herb run history**: XP, profit, herbs picked and time for each run, below the tree runs.


## Trees tab

<img src="https://raw.githubusercontent.com/Welcm2CostoILY/Tree-Running/main/docs/trees.png" width="242" alt="Trees tab">

- **Checklist** in route order, with your bank stops and travel notes. A patch ticks once it has been health checked (if it needed it), cleared, planted and paid, in any order. Raking weeds doesn't. Opening your bank ticks the next bank stop.
- **Patch state**: each patch shows what it looked like when you last saw it: grown, check health, diseased, dead or a stump. A patch seen growing isn't due until it can have finished.
- **Payments**: when a gardener says "Leave it with me", that patch is marked paid (the Falador elite diary's free protection counts too). A planted patch that isn't paid is shown in orange and its gardener is outlined in game.
- **This run needs**: saplings, payments and tools for the patches left, against your inventory. An inventory-space warning tells you where to add a bank stop if the run won't fit in 28 slots.
- **Filter bank to this run**: shows only what the run needs when you open your bank.
- **Profit: this run**: produce (fruit, logs and bark) against the saplings you planted, by type, and the gardener payments, so a missing patch or payment shows up.

<img src="https://raw.githubusercontent.com/Welcm2CostoILY/Tree-Running/main/docs/tree-profit.png" width="242" alt="Tree run profit">

## Herbs tab

<img src="https://raw.githubusercontent.com/Welcm2CostoILY/Tree-Running/main/docs/herbs.png" width="242" alt="Herbs tab">

- **This run needs** at the top: seeds, compost and tools for the patches that are ready, and a reminder if your magic secateurs aren't with you.
- **Patches**: every herb patch you've turned on, with its state (ready, diseased, dead, not seen yet) or time left, and the herb it gets from your priority lists ("no seeds" when you have none of them left). Allotments are one entry per location if you turn them on. DF marks disease-free patches.
- **Cactus patches**: Al Kharid and the Farming Guild, off until you turn them on under Cactus patches in the gear tab. Grow cactus or potato cactus, and either pick it and leave it in, or dig it up and replant it each run. The spines or potato cacti you pick count toward your herb run profit.
- **Run checklist**: harvest, compost, plant and pay for each patch, ticked as you do them. Planting, the last pick and curing or clearing tick from the patch itself, each pick from its Farming XP, and compost from the "You treat the herb patch with..." message.

<img src="https://raw.githubusercontent.com/Welcm2CostoILY/Tree-Running/main/docs/herb-profit.png" width="242" alt="Herb run profit and which herb pays best">

- **Profit: this run**: herbs picked at live prices, minus the seeds you planted, compost and allotment payments, each listed.
- **Which herb pays best**: per patch at live prices, the herbs you'd pick on average minus the seed and compost, using your Farming level, compost, magic secateurs, Farming cape and diary bonuses.

## Supplies tab

<img src="https://raw.githubusercontent.com/Welcm2CostoILY/Tree-Running/main/docs/supplies.png" width="242" alt="Supplies tab">

- Saplings and protection payments for all the tree runs left to your goal, against your bank, the Farming Guild seed vault and your inventory, with live OSRS Wiki prices.
- Seeds you still need to pot are listed under each crop. Yellow means you have enough once they're potted; items you're short of are in red, with the cost to buy what's short.
- **Herb run seeds**: your herb and snape grass seeds, with a rough figure for what planting them all would earn.

## Contracts tab

- **Current contract**: what your Farming Guild contract asks for, the payment to protect it and whether you have enough, and how long until it's ready. Walk past the patch so the tab can follow it.
- A fully grown **white lily** in the Guild flower patch protects allotment crops, so no payment is needed.
- **Profit**: once you've handed in and taken everything from the seed pack, what you harvested plus what was in the pack, minus the seed, payment and compost.
- **Past contracts**: each one's profit, and the total.

## In game

- **Overlay**: the current stop with its patches, unpaid gardeners and herbs on the way.
- **Patch outlines**: due patches are outlined (each kind of tree patch in its own colour, the next one brighter; herb, allotment and cactus patches in yellow), composted patches are filled green until you finish the run, and gardeners you haven't paid are outlined in orange. An optional hint arrow points at the next patch.
- **Bank filter**: turn it on in the Trees or Herbs tab, or right-click the bank's **Show worn items** button.
- **Notification** when all your herb patches should be grown.

## Settings tab (the gear)

<img src="https://raw.githubusercontent.com/Welcm2CostoILY/Tree-Running/main/docs/settings.png" width="242" alt="Settings tab">

All settings are in the gear tab of the side panel. RuneLite's own settings page for the plugin only says where they went. The **Newest features** box at the bottom lists what the latest update added.

- **Tabs**: turn off any of XP, Trees, Herbs, Supplies or Contracts that you don't use. The gear always stays.
- **Goal**: a level or an XP total, tree and herb runs per day, and how many recent runs your average uses.
- **Tree crops** and **Tree patches**: the tree, fruit tree and hardwood you plant, and each patch on or off (26, including an optional crystal tree). An optional **Farming contract** setting makes the Farming Guild patch plant whatever your current Guild contract asks for.
- **Herb runs**: compost and whether it goes before or after planting, magic secateurs, Farming cape, Kandarin and Kourend diary bonuses, the allotment crop, paying to protect allotments, a notification when herbs are grown, herbs on the way (grown herb patches at Farming Guild, Catherby and Falador added to those tree-run stops, off by default), and **Ignore seed costs (ironman)** for accounts that get their seeds from drops and seed packs.
- **Herb patches**: each patch on or off, and its allotments.
- **Herb priority**: your herbs in order, one list for disease-free patches and one for the rest. Each patch plants the first herb on its list that you still have seeds for, and disease-free patches pick first. Move a patch to the other list if you like, or press **Sort by profit**.
- **Overlay and highlights**: the checklist overlay (always or only during a run), patch and gardener outlines, the hint arrow, and outlines on the saplings in your inventory.
- **Sapling and patch colours**: the colour for each kind of patch, used for its saplings and its patch outline.
- **Route editor**: drag stops and the patches inside them by their grip (or use the arrows), edit the travel note under each stop, and add bank stops before or after any stop.

  <img src="https://raw.githubusercontent.com/Welcm2CostoILY/Tree-Running/main/docs/route.png" width="242" alt="Route editor">

- **Herb run route**: the same for herb patches: drag them into the order you visit them and edit each one's travel note.

  <img src="https://raw.githubusercontent.com/Welcm2CostoILY/Tree-Running/main/docs/herb-route.png" width="242" alt="Herb run route">

- **Debug**: the debug log.
- **How it works**: a short guide to ticking, Finish run, profit, supplies, contracts, prices, disease-free patches and ready times.

## How runs are counted

- A run starts at the first tick and ends when you press **Finish run**. Tree runs finish themselves 12 hours after the last tick, herb runs after 2 hours. The run's XP, time and profit then go to the history.
- Tree patches are timed from when you ticked them on a finished run and from what you last saw of them, so long-growing trees show as due only when they can be.
- Prices are the OSRS Wiki's live prices, which RuneLite downloads itself. Saplings aren't traded, so a planting costs its seed. Hespori seeds and crystal shards can't be traded.
- Progress, patch states, run history and bank and seed vault counts are saved per account in your RuneLite profile.

## Something not ticking?

Turn on **Debug log** in the Settings tab and do a few runs. It writes Farming XP drops, patch changes and every tick decision to RuneLite's own log, `.runelite/logs/client.log`, on lines starting with `[Tree Running]`. Open an issue on this repository with that file and a note of which patches it missed.

## Data sources

Levels, XP, payments, growth times and herb yields come from the OSRS Wiki. Item IDs come from RuneLite's item list. Patch regions, varbits and patch states come from RuneLite's Time Tracking plugin.
