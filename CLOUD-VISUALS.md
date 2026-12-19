# Penguin Café: visuals work (cloud)

Only the look of the mod is worked on here. The Java code (`src/`), recipes and data are built, tested and installed
on the owner's PC; do not change them here.

- `art.py` draws every texture in code with Pillow (`pip install pillow`): `python art.py` writes
  `resources/assets/penguincafe/textures/...`. The coffee cake and glazed ham are recolours of Farmer's Delight
  textures kept in `refs/fd/`.
- `res.py` writes block/item models, blockstates and lang (`python res.py`). Block models are Minecraft JSON models.
- `preview.py` draws block models in a 3/4 view: `python preview.py out.png moka_pot cezve cezve_full penguin_cafe_table`.
- `sheet.py` draws a contact sheet (each texture big, then at 1x and 2x in a slot): `python sheet.py out.png 8 'item/*' mob_effect/jitters`.
- `pictures/before-after-brew4.png` compares every item and effect icon with brew.3; `pictures/showcase-brew4.png`
  shows the blocks (preview.py) with drinks on the café table.
- Animated items (`save_strip`/`animate_steam` in art.py) are vertical 16x16-frame strips with a `.png.mcmeta`; sheets
  show frame 1, `pictures/animated-brew4.gif` plays them: steam on seven hot drinks, twinkling sparkles on hers and his.
- `pictures/before-after-brew6.png` compares the items and icons changed in rounds 24-30 with brew.5 (her four teas with how they were first drawn) (big, then on the dark hotbar
  and the inventory grey); `pictures/art-sheet-brew6.png` is the item contact sheet after them.
- `pictures/before-after-brew11.png` compares what rounds 31-36 changed with rounds 24-30 (the cezve model at the
  bottom); `pictures/art-sheet-brew11.png` is the item and effect icon contact sheet after them.
- `pictures/before-after-brew12.png` shows rounds 37-43: the redrawn items before and after, then every frame of the
  new animations (items, the cezve's coffee and three effect icons).
- `pictures/before-after-brew13.png` shows round 46: the Penguin Affogato's blink and the Greek Frappé's ice glints, every
  frame. Rounds 44-45 are the barista penguin's café life, in `src/dev/penguincafe/PenguinBarista.java` and
  `client/CarryClient.java` (Ricardo allowed src/ changes for the barista only).
- `pictures/before-after-brew13b.png` shows round 48: the Café Bombón's turning swirl and spoon glint, the Dalgona's ice
  glints, then round 49's gold thread over the Espresso Ink, every frame. Round 47 is barista life again (rain shake, cheering your pour).
- `pictures/before-after-brew14.png` and `pictures/frames-brew14.png` show rounds 50 and 52: the Barista's Grimoire's
  drifting steam and gold glint, the sizzling Coffee-Rubbed Steak, syrup running down the Mocha Pancakes, the cascara
  husks drifting in the Cascara Tea. Rounds 51 and 53 are barista life (a warm glow and a sleepy barista at night; a
  fanfare when a Masterwork cup reaches the table).
- `pictures/frames-brew14b.png` shows round 54: light sliding over the Espresso Brownie, the Coffee-Glazed Ham's glaze
  and the Dark Roast Beans, every frame. Round 55 is barista life: a morning stretch at the pot once a day.
- Round 56 fixes round 53: the Masterwork fanfare now plays when any Masterwork cup is set on a café table (a
  pot's own cups are always plain, so the old check in the barista's delivery could never fire).
  On claude/brew10 it was cherry-picked on top of brew.10 (Dec 19); the PC's own barista check (Penguin Pals'
  job() read by reflection, brew.7) is kept beside it, so both behaviours stand.
- Round 57 (claude/brew10, art9.py): the brew.9 magic cups lit from the left like the older café cups, their outlines a
  dark shade of what they border instead of near-black, a lit rim with the crema or foam inside it on the espresso cups
  and mugs, a streak of light down the glasses. `pictures/before-after-brew15.png` (six of them) and
  `pictures/magic-cups-brew15.png` (all 23 beside his, hers, the moka espresso and the mocha).
- Round 58: the Inspired effect icon redrawn by art9.py (magic9.py now leaves it alone): a café cup like Perked Up's,
  its steam rising into a pulsing golden star, 8 frames. `pictures/before-after-brew15b.png`, `pictures/frames-brew15b.png`.
- Round 59: five magic cups get a touch of their own (art9.py TOUCHES): his Frostpeak Frappé's ice glints in turn, a
  bolt flickers in the Thunderhead Shot's steam, the Cinder Roast's rune glows like an ember, gold runs over the
  Archmage's Latte's cream, the Abyssal Black Brew's star brightens and fades. `pictures/frames-brew15c.png`.
