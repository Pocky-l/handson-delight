# Changelog

## [1.11.1+1.21.1] - 2026-12-26
### Fixed
- [Cultural Delights](https://modrinth.com/mod/cultural-delights) 0.19.9 on NeoForge: a cold oven can be lit with a flint and steel or a fire charge, and put out with a shovel or a water bucket. Before, the click opened the station and the oven stayed cold.

## [1.11.0+1.21.1] - 2026-12-25
### Added
- The baking mat of [Ube's Delight](https://modrinth.com/mod/ubes-delight) is a station: lay the food on it and roll it with the pin until the dough is ready.
- The endstone stove of [Ender's Delight](https://modrinth.com/mod/enders-delight) opens the stove station on NeoForge: lay the food on, turn it and take it off.
- The recipe book can hang nearer or farther and lean back, for shaders that blur it (GitHub #71).
- Dishes cooked at the stations count for [Meal Mastery](https://modrinth.com/mod/farmers-delight-meal-mastery), and its cooking speed bonus works at them (GitHub #75).
- Beer and other fizzy drinks hiss softly as they run from the tap of [Brewin' and Chewin'](https://modrinth.com/mod/brewin-and-chewin)'s keg.

### Changed
- [Extra Delight](https://modrinth.com/mod/extradelight)'s vat looks the same in the world and at its station: an open crock with what is in it, its lid on the ground beside it until you put it on.
- Extra Delight's mixing bowl goes on to the recipe you picked in the book: pick butter while milk is in it, and the whipped cream stays in the bowl to become butter.
- Not in this version: the endstone stove on Fabric. It is a station on NeoForge only.

### Fixed
- Extra Delight's vat and chiller no longer take any potion as water: only a water bottle pours in.
- In the recipe book, a long line under a recipe no longer runs over the edge of the page.
- The cutting board opens faster with many addons and no longer stutters while it is open.

## [1.10.2+1.21.1] - 2026-12-22
### Fixed
- With [Jacaranda](https://modrinth.com/mod/jacaranda) a rare or enchanted item in the recipe book no longer covers the whole book in purple.

## [1.10.1+1.21.1] - 2026-12-18
### Added
- The cutting board of [Ribbits Delight](https://github.com/rawchickenNEG/RibbitDelight) opens the cutting board station.

### Changed
- The mod's description in the in-game mod list (Mod Menu on Fabric) now thanks the supporters on Patreon.
- Needs [Diegesis](https://www.curseforge.com/minecraft/mc-mods/diegesis) 1.0.0-beta.27 or newer.

### Fixed
- Opening the oven of [Cultural Delights](https://modrinth.com/mod/cultural-delights) or [Extra Delight](https://modrinth.com/mod/extradelight) with a flint and steel in your hand no longer puts it on the tray: it stays in your hand.

## [1.10.0+1.21.1] - 2026-12-12
### Changed
- In VR ([Vivecraft](https://www.curseforge.com/minecraft/mc-mods/vivecraft)) done food is taken out of the skillet by hand: grip it and it is in your fist.
- Needs [Diegesis](https://www.curseforge.com/minecraft/mc-mods/diegesis) 1.0.0-beta.24 or newer.

### Fixed
- With [Quality Food](https://modrinth.com/mod/quality-food) your dishes keep their quality: a dish from the cooking pot, food fried in the skillet and a dish put together on the cutting board are as good as what you made them of.
- In VR ([Vivecraft](https://www.curseforge.com/minecraft/mc-mods/vivecraft)) the knife cuts on the cutting board however you hold it.
- In the recipe book, the dish you clicked stays on the right page: pointing at other dishes on the way over to it no longer swaps it. Pointing shows a dish only while you are on the list.

## [1.9.1+1.21.1] - 2026-12-10
### Added
- [Vintage Delight - KOTS](https://modrinth.com/mod/vintage-delight-kots)'s fermenting jar is a station.
- Two options in `config/handson_delight.properties`, `cooking_pot_batch` and `cutting_board_batch`: set them to 1 to stir every serving and cut every item on its own.
- Hold Shift over a dish or an ingredient in the recipe book to see its whole tooltip, as in the inventory.

### Changed
- The players around see you cook: the ladle, the skillet, the knife and the lids in your hands, kettles lifted by the handle and oven doors opened by it.
- While you look into a recipe book, the players around see your model read a book.
- The same at Extra Delight's and Cultural Delights' stations: the mixing bowl, the rolling pin, the oven and the chiller.
- Needs [Diegesis](https://www.curseforge.com/minecraft/mc-mods/diegesis) 1.0.0-beta.23.

### Fixed
- In VR ([Vivecraft](https://www.curseforge.com/minecraft/mc-mods/vivecraft)) a click into the recipe book's search brings up the headset's keyboard, so recipes can be searched without a real one.
- Barbeque's Delight's seasonings and sauces go on a skewer on the cutting board again (GitHub #68).
- No more L2 Serial errors in the log at every start and reload with mods like Fruits Delight (GitHub #67).
- The recipe book's search takes what you type at the ovens again (Extra Delight's, Cultural Delights' and Cooking for Blockheads').
- Hearth and Harvest's cask shows the wines, beers and cheeses that age in it in the inventory below it again, and the badge shows what ages and how long it takes.

## [1.9.0+1.21.1] - 2026-12-05
### Added
- [Extra Delight](https://modrinth.com/mod/extradelight)'s dough shaping board is a station: roll the dough out with the pin and press the cutter into it by hand.
- When several mods cut one food differently, such as sliced bread, the cut you pick in the cutting board's book is the one the board makes, and it remembers it.
- When two dishes take the same ingredients, the one you pick in the cooking pot's book is the one it cooks.

### Fixed
- The inventory row at the stations no longer disappears when nothing you carry can be used there: one empty slot stays.
- On the cutting board, the last layer of a dish no longer stays behind when the dish is made.
- At Extra Delight's melting pot, the last bottle of what has melted can now be drawn.
- On the cutting board, Extra Delight's box grater is rubbed over the food instead of chopping like a knife.
- At [Gensokyo Delight: Youkai's Feasts](https://modrinth.com/mod/gensokyo-delight-youkais-feasts)' stockpot, the ladle lies on the same side as on the block in the world.
- At the kettles of [Gensokyo Delight: Youkai's Feasts](https://modrinth.com/mod/gensokyo-delight-youkais-feasts) and [Farmer's Respite](https://modrinth.com/mod/farmers-respite), a bottle or cup fills anywhere on the kettle while nothing brews, not only at the spout.
- Leaves put into a kettle float where you see them instead of vanishing under the rim.
- A kettle brew with too little liquid to start blinks its bar instead of stopping just short of the end.
- At the keg and the other fermenting stations, the brew time shows greyed while the lid is off, also before the brew starts.
- Needs [Diegesis](https://www.curseforge.com/minecraft/mc-mods/diegesis) 1.0.0-beta.22.

## [1.8.1+1.21.1] - 2026-11-29
### Fixed
- Fabric: the game no longer crashes with [Cooking for Blockheads](https://modrinth.com/mod/cooking-for-blockheads) on a Fabric Loader older than 0.19.4.

## [1.8.0+1.21.1] - 2026-11-27
### New
- [Twilight's Flavor & Delight](https://modrinth.com/mod/twilight-delight)'s fiery cooking pot is a pot station with a molten broth that glows like lava.

### Fixed
- The cooking pot's timer and book count the time Twilight's Flavor & Delight's maze stove saves on Twilight dishes.
- A steamer rack put with Shift on [Gensokyo Delight: Youkai's Feasts](https://modrinth.com/mod/gensokyo-delight-youkais-feasts)' steamer now sits on the pot or the tower instead of floating over it.

## [1.7.2+1.21.1] - 2026-11-25
### Fixed
- [Farmer's Spell 'n Spell Book](https://modrinth.com/mod/farmers-spell)'s Arcane Cooking Pot fills a glass bottle: a dish served in a bottle, such as Amethyst Sugar, is scooped at the station and with a bottle used on the pot ([#62](https://github.com/Pocky-l/handson-delight/issues/62)).

## [1.7.1+1.21.1] - 2026-11-23
### Fixed
- Going over from a station to a [Hands-On Vanilla](https://www.curseforge.com/minecraft/mc-mods/hands-on-vanilla) one, the recipe book goes away at once instead of hanging in the air for a second. Thanks to hummusaki ([#57](https://github.com/Pocky-l/handson-delight/pull/57)).
- A crafting recipe of another mod that takes the same things as a cutting board dish is made in the crafting grid, and [Polymorph](https://www.curseforge.com/minecraft/mc-mods/polymorph) no longer offers the dish there.
- The recipe book's faded icons, wells and tab edges no longer flicker under shader packs such as Complementary. Thanks to jayvie2007 ([#48](https://github.com/Pocky-l/handson-delight/pull/48)).

## [1.7.0+1.21.1] - 2026-11-23
### New
- [Extra Delight](https://modrinth.com/mod/extradelight)'s chiller is a station: an ice box whose doors swing open, with a mold on its shelf, ice in its chest and a drip pan; it needs Extra Delight 2.7.2 or newer.

### Fixed
- The ovens of [Cultural Delights](https://modrinth.com/mod/cultural-delights) and [Extra Delight](https://modrinth.com/mod/extradelight) no longer sit with a full tray that never bakes: a dish left over from the last bake goes to the cook, and the new one bakes.

## [1.6.2+1.21.1] - 2026-11-22
### Changed
- Needs [Diegesis](https://www.curseforge.com/minecraft/mc-mods/diegesis) 1.0.0-beta.16: stations out of view cost far less, and closing another mod's screen opened over a station, such as a [QuestLog](https://modrinth.com/mod/questlog) quest popup, no longer locks the player ([#51](https://github.com/Pocky-l/handson-delight/issues/51)).

### Fixed
- A milk or honey bottle that a recipe takes goes into the kettle or keg again instead of being poured, as for [Gensokyo Delight: Youkai's Feasts](https://modrinth.com/mod/gensokyo-delight-youkais-feasts)'s tea mocha.

## [1.6.1+1.21.1] - 2026-11-20
### Changed
- The recipe book has a new cover and paper, drawn by Catalyst.
- Needs [Diegesis](https://www.curseforge.com/minecraft/mc-mods/diegesis) 1.0.0-beta.14.

### Fixed
- [Farmer's Respite](https://modrinth.com/mod/farmers-respite-unofficial-port)'s kettle takes milk or water again once its drink is poured out at the station, and a bucket used on it no longer jerks the camera towards the kettle and back ([#31](https://github.com/Pocky-l/handson-delight/issues/31), [#44](https://github.com/Pocky-l/handson-delight/issues/44), [#45](https://github.com/Pocky-l/handson-delight/issues/45)).
- [Brewin' and Chewin'](https://modrinth.com/mod/brewin-and-chewin)'s keg shows how warm it is at the station before anything is put in, and while what is in it makes nothing.

## [1.6.0+1.21.1] - 2026-11-19
### New
- [Extra Delight](https://modrinth.com/mod/extradelight)'s mixing bowl, vat, melting pot and oven are stations: stir with the spoon, age in stages under the lid, melt chocolate, bake in its pans.
- [Sable Trees](https://www.curseforge.com/minecraft/mc-mods/sable-trees)' chopping block is a station: food is cut along its marks and an axe splits a log like a pie.
- [Cooking for Blockheads](https://modrinth.com/mod/cooking-for-blockheads)'s oven is a station: food bakes on its rack, fuel goes in at the fire, and it bakes Farmer's Delight's campfire dishes too.
- [Hearth and Harvest](https://modrinth.com/mod/hearth-and-harvest)'s keg, big keg and cask are stations: drinks ferment under the lid and age sealed in the cask ([#28](https://github.com/Pocky-l/handson-delight/issues/28)).
- [Twilight's Flavor & Delight](https://modrinth.com/mod/twilight-delight)'s maze stove is a station, and Twilight food still grills twice as fast on it.
- [Trail&Tales Delight](https://modrinth.com/mod/trailtales-delight)'s mud stove is a stove station.
- The recipe book can be searched, shows only what you can make now on a switch, and keeps a tab of the dishes made lately.
- A click on a thing that goes in opens its own recipe, when the book has one.

### Changed
- The book's pages turn with Page Up and Page Down, Home and End, or a held click on either half of the page's foot.
- The book's foot shows the page out of how many, each tab opens where you left it, and dishes you can make come first.
- Tabs are named under the cursor, an empty tab is hidden, and a long row of tabs scrolls with the mouse wheel or the arrows at its ends.
- At the ovens of Extra Delight and Cultural Delights a right click lays one thing, the pan comes from your inventory, and a finished set goes in by itself.

### Fixed
- A keg's tap no longer hangs the server when [Brewin' and Chewin'](https://modrinth.com/mod/brewin-and-chewin)'s output slot is full. Thanks to LeDok ([#39](https://github.com/Pocky-l/handson-delight/pull/39)).
- [More Delight](https://modrinth.com/mod/more-delight)'s fried egg no longer cooks on into an omelette in the skillet or on the stove ([#33](https://github.com/Pocky-l/handson-delight/issues/33)).
- A full cooking pot, keg or kettle takes what its dish still needs ([#34](https://github.com/Pocky-l/handson-delight/issues/34)).
- [Gensokyo Delight: Youkai's Feasts](https://modrinth.com/mod/gensokyo-delight-youkais-feasts)' flask fills at its tank and kettle, and its sauce flasks work at its cuisine board ([#33](https://github.com/Pocky-l/handson-delight/issues/33)).
- The cutting board takes what a dish needs in any order.
- [JEI](https://modrinth.com/mod/jei) showed the cutting board's dishes in the crafting table as well.
- [Farmer's Respite](https://modrinth.com/mod/farmers-respite-unofficial-port)'s kettle could keep 250 mB that would not pour out ([#31](https://github.com/Pocky-l/handson-delight/issues/31)).
- A milk bucket on the cooking pot makes [Brazilian Delight](https://modrinth.com/mod/braziliandelight)'s milk pot again.
- In a LAN game, a guest who turned the cutting board off can craft its dishes in the crafting grid again.
- Switching quickly between neighbouring stations no longer breaks the recipe book.
- With Trail&Tales Delight, stone lies down on the cutting board again to be broken with a pickaxe.

## [1.5.0+1.21.1] - 2026-11-15
### New
- [Cultural Delights](https://modrinth.com/mod/cultural-delights)' oven is a station: lay the food on its tray, shut
  the door and watch it bake through the grate.
- Cultural Delights' vat is a station: pour, drop the ingredients in, close the lid and draw the drink with a bottle.
- [Farmer's Respite](https://modrinth.com/mod/farmers-respite-unofficial-port)'s kettle is a station: lift the lid, pour
  the water in, drop the leaves in and pour the tea from the spout. `kettle_time` in the config sets how long it brews.
- [Gensokyo Delight: Youkai's Feasts](https://modrinth.com/mod/gensokyo-delight-youkais-feasts): its kettle, cuisine
  board, iron pots, stockpot, steamer and fermentation tank are stations.
- Youkai's Feasts' hint squares beside its blocks are hidden; `youkai_hints=true` in the config brings them back.
- [Barbeque's Delight](https://modrinth.com/mod/barbeques-delight-forge)'s grill and ingredients basin are stations: turn and season the skewers, thread them
  from the basin.
- [Farmer's Spell 'n Spell Book](https://modrinth.com/mod/farmers-spell)'s alchemist pot is a station, and a scroll of
  [Iron's Spells 'n Spellbooks](https://modrinth.com/mod/irons-spells-n-spellbooks) hung on it unlocks its dishes.
- [Chopper's Delight](https://www.curseforge.com/minecraft/mc-mods/choppers-delight)'s decorated cutting board works like any other board.
- [Dungeons Delight](https://modrinth.com/mod/dungeons_delight)'s dungeon stove is a station.
- The recipe book can be resized and moved; a right click on its cover puts it back.

### Changed
- The recipe book opens almost twice as fast and opens at the recipe you picked last.
- The first click on a recipe in the book shows its page, the second lays it out from your inventory.
- The mouse wheel turns the book's pages, and its items show their names under the cursor.

### Fixed
- Raw chicken stayed whole on the cutting board with [PizzaCraft](https://modrinth.com/mod/pizzacraft).
- [Christmas Delight](https://modrinth.com/mod/christmas-delight)'s milk dishes could not be cooked at all.
- KubeJS and [CraftTweaker](https://modrinth.com/mod/crafttweaker) recipe changes reach the cutting board.
- [Brewin' and Chewin'](https://modrinth.com/mod/brewin-and-chewin)'s keg and the cooking pot missed recipes that need two of the same item.
- Long ingredient lists ran off the book's page; they scroll now.
- The recipe book was hidden behind nearby blocks on some Macs ([#9](https://github.com/Pocky-l/handson-delight/issues/9)).
- A water bottle used at the cutting board gives back its glass, and [InvMove](https://modrinth.com/mod/invmove) no longer walks you away
  from a station ([#27](https://github.com/Pocky-l/handson-delight/issues/27)).
- Players without the mod lost the cutting board's dishes from their recipe book on join.
- The cutting board opens facing you from any side, and the knife stands right under the cursor.
- Many smaller fixes at the stations, and they cost less each frame.

## [1.4.1+1.21.1] - 2026-11-14
### New
- Modpacks can put any craft together on the cutting board: add its result to the item tag
  `handson_delight:assembled`, and every shaped or shapeless craft of it, from any mod, datapack or
  [KubeJS](https://www.curseforge.com/minecraft/mc-mods/kubejs) script, is made on the board. Before, the tag only
  worked for the recipes of Farmer's Delight and its addons. How to do it, and how to add recipes for the other
  stations, is in the README, under "Modpacks".
- Everything Farmer's Delight cuts on its board is worked at the cutting board now, not only food: logs and wood,
  flowers, stone and bricks, clay and gravel, doors, boats and carts with a chest, leather armour and saddles. Each tool
  has its own stroke: the axe strips a log down its side and splits wood with a swing, the pickaxe cracks stone with a
  few blows, the shovel digs a lump of clay smaller with each shovelful, the hoe hooks the chest off a boat and pries it
  away, the shears snip along their line. The book lists them after the kitchen's cuts.

### Changed
- Blocks lying on the cutting board (a pumpkin, a melon, a log) are drawn smaller, so the tool over them stays in sight.
- Drawing a drink at [Brewin' and Chewin'](https://modrinth.com/mod/brewin-and-chewin)'s keg is a small pleasure
  now: the tankard comes under the tap the moment you click, tipped in, the drink runs into it and rises as it is set
  upright, a beer's head of foam builds up to the rim, the last drops fall, and the full tankard goes back to your hand
  or your inventory. With Shift the tankards come one after the other.
- Each of the keg's drinks looks like itself: beer golden under a head of foam with bubbles rising, stout nearly black,
  vodka clear, egg grog thick and creamy, grenadine glittering. While a beer brews, a yeast head grows on it and
  settles brown before it is done.
- The keg comes shut, as it stands: click its lid to lift it off and lean it against the keg's side, click it again
  to put it back. Things go in at the top only with the lid off, and a brew ferments only under its lid, as a real one
  is kept shut; the last one to leave puts the lid back. A recipe picked in the book takes the lid off by itself.
- A working brew lets off its gas now and then, at the station and to whoever passes by: the lid knocks up, foam fizzes
  out along its seam with a soft blub, foam beads at the tap; a quiet keg is one that is too cold or too warm to work.
  Meat and fish curing in a dry keg breathe a thin warm wisp instead, and lie on slats across its top.
- The keg's badge shows what it makes, how warm the keg is against what the recipe takes, how far it has fermented and
  the minutes and seconds left; with a drink in the keg, how many servings there are. When something is done it swells
  with a chime and glints.
- A bucket or bottle is tipped over the keg's rim and pours in; things dropped in splash in the drink's own colour and
  send rings across it. Its walls are one pixel thick with an inside of their own, and a full keg is filled three
  quarters up, so the drink no longer brims at the lid. Water looks dark and clear as in wood, honey deep amber. The
  camera looks at the keg from three quarters, with the tankard under the tap in view.
- The recipe book comes in shut and opens before your eyes, and its pages are laid out evenly: the list in the middle
  of its page, what a dish is served in and how long it takes centred at the foot, on one line with the page arrows.

### Fixed
- The keg and the skillet look the same at the station as in the world: they no longer light up as you come, nor
  blink or show twice as you come and go.
- A click on the recipe book picks what is under the cursor also near the outer edges of its pages, which rise a
  little, instead of the dish above or below it.
- With [Sodium](https://modrinth.com/mod/sodium) 0.5.11, using a station next to a lit stove or a campfire could crash
  the game with "does not implement interface VertexBufferWriter".

## [1.4.0+1.21.1] - 2026-11-13
### New
- [Brewin' and Chewin'](https://modrinth.com/mod/brewin-and-chewin)'s keg opens as a station, lying or standing: its
  lid swings open on the liquid, a bucket or bottle pours in at the opening, the ingredients float while it ferments and
  the liquid takes the drink's colour. Its badge shows how warm the keg is and how warm the recipe wants it. Draw drinks
  at the tap, one or, with Shift, as many as there are. Its recipes are in the book, with their liquid, warmth and time.
- [Miner's Delight](https://modrinth.com/mod/miners-delight)'s copper pot opens as a cooking pot station: four
  ingredients, stirred as one batch, its soups served two copper cups a serving.
- Cooking times in the config: `cooking_pot_time`, `skillet_time` and `stove_time` in
  `config/handson_delight.properties` make food take longer (`2.0` twice as long) or shorter (`0.5` half) at the pot,
  the skillet and the stove. The pot follows it whether you stir or leave it alone, and the recipe books show the new
  times.
- [Barbeque's Delight](https://modrinth.com/mod/barbeques-delight-forge)'s kebab wrap, kebab sandwich
  and bibimbap are put together on the cutting board, with pages in its book. They keep the seasoning of the skewers
  that went into them.
- [Dungeons Delight](https://modrinth.com/mod/dungeons_delight)'s monster pot opens as a cooking pot station, in its
  own look: stir its monster food as one batch, with stars, its own recipes in the book. A spawner or its own fires
  heat it, as in Dungeons Delight.
- [Chopper's Delight](https://modrinth.com/mod/choppers-delight)'s cutting boards of every wood open as the board
  station, each in its own wood: cut, put dishes together and stick tools in as on Farmer's Delight's board. Its
  decorated board keeps its own use.
- Stick a tool into the cutting board at the station: hold a knife, a sword or an axe on the cursor and Shift + click the
  bare board. A click takes it out again, and food you put on the board takes it out into your inventory.
- A knife in your off hand cuts at the board, as a knife in your inventory does.
- With [Modest Meals](https://www.curseforge.com/minecraft/mc-mods/modest-meals) its sandwiches, salads, wraps, rolls,
  pies, cakes, pizzas and milkshakes are put together on the cutting board, as Farmer's Delight's burgers are: lay the
  bread, bowl or crust first, then the fillings, and the bread on top of a sandwich. Its hamburger, apple pie and the
  other dishes it makes of set fillings have pages in the board's book. The crafting table no longer makes its meals.

### Changed
- Going to a station and back is quicker and smoother: the camera sets off at once and lands softly, the recipe book
  and the pot's badge grow in as it arrives and go as you leave, instead of popping up and vanishing.
- The stations' recipe book is a cookbook of its own: green cloth covers with brass corners, gilt bands on the spine and
  a pot on the front, pages of fresh paper that fill the book with an even margin, and a frayed ribbon to close it.

### Fixed
- Recipe viewers such as [EMI](https://modrinth.com/mod/emi) show names for this mod's item tags, such as "Foods Cracked
  Open", instead of raw ids like `#handson_delight:cracked`.
- A right click on the cutting board with a knife no longer puts the knife on your cursor: it stays in your hand and
  shows over the food, so the first click cuts.
- A right click on the board with food lays it where a click at the station would: as the next layer of a dish being
  put together, or in place of a finished dish or a tool stuck in the board, which go to your inventory. Anything the
  board cannot use stays in your hand.
- A right click on the stove with a knife, a bowl or food that is not grilled opens the station instead of doing
  nothing, so you can go over from the board to the stove with the knife in hand.
- On Fabric the stations open on structures that [Sable](https://modrinth.com/mod/sable) moves, such as builds of
  [Sable Beyond](https://modrinth.com/mod/sable_beyond), instead of Farmer's Delight's menus.
- With [Vanilla Delights](https://modrinth.com/mod/vanilla-delights) the soup shows in the pot at the station again, in
  plain and dyed pots.
- With [Shadow Drop](https://modrinth.com/mod/shadow-drop) the pictures in the stations' recipe books stay in their
  places, without shadows over the pages.
- In windows narrower than 16:9, such as 4:3 or a game snapped to half a screen, the stations show their whole recipe
  book instead of cutting it off at the side.
- Food whose data a mod changes all the time, such as
  [FFFood Spoilage and Preservation](https://modrinth.com/mod/fffoodspoilageandpreservation) ageing it every second, no
  longer flies into your inventory with "+N" again and again while you work at a station.
- Things that are cut with a knife into what meals are served on are cut at the board, with their marks and a page in
  its book: [Fright's Delight](https://www.curseforge.com/minecraft/mc-mods/frights-delight)'s bone becomes the shards
  for its kebabs.
- Picking a dish in the board's book no longer takes the food lying there to be cut when the rest of the dish is not
  in your inventory.
- A right click on a dish being put together takes its top layer back, also when the dish is complete. A stack whose
  recipe does not take what lies there is no longer shown as ready, so a click gives its layers back.
- A knife carved into the board and taken off at the station no longer leaves the board stuck: the station opens on it
  again and food put there can be cut.
- [Real Camera](https://www.curseforge.com/minecraft/mc-mods/real-camera) and
  [Leawind's Third Person](https://www.curseforge.com/minecraft/mc-mods/leawind-third-person) no longer turn the
  stations' camera away: you see the pot, the board, the skillet and the stove as without them.
- Food a hopper or a pipe brings into the cooking pot while you stand at it cooks by itself, as it does when you are
  away. Only what you put in at the station waits for the spoon.
- Players whose game has no Hands-On Delight can get the food laid on a stove at the station: when they use the stove,
  Farmer's Delight takes it over, cooks it and throws it off the grill as usual.
- With the skillet station turned off in the config, food put into a skillet at the station before cooks the Farmer's
  Delight way instead of waiting for a toss.
- The stoves of [End's Delight](https://www.curseforge.com/minecraft/mc-mods/ends-delight) and
  [My Nether's Delight](https://www.curseforge.com/minecraft/mc-mods/my-nethers-delight) no longer puff dark smoke
  over the food while you grill at them.
- With [Modest Meals](https://www.curseforge.com/minecraft/mc-mods/modest-meals) the cooking pot takes at the station
  whatever its meals are made of, such as smoked ham for a soup or fruit and sugar for jam, and a pot of its meals
  cooks as one batch like any other dish.

Needs [Diegesis](https://www.curseforge.com/minecraft/mc-mods/diegesis) 1.0.0-beta.8.

## [1.3.0+1.21.1] - 2026-11-11
### New
- The stations work on the flying ships of [Create Aeronautics](https://modrinth.com/mod/create-aeronautics): the pot, the board, the skillet
  and the stove open there instead of Farmer's Delight's menus, and the camera and the food stay with the ship as it
  flies and turns.
- Milk and other drinks are poured as a hand would: the bottle or bucket tips over the pot and the liquid runs out in a
  stream that colours the soup. On the board honey and milk lie on the food in drizzled lines.
- Eggs are knocked on the rim of the pot or the skillet, or on the board beside the food. Sugar, cocoa and the like are
  shaken out over the soup.
- Milk, eggs, sugar and the rest of what sinks into the cooking pot can be taken back out: click the soup with an empty
  hand, off the floating food. The container dips into the soup and comes back to you full, milk in its bucket.
- Food done in the skillet glows in a steady beat and steams until you take it, so you see at a glance that it is ready.
- The pot's dish and stars stay in sight over its walls and the blocks beside it, and the first thing put in floats
  across from the spoon.
- Food fried or grilled at the stations is cooked by Farmer's Delight's own skillet and stove, so mods that add to their
  cooking work at the stations too: [Project MMO: Farmer's Delight Compat](https://modrinth.com/mod/project-mmo-farmers-delight) experience,
  [Quality Food](https://modrinth.com/mod/quality-food) quality, [Create: Central Kitchen](https://modrinth.com/mod/create-central-kitchen)
  and others.

### Fixed
- Showing a dish made on the cutting board in [JEI](https://www.curseforge.com/minecraft/mc-mods/jei) no longer crashes
  the game with older JEI versions, which many modpacks keep.
- [EMI](https://www.curseforge.com/minecraft/mc-mods/emi) no longer stops with "EMI experienced a critical error" in big
  modpacks.
- A broken recipe in another mod or a datapack no longer stops the game or the server from loading recipes.
- More than a stack of rice in the cooking pot cooks. The pot keeps one stack and gives the rest back.
- Stirring food that was left to cook alone in the pot no longer finishes the whole batch in a few seconds, and a batch
  you walk away from keeps the time it has cooked. A pot holding more than a stack of soup no longer gives a free serving.
- Buckets and bottles emptied into the pot after you walked away land beside it, as in Farmer's Delight, and ingredients
  your stars saved stay in the pot for you.
- Picking a dish in the board's book grows it from what already lies on the board, such as a cheeseburger over
  hamburgers. Ingredients that stack to fewer than sixteen no longer make oversized stacks there.
- The board's recipe book keeps its tabs on the page with many addons: one tab for every tool besides the knife.
- The skillet no longer stops moving when the pan goes down to three pieces while one is still landing.
- Food laid on the stove by hand comes off the grill when the stove station is turned off or the mod is removed. The
  stove's recipe book no longer shows the fried egg, which falls through the grill.
- The knife and the bowl the stations offer from your inventory are see-through again instead of solid.
- `config/handson_delight.properties` keeps its values when saved in another encoding, and takes yes/no, on/off and 1/0.
- With [Vanilla Delights](https://modrinth.com/mod/vanilla-delights)' dyed pots the cooking pot keeps its colour and no
  longer shows a second spoon and a floor over the soup.
- Food on the cutting board, the skillet or the stove no longer shows twice when another mod draws these blocks itself.
- On Fabric it asks for [Fabric API](https://modrinth.com/mod/fabric-api) 0.116.2 or newer, without which Farmer's
  Delight Refabricated crashes on start.

Needs [Diegesis](https://www.curseforge.com/minecraft/mc-mods/diegesis) 1.0.0-beta.7.

## [1.2.0+1.21.1] - 2026-11-10
- Food the knife cuts lies down to be cut again, even when a dish could start from it. With some addons bread, dough,
  chorus fruit or peppers went onto a sandwich pile and could not be cut; now the dish starts when its next layer goes
  on top.
- A knife clicked on a dish in the making stays in your hand instead of jumping onto the pile.
- [Farmer's Delight](https://www.curseforge.com/minecraft/mc-mods/farmers-delight) addons work at the stations: addon pies and cakes are cut in wedges, dough
  in strips, liquids are poured and eggs cracked. The stoves of [End's Delight](https://www.curseforge.com/minecraft/mc-mods/ends-delight) and
  [My Nether's Delight](https://www.curseforge.com/minecraft/mc-mods/my-nethers-delight) open as stations, the pot still cooks a batch with
  [Autochef's Delight](https://www.curseforge.com/minecraft/mc-mods/autochefs-delight), and [Pizza Delight](https://www.curseforge.com/minecraft/mc-mods/pizza-delight)'s rolling pin rolls dough on the
  board. Crafts made of ingots, gems or obsidian stay in the crafting table.
- The camera no longer ends up inside wall cabinets, a low ceiling or a wall over a station.
- A resource pack that remodels the cooking pot ([Excalibur](https://www.curseforge.com/minecraft/texture-packs/excalibur))
  no longer gives it a second spoon and a floor over the soup. The pack's textures stay.
- Food that a 3D item resource pack turns into a model lies flat on the board, the skillet and the stove and gets its
  cut marks.
- [Armourer's Workshop](https://www.curseforge.com/minecraft/mc-mods/armourers-workshop) skins no longer turn invisible after cooking.
- Joining a world on Fabric no longer crashes.
- Needs [Diegesis](https://www.curseforge.com/minecraft/mc-mods/diegesis) 1.0.0-beta.6.

## [1.1.0+1.21.1]

- Plated meals and salads are made on the cutting board instead of the crafting table: put the bowl down, then what
  goes into it. A salad is tossed in the bowl; bacon and eggs, a steak or a fish is laid in its place.
- So are the rest of Farmer's Delight's food crafts. The kelp roll is rolled up, cod and salmon rolls are pressed onto
  their rice, a barbecue stick is skewered from the tip down, a melon popsicle freezes on its stick, a sandwich or a
  burger is closed with the top half of its bread and a mutton wrap is rolled. Dough, pie crust, cookies and the cake
  start from wheat and are kneaded, pies go into their crust, melon juice into its bottle. The five feasts are laid out
  in their bowl.
- Milk, honey and water are poured over the food instead of lying on it in their bucket or bottle, which goes back to
  you. Eggs are cracked open. Dough from water keeps the water.
- The cutting board cuts food along its own length: a kelp roll into even round slices, a fish into steaks, never
  lengthwise. Pies and cakes are cut in wedges through the middle, dough in strips. Food takes as many cuts as the
  pieces it falls into: one for beef or a cabbage, two for a kelp roll or a ham, three at most.
- An egg goes into the skillet cracked, with a clear white that turns white as it fries, never in its shell. It fries
  sunny side up: no toss needed, it is done in the time both sides of other food take. The
  stove's grill does not take eggs: they belong in the skillet. Other food on the skillet and stove takes on the colour
  it cooks to, so kelp darkens green and a potato turns golden.
- In the cooking pot, milk is poured in and colours the soup, an egg is cracked into it, and sugar, cocoa and ink
  dissolve instead of floating whole. A soup shows egg ribbons and grains of rice, never slices of eggshell, sugar or
  bone. The empty bucket or bottle goes back to you instead of dropping beside the pot.
- Item tags under `handson_delight` let modpacks say how their food is cut, poured, cracked or dissolved.
- A dish picked in the board's recipe book is laid from your inventory, one at a time or sixteen with Shift.
- The board's recipe book has tabs: everything, dishes only, or cuts only. It remembers your choice.
- The stove opens as a station too: lay up to six pieces on its grill, and each one smokes when its lower side is done.
  Click it to turn it over; once both sides are done it waits on the grill until you take it. Food put on by sneaking
  cooks the Farmer's Delight way.
- The recipe book is drawn with smooth edges instead of jagged steps.
- The recipe book shows its page arrows again, and the food on its pages is as bright as in the inventory.
- Two quick presses of A or D go two stations on at once; the recipe book flies along.
- A dish picked in the recipe book no longer appears in the station at once: its ingredients jump in from you one
  after the other, into the soup, onto the board and into the pan. A stack put into the pan does the same.
- With an empty hand over a finished soup, a bowl from your inventory shows over it: click to scoop a serving, Shift to
  scoop all you have bowls for.
- With an empty hand over food on the cutting board, a knife from your inventory shows over it: click on the mark to
  cut. The knife stays in your inventory.
- What you get at a station shows how many came, "+1" or more, as it goes into the inventory.
- The skillet tells you how the food is doing. The sizzle grows as the side on the pan browns. When that side is done
  the fat pops, the food gives a little jump and the handle is outlined until you toss it. A done batch settles with a
  last deep sizzle and a crackle of the fire.
- Food put into the skillet quickly no longer lands on top of another piece: every piece finds its place, and those
  already there move over.
- The oil in the skillet seethes amber instead of pale green, finished salads no longer throw green crumbs, and the
  sparkle over finished food is golden instead of green.
- Needs [Diegesis](https://www.curseforge.com/minecraft/mc-mods/diegesis) 1.0.0-beta.4.

## [1.0.0+1.21.1]

Hands-On Delight on Minecraft 1.21.1: NeoForge with Farmer's Delight, and Fabric with Farmer's Delight Refabricated. Everything
1.0.0 does on 1.20.1 works the same way here: the cooking pot, the cutting board, the skillet, the recipe books, the
config and the recipe viewers. Needs Diegesis 1.0.0-beta.3 for 1.21.1.

## [1.0.0+1.20.1]

The first full release, with everything from the beta: the cooking pot, the cutting board and the skillet of
Farmer's Delight open right in the world.

- Cooking pot: put food into the water, take the spoon and stir by moving the mouse, then ladle the soup out with a
  bowl. Everything in the pot cooks as one batch, sixteen servings in about 27 seconds. Stir in wide, steady rounds to
  earn up to three stars and extra servings.
- Cutting board: lay food down and chop on the dashed marks with the knife in hand, sixteen at a time. Sandwiches,
  burgers and wraps are stacked on the board layer by layer instead of being made in the crafting table.
- Skillet: up to sixteen pieces fry side by side. Toss the pan by its handle to turn them over. Hot oil seethes under
  the food and a finished side smokes.
- A recipe book next to each station shows what you can make now and puts the ingredients in with a click.
- A pot and a board side by side are one kitchen: A, D or the arrow keys move the camera between them.
- Hoppers, pipes, autocrafters and players without this mod keep Farmer's Delight's own cooking and crafting.
- JEI, EMI and REI show sandwiches on the cutting board.
- `config/handson_delight.properties` turns off each station, the crafting table change and the required stirring.
  Each player can hide the recipe book there.
- Forge, and Fabric with Farmer's Delight Refabricated.

## [0.1.0-beta.1+1.20.1]

First beta.
