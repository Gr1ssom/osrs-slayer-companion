# Cannon numbers per location

Data for `cannonSpeedFactor` and `cannonballsPerHour` in `src/main/resources/com/slayercompanion/locations.json`.

## Rules

- `killSpeedFactor` is the no-cannon value. Single-combat: 1.0. Multi-combat crowd: 1.2 (burst/chin/barrage), 1.3 for 40+ spawns,
  existing non-cannon multi spots unchanged (Smoke Dungeon 1.4, Catacombs 1.2). Multi-combat few-spawns: 1.0. Bosses and sub-1.0 spots unchanged.
- `cannonSpeedFactor` replaces `killSpeedFactor` when cannoning (it is the whole multiplier, not a bonus on top). Set only on "Cannon allowed" spots, from the wiki Slayer task location tables (spawns, multicombat, cannonable):
  - multi-combat, dense (14+ spawns, low/mid HP): 1.7-2.2, 800-1,200 balls/hr
  - multi-combat, 6-11 spawns (Wilderness Slayer Cave, Charred Dungeon, labs): 1.5-1.7, 700-800 balls/hr
  - single-combat, 12+ spawns: 1.3-1.4, 600-700 balls/hr (cannon pulls a second/third monster while you fight one)
  - single-combat, 6-11 spawns or scattered: 1.2-1.25, 500-550 balls/hr
  - few spawns: 1.1 single, 300 balls/hr (Estimates caps single at 0.6x); 1.5 multi, 600 balls/hr (Estimates applies a 0.9x respawn slowdown, so ~1.35x)

How Estimates uses these (see Estimates.speedFactor): multi-combat uses the factor as is; single-combat is capped at 1.1x
unless the player is safespotting with ranged/magic (then the bonus is doubled, matching multi-combat), because in
single combat the cannon only shoots the monster attacking you.
- Ball counts: a cannon turns one octant per tick (8 ticks a revolution) and fires at most one ball per octant, so one target in range takes ~750/hr at full uptime; more targets and busier spots fire more, downtime and sparse spots fewer.
- Not cannonable (wiki): Catacombs of Kourend, Slayer Tower, Fremennik Slayer Dungeon, Kraken Cove, Lizardman Caves/Temple, Wyvern Cave, Karuulm wyrm area, Smoke Dungeon task-only area, GWD (bosses), Ruins of Tapoyauik, Crypt of Tonali, TzHaar, Darkmeyer/Meiyerditch/Slepe vyrewatch. Ammonite and sand crabs are never targeted. Kurask in Iorwerth Dungeon and lava strykewyrms are immune.

## Per location (cannonSpeedFactor / balls per hour / no-cannon killSpeedFactor)