- Round 60: a Masterwork look (`src/dev/penguincafe/MasterworkLook.java`, visuals only): when a Masterwork cup or
  dish is finished, gold light winds up round the drinker from the feet to the chest for 1.5 seconds, staying below
  the camera; a Masterwork dish also gets a soft bell and gold sparks (cups already have Treat's chime and sparks).
  `pictures/masterwork-look-brew15.png` draws its path beside the eye height.
- Round 61 (barista life, PenguinBarista.java): when you drink near a penguin, a magic coffee makes it flap as runes
  drift to it with a soft chime; his Frostpeak Frappé makes it shiver in a puff of snow; her Cosmic Latte now gets the
  petals and heart like her teas. `pictures/barista-reactions-brew15.png` shows a cup of each kind.
- Round 62: five more magic cups get a touch of their own (art9.py TOUCHES): moonlight glides down the Moonlit Mana
  Latte's glass, an ember rises from the Phoenix Flat White, a wave of light rolls over the Siren's Sea Salt Latte,
  fairy dust twinkles on the Fairy Ring Frappé, the Wyrmfire Espresso's rune flickers. `pictures/frames-brew15d.png`.
- Rounds 63-64 (barista life, PenguinBarista.java and client/CarryClient.java): finishing a Masterwork cup or dish
  makes every penguin within 6 blocks turn, flap, hop and sparkle gold with one chime; a barista carrying a magic
  coffee trails runes and a Masterwork cup glints gold in its flippers. Sketch: `pictures/barista-cheer-brew15.png`.
- Round 65 (art9.py rewritten for the cups; his "make the magic coffee icons different and better"): every magic cup
  has its own vessel (demitasse, teacup, mug, cappuccino bowl, stein, tumbler, tall glass, Irish glass, frappé cup with
  a dome and straw, takeaway cup, mason jar), its own cup colour and its own symbol (star, bolt, crescent, halo and
  cross, mana drop, flame, eye, wings, scales, leaf, fangs, moon, shell, snowflake, mushroom, clock, rune...), lit from
  the left with outlines in a dark shade of what they border. Touches of their own: a halo over the Sanctified
  Macchiato, embers off the Cinder Roast and Phoenix, his Frostpeak's ice glinting, a storm flash, moonlight, a wave,
  fairy dust, shadow drifting off the Shadowstep, gold over the Archmage's cream. Rounds 59 and 62's touches now live
  in extras(). `pictures/before-after-brew15e.png` (all 23), `pictures/frames-brew15f.png` (six of them animated).
- Round 66: those touches made to show: the halo floats higher, embers rise above the steam, the storm flash is a
  bigger bolt, his Frostpeak's ice glints where the snowflake doesn't cover it. Same two pictures, redrawn.
- Cloud game screenshots from round 66 on: a client under Xvfb (scratch harness, not shipped) puts every cup in an item
  frame on a wall and films the Masterwork look and the penguins' cheer; pictures in `pictures/game-*.png`.
- Round 67: the Masterwork look's gold motes are bigger (size 1.0), since in the game they were hard to see.
- Round 68: the penguins' Masterwork cheer throws small gold motes and a glint instead of the big orange wax stars seen in the game.
- Round 69: the same gold for a Masterwork dish's sparks and for a carried Masterwork cup's glint (was orange wax).
  `pictures/game-cheer-before-brew15.png` and `game-cheer-after-brew15.png` show the cheer before and after in the game.
- Round 70: the three espresso cups (Arcane Espresso, Thunderhead Shot, Golem's Grind) a row taller and a pixel wider,
  so they hold their own beside the mugs on the wall. `pictures/before-after-brew15g.png`, `game-cups-wall-brew15.png`.
- `pictures/` holds the last contact sheets and two in-game screenshots (`test-blocks-brew3.png`, `test-table-brew3.png`).

Rules: Minecraft pixel art at 16x16 (effect icons 18x18), readable at item size; outlines take a darker shade of what
they border; her drink (Cosmic London Fog) is cosmic/astral (lilac, starry), his (Caramel Magic Latte) is caramel and
violet sparks. Check every change on a contact sheet and with preview.py before committing. Keep item/texture names
the same (the code refers to them). Commit art.py/res.py/preview.py together with the textures/models they produce.

brew.4 branch, beyond the visuals (asked for in the cloud, not yet built or tried in game): five more coffees from the
Cooking Pot (`pumpkin_spice_latte`, `greek_frappe`, `cafe_cubano`, `yuanyang`, `espresso_romano`, with Barista recipes for
the penguins) and more for a better Barista in `Treat.levelBonus` (Good: +food, Fine: settles the Jitters, Masterwork: the
cup's main effect shared at half length with players within 8 blocks). Build and test these on the PC before release.

Teas for her (branch claude/teas-for-her, on claude/visuals-brew6; asked for in the cloud, built and loaded on a test
server with Pam's HarvestCraft 2, not yet tried in game): `starlit_chai`, `aurora_matcha_latte`, `nebula_rose_tea`,
`twilight_butterfly_pea_tea`. Teas like her London Fog (no Perked Up, never the Jitters), each a Cooking Pot recipe and a
Barista recipe at the counter; `pictures/teas-for-her.png` is their contact sheet.