- aberrant-spectres--stronghold-slayer-cave: 1.4 / 700 / 1.0 - single, 13 spawns; wiki: fastest method
- aberrant-spectres--deepfin-mine: 1.2 / 500 / 1.0 - single, 7 spawns, safespot
- abyssal-demons--wilderness-slayer-cave: 1.6 / 800 / 1.2 - multi, 8 spawns, high HP
- black-demons--taverley-dungeon: 1.4 / 700 / 1.0 - single, 24 spawns
- black-demons--chasm-of-fire: 1.4 / 700 / 1.0 - single, 17 spawns
- black-demons--wilderness-slayer-cave: 1.5 / 600 / 1.0 - few spawns (4), multi
- black-demons--brimhaven-dungeon: 1.1 / 300 / 1.0 - few spawns (4), single
- hellhounds--charred-dungeon: 1.5 / 600 / 1.0 - few spawns (5), multi
- black-demons--charred-dungeon: 1.5 / 600 / 1.0 - few spawns (3), multi
- black-demons--edgeville-dungeon-wilderness: 1.1 / 300 / 1.0 - few spawns (3), single
- bloodveld--stronghold-slayer-cave: 1.3 / 600 / 1.0 - single, 12 spawns
- bloodveld--meiyerditch-laboratories: 1.7 / 800 / 1.2 - multi, 11 spawns; wiki: best cannon spot
- bloodveld--buccaneers-laboratory: 1.6 / 700 / 1.2 - multi, 8 mutated bloodveld
- bloodveld--iorwerth-dungeon: 1.3 / 600 / 1.0 - single, 12 spawns
- blue-dragons--taverley-dungeon: 1.3 / 650 / 1.0 - single, 21 dragons incl. babies
- blue-dragons--taverley-dungeon-upper-level-task-only: 1.3 / 650 / 1.0 - single, 12 adults
- blue-dragons--isle-of-souls-dungeon: 1.1 / 300 / 1.0 - few spawns, single
- blue-dragons--myths-guild-dungeon: 1.1 / 300 / 1.0 - few spawns, single
- blue-dragons--ogre-enclave: 1.2 / 500 / 1.0 - single, 6 adults
- blue-dragons--dragon-nest: 1.1 / 300 / 1.0 - few spawns, single
- brine-rats--brine-rat-cavern: 1.2 / 500 / 1.0 - single cavern; cannon allowed
- cave-horrors--mos-le-harmless-cave: 1.25 / 550 / 1.0 - single; wiki says cannon speeds kills
- dagannoth--lighthouse-dungeon: 2.0 / 1000 / 1.2 - multi, 22 spawns, low-HP dagannoth; often crowded
- dagannoth--jormungand-s-prison: 2.2 / 1200 / 1.3 - multi, 62 melee-only spawns; the classic dagannoth cannon spot
- dust-devils--wilderness-slayer-cave: 1.6 / 800 / 1.2 - multi, 9 spawns
- elves--lletya: 1.1 / 300 / 1.0 - few spawns (3), single
- elves--iorwerth-dungeon: 1.3 / 600 / 1.0 - single, 13 warriors
- elves--prifddinas-gate-and-market-guards: 1.2 / 500 / 1.0 - single, guards spread across gates
- elves--iorwerth-camp: 1.1 / 350 / 1.0 - single; wiki discourages cannon (tents and crates block it)
- fever-spiders--braindeath-island: 1.25 / 550 / 1.0 - single, 11 spawns
- fire-giants--waterfall-dungeon: 1.3 / 600 / 1.0 - single, 11 spawns
- fire-giants--stronghold-slayer-cave: 1.3 / 600 / 1.0 - single, 12 spawns
- fire-giants--karuulm-slayer-dungeon: 1.3 / 600 / 1.0 - single, 13 spawns
- fire-giants--brimhaven-dungeon: 1.25 / 550 / 1.0 - single, 13 split over two floors
- fire-giants--giants-den: 1.2 / 500 / 1.0 - single, 8 spawns
- fire-giants--isle-of-souls-dungeon: 1.2 / 500 / 1.0 - single, 8 spawns
- fire-giants--charred-dungeon: 1.5 / 700 / 1.2 - multi, 6 spawns
- fire-giants--deep-wilderness-dungeon: 1.1 / 300 / 1.0 - few spawns (5), single
- greater-demons--brimhaven-dungeon-upper-level: 1.2 / 500 / 1.0 - single, 7 spawns
- greater-demons--chasm-of-fire: 1.4 / 700 / 1.0 - single, 16 spawns
- greater-demons--wilderness-slayer-cave: 1.6 / 800 / 1.2 - multi, 10 spawns
- greater-demons--karuulm-slayer-dungeon: 1.25 / 550 / 1.0 - single, 9 spawns
- greater-demons--isle-of-souls-dungeon: 1.2 / 500 / 1.0 - single, 7 spawns
- greater-demons--ogre-enclave: 1.1 / 300 / 1.0 - few spawns (5), single
- greater-demons--lava-maze-dungeon: 1.1 / 300 / 1.0 - few spawns (3), single
- greater-demons--demonic-ruins: 1.5 / 600 / 1.0 - few spawns (4), multi
- gryphons--gryphon-dungeon-western: 1.7 / 800 / 1.2 - multi south room, 18 spawns
- gryphons--gryphon-dungeon-task-only-eastern: 1.6 / 700 / 1.2 - multi south-west room; skeleton blocks part of line of sight
- hellhounds--taverley-dungeon: 1.3 / 600 / 1.0 - single, 13 spawns
- hellhounds--stronghold-slayer-cave: 1.3 / 600 / 1.0 - single, 13 spawns
- hellhounds--witchaven-dungeon: 1.2 / 500 / 1.0 - single, 8 spawns
- hellhounds--wilderness-slayer-cave: 1.6 / 800 / 1.2 - multi, 9 spawns
- hellhounds--karuulm-slayer-dungeon: 1.3 / 600 / 1.0 - single, 12 spawns
- hellhounds--buccaneers-laboratory: 1.5 / 600 / 1.0 - few spawns (5), multi
- hellhounds--outside-the-resource-area: 1.2 / 500 / 1.0 - single, 6 spawns, deep Wilderness
- jellies--wilderness-slayer-cave: 1.6 / 800 / 1.2 - multi, 9 spawns; only cannonable jelly spot
- jungle-horrors--mos-le-harmless: 1.25 / 550 / 1.0 - single, plentiful surface spawns
- kalphite--kalphite-lair: 1.8 / 900 / 1.2 - multi, 24 spawns; wiki says cannon soldiers
- kalphite--kalphite-cave-task-only: 2.0 / 1100 / 1.3 - multi, 43 spawns in open rooms; wiki-recommended cannon spot
- lesser-demons--chasm-of-fire: 1.25 / 550 / 1.0 - single, 9 spawns
- lesser-demons--wilderness-slayer-cave: 1.5 / 700 / 1.2 - multi, 7 spawns
- lesser-demons--taverley-dungeon: 1.1 / 300 / 1.0 - few spawns (5), single
- lesser-demons--karamja-volcano-dungeon: 1.3 / 600 / 1.0 - single, 11 spawns
- lesser-demons--sisterhood-sanctuary: 1.25 / 550 / 1.0 - single, 9 spawns
- lesser-demons--isle-of-souls-dungeon: 1.1 / 300 / 1.0 - few spawns (4), single
- lesser-demons--charred-dungeon: 1.5 / 700 / 1.2 - multi, 6 spawns
- lesser-demons--lava-maze: 1.1 / 300 / 1.0 - few spawns (2), single
- lesser-demons--demonic-ruins: 1.5 / 600 / 1.0 - few spawns (2), multi
- lesser-demons--king-black-dragon-lair-entrance: 1.5 / 600 / 1.0 - few spawns (4), multi
- lesser-nagua--neypotzli: 1.3 / 600 / 1.0 - single, 14 spawns
- lizardmen--lizardman-canyon-east: 1.9 / 1000 / 1.2 - multi canyon; wiki suggests cannon for speed
- lizardmen--lizardman-canyon-west-shamans: 1.15 / 350 / 1.0 - few shaman spawns, multi
- mutated-zygomites--zanaris-east-of-the-furnace: 1.1 / 300 / 1.0 - few spawns (5), single
- mutated-zygomites--zanaris-near-the-cosmic-altar: 1.1 / 300 / 1.0 - few spawns (5), single
- mutated-zygomites--mushroom-forest-fossil-island: 1.4 / 700 / 1.0 - single, 27 spawns
- mutated-zygomites--stalker-den-ancient-zygomites: 1.6 / 700 / 1.2 - multi, 9 spawns
- nechryael--wilderness-slayer-cave-greater-nechryael: 1.6 / 800 / 1.2 - multi, 8 spawns
- nechryael--iorwerth-dungeon-greater-nechryael: 1.4 / 700 / 1.0 - single, 16 spawns
- nechryael--charred-dungeon: 1.5 / 700 / 1.2 - multi, 6-11 spawns (wiki inconsistent)
- trolls--ice-path: 1.2 / 500 / 1.0 - single, scattered trolls
- trolls--northern-jatizso-and-neitiznot-ice-trolls: 1.9 / 1000 / 1.3 - multi, 52 spawns but high-HP trolls
- trolls--south-of-mount-quidamortem: 1.2 / 500 / 1.0 - single, 7 spawns per group
- trolls--troll-stronghold-outside: 1.2 / 500 / 1.0 - single, 8 spawns
- vampyres--haunted-woods: 1.2 / 500 / 1.0 - single, scattered feral vampyres
- vampyres--burgh-de-rott-west: 1.2 / 500 / 1.0 - single, scattered
- vampyres--god-wars-dungeon: 1.4 / 500 / 1.2 - multi but GWD monsters can wreck the cannon
- vampyres--burgh-de-rott-east-juvinates: 1.2 / 500 / 1.0 - single, scattered
- warped-creatures--poison-waste-dungeon-main-level-tortoises: 1.7 / 800 / 1.2 - multi, 14 tanky tortoises
- warped-creatures--poison-waste-dungeon-main-level-terrorbirds: 2.0 / 1000 / 1.2 - multi, 33 terrorbirds that get stuck on the waste pit
- wyrms--wyrmscraig-wyrmling-nest: 1.9 / 900 / 1.2 - multi nest of low-HP wyrmlings
- wyrms--wyrmscraig-cavern: 1.1 / 300 / 1.0 - few spawns, single; cannon mainly draws aggro
- wyrms--neypotzli-earthbound-cavern-wyrmlings: 1.2 / 500 / 1.0 - single, 6 spawns; wiki: cannon allowed in Neypotzli on task
