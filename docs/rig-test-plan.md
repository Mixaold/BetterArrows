# Better Arrows — rig test plan (rendering + phase-1 fixes)

For a scenario author using `MINECRAFT - TestRig\docs\rig-usage.md`. Every situation below is built
from existing step types (`cmd`, `wait_ticks`, `look_at`, `screenshot`, `press_key`, `close_screen`,
`probe`, `audit`, `assert_no_errors`). Background: `docs/port-notes.md` (what differs per generation
and why), `MINECRAFT - TestRig\docs\parity\betterarrows.md` (F = feature, G = guard numbers used below).

Jars: `dist\betterarrows-1.0+<range>.jar`. Cloth Config and Mod Menu are added by the rig.

## 0. Which versions, in which order

| Jar | Run on | Why first |
|---|---|---|
| `1.21-1.21.1` | **1.21**, 1.21.1 | the only generation with no render states and no `Model#root()` (`LegacyModelRoots`, dummy-arrow draw, `renderEntity` bracket, 5 accessor mixins); 1.21 is the unproven low end |
| `1.21.2-1.21.3` | **1.21.2**, 1.21.3 | first render-state generation, immediate-mode `render`, `renderEntity` bracket |
| `1.21.4`, `1.21.5` | own version | same generation as 1.21.3 |
| `1.21.6-1.21.8` | **1.21.6**, 1.21.7, 1.21.8 | same generation, low end of range |
| `1.21.9-1.21.10` | **1.21.9**, 1.21.10 | first `submitEntities`/`SubmitNodeCollector` generation; `submitModel` with a `RenderType` |
| `1.21.11` | 1.21.11 | package moves (`Identifier`, `.arrow.AbstractArrow`, `.object.projectile.ArrowModel`) |
| `26.2` | 26.2 | must behave exactly like `TestRig\baseline\26.2\betterarrows-1.0.jar` |

Run suite **B** (boot) on every version first — it is the check that would have caught review finding
R1 (a crash on every 1.21–1.21.10 version). Then suite **S** (server-side) once per jar, **R** (rendering)
on every version, **L** (legacy models) on 1.21 and 1.21.1, **P** (26.2 parity) on 26.2.

## 1. Conventions

**Probes into the mod** (its own class names survive on every version):
- `{"type":"probe","kind":"static_call","class":"net.betterarrows.client.StuckArrowClientCache","method":"describeForDiagnostics","args":[],"expect":"..."}`
  returns e.g. `targets=1 | 57 hw=1 [/head*]` — per target entity id (ascending): `hw` = highest arrow
  count seen, then one entry per stuck arrow, oldest first: the frozen anchor path when resolved (`*`
  appended once it has been drawn at least once), `?<n>` while unresolved after n attempts, `!<n>` once
  resolution was given up (120). Use `matches` regexes; entity ids vary. (This method exists only for the
  rig; the baseline 26.2 jar does not have it.)
- `{"kind":"static_field","class":"net.betterarrows.client.LevelRenderTracker","field":"seenLevelEntitySubmit","expect":"true"}`
  — the world-entity bracket fired at least once. Also `insideLevelEntitySubmit` (must be `false` from a
  probe, which runs outside rendering) and `passCounter` (grows every frame an entity with a
  `LivingEntityRenderer` is drawn).

**Anchor paths to expect.** From 1.21.2 on, the vanilla part names: zombie/player `/head`, `/body`,
`/right_arm`, `/left_arm`, `/right_leg`, `/left_leg` (never `/head/hat` or `/body/jacket` for a vanilla
model — the depth penalty must prefer the bone over its shell); iron golem `/head`, `/body`,
`/right_arm`, `/left_arm`, `/right_leg`, `/left_leg`; pig/cow `/head`, `/body`, `/right_hind_leg`,
`/left_hind_leg`, `/right_front_leg`, `/left_front_leg`. On **1.21 / 1.21.1** humanoids and players get
the same names (`/head`, `/body`, ...); quadrupeds and most other `AgeableListModel` mobs get `/#<n>` in
drawing order (pig: head `/#0`, body `/#1`, legs `/#2`…`/#5`); llama/rabbit get their layer names
(`/head`, `/body`, `/right_hind_leg`, ...; rabbit `/left_haunch`, `/nose`, ...); `HierarchicalModel` mobs
(iron golem, villager, spider, creeper, ...) the same names as later versions.

**Geometry.** Superflat: players and mobs stand at y = -60. Every scenario starts with
`tp RigBot 0 -60 0 0 0` (yaw 0 = looking south, +Z) and places targets at x = 0, z = 6.
Zombie-sized target at feet y = -60: legs y -60…-59.25, torso -59.25…-58.5, head -58.5…-58.0.
Iron golem (2.7 high): chest ≈ -58.3, head ≈ -57.6.

**Keeping targets alive and still.**
`summon minecraft:zombie 0 -60 6 {NoAI:1b,PersistenceRequired:1b,Rotation:[180f,0f],Tags:["t"]}`,
then `effect give @e[tag=t] minecraft:resistance infinite 4 true` and `effect give @e[tag=t]
minecraft:fire_resistance infinite 0 true` (noon sun). First step of every suite: shoot once and probe
`hw=1` — if Resistance V made vanilla refuse the hit (count stays 0), fall back to an iron golem
(100 HP) as the default target. A NoAI mob's body yaw may not follow `Rotation`; none of the checks
below depend on which way it faces except where stated, and those take a screenshot first.

**Firing.** Summoned arrows, no gravity, 2 blocks/tick, 2–3 blocks from the target:
`summon minecraft:arrow X Y Z {Motion:[dx,dy,dz],NoGravity:1b,pickup:0b}`. Wait **25 ticks** between two
arrows on the same target (invulnerability frames; except where the test is about them). Remove stray
arrows between tests: `kill @e[type=arrow]` (stuck arrows are drawn by the mod from its records, not
from arrow entities — killing arrow entities must NOT remove a stuck arrow; test R3 relies on that).

**Every run** ends with `{"type":"probe","kind":"log_absent","regex":"betterarrows.*(Failed|Exception)|InvalidInjectionException|MixinApplyError|InvalidAccessorException"}`
on client and server, plus the rig's own `assert_no_errors`.

## B. Boot (every version, `-Mode join` and `-Mode server`)
1. Prelude audit clean (client + dedicated server). On 1.21/1.21.1 the client audit must list the
   legacy config's five accessors as applied.
2. `summon minecraft:arrow 0 -58 3 {Motion:[0d,0d,2d],NoGravity:1b}` next to a zombie — the first
   `AbstractArrow` class load is where finding R1 crashed. `wait_ticks 20`, `assert_no_errors`.
3. `-Mode server` on every jar: proves the client-only mixins (incl. 1.21.1's `LivingEntity` duck and
   the legacy accessors) never apply on a dedicated server.

## S. Server-side and phase-1 fixes (once per jar)
1. **METAL is hard again (R3, F11).** `fill -3 -61 8 3 -61 20 minecraft:iron_block`; then an arrow skimming
   it at ~5°: `summon minecraft:arrow 0 -60.3 8 {Motion:[0d,-0.17d,1.9d]}` (with gravity). `wait_ticks 40`.
   `execute positioned 0 -60 11 if entity @e[type=arrow,distance=..1.5]` must return 0 (it bounced on
   along the row instead of sticking where it first touched, ~z 9.8–11). Repeat on `minecraft:oak_planks`
   at the same angle: sticks (wood window is 19°, so 5° skips too — use 25° there: `Motion:[0d,-0.8d,1.7d]`,
   must stick: result 1).
2. **Resync flag (R4).** Same shot on stone, `screenshot ricochet-<mc>` 3 ticks after impact: the arrow is
   visibly leaving the surface along the reflected path, not frozen in the block and then jumping. (The
   bytecode says `hasImpulse` is vanilla's own deflection flag; this is the only observation of it.)
3. **Only real sticks are recorded (F8, G8, "first arrow doesn't show").** Zombie; arrow A at the head
   `summon minecraft:arrow 0 -58.25 3.5 {Motion:[0d,0d,2d],NoGravity:1b}`; `wait_ticks 3`; arrow B at the
   legs `summon minecraft:arrow 0 -59.6 3.5 {Motion:[0d,0d,2d],NoGravity:1b}`; `wait_ticks 10`.
   Snapshot `matches ^targets=1 \| \d+ hw=1 \[/head\*\]$` — one arrow, and it is the head one.
4. **Enderman (F5, G11).** `summon minecraft:enderman 0 -60 6 {NoAI:1b,Tags:["e"]}`, arrow at its chest.
   Snapshot `targets=0`.
5. **Vanilla client on a modded server (F32, G19)** — needs a second client without the mod; skip unless
   the rig grows that.

## R. Rendering (every version)
Each test: set up, fire, wait, probe, screenshot. "Correct" describes the screenshot.

**R1 Front head shot (F1, F3, G23/G24).** Zombie at z 6, `look_at 0 -58.3 6`. Arrow
`summon minecraft:arrow 0 -58.25 3.5 {Motion:[0d,0d,2d],NoGravity:1b}`. `wait_ticks 10`.
Probe `matches .*\[/head\*\]`. Screenshot `r1-head`: one arrow, its shaft entering the zombie's face at
eye height, pointing straight at the camera, fletching toward the viewer, about half its length
outside the head. Wrong: no arrow (resolution rejected — log `[stuck] REJECTED`), an arrow hanging in the
air beside the head, or two arrows.

**R2 Other parts and angles (F3, G3, G4, G27).** New zombie per shot (or `kill @e[tag=t]` and resummon):
- torso front `0 -58.9 3.5`, `Motion [0,0,2]` → `/body`;
- leg front `0.12 -59.6 3.5`, `Motion [0,0,2]` → `/right_leg` or `/left_leg`;
- from the side at the torso `3 -58.9 6`, `Motion [-2,0,0]` → an arm (`/right_arm|/left_arm`) — the arm
  covers the torso from the side;
- straight down onto the head `0 -55.5 6`, `Motion [0,-2,0]` → `/head`; screenshot from
  `tp RigBot 3 -58 3 facing 0 -58 6`: the arrow stands vertically out of the top of the head (G3: not
  lying sideways or pointing backwards);
- 45° from above-front `0 -56.3 4`, `Motion [0,-1.414,1.414]` → `/head`; arrow tilted 45°, tail up-front.
- **Iron golem (G4)**: `summon minecraft:iron_golem 0 -60 6 {NoAI:1b,Tags:["t"]}`, chest shot
  `0 -58.3 3.5 Motion [0,0,2]` → `/body`. Screenshot: at least half the shaft outside the chest, not a
  fletching flush with the skin (buried).
Screenshot each from the firing side.

**R3 Stuck arrow survives the arrow entity (G8).** After R1: `kill @e[type=arrow]`, `wait_ticks 5`,
snapshot still `[/head*]`, screenshot unchanged.

**R4 Follows the bone (F2, G2, G5).**
- Head: `summon minecraft:zombie 0 -60 6 {PersistenceRequired:1b,Tags:["t"]}` (AI on) inside a 1×1 pit
  (`fill -1 -61 5 1 -61 7 minecraft:air` then `fill -1 -62 5 1 -62 7 minecraft:bedrock`, zombie in the
  middle) so it cannot walk; RigBot creative (not targeted), the zombie still looks at the player.
  Head shot as R1. Then `tp RigBot 4 -60 0 facing 0 -58.3 6`, `wait_ticks 20`, screenshot `r4-head-a`;
  `tp RigBot -4 -60 0 facing 0 -58.3 6`, `wait_ticks 20`, screenshot `r4-head-b`. Correct: in both the
  arrow sits in the same spot of the face and the face has turned toward the camera — the arrow turned
  with the head. Wrong (G2): the arrow stays at the same world point while the head turns under it.
- Limb: pig (AI on) in a 5×5 fenced pen at z 6…10, leg shot while it stands, then 3 screenshots 10 ticks
  apart while it walks: the arrow swings with the leg. Probe path is a leg (`_leg` from 1.21.2,
  `/#[2-5]` on 1.21/1.21.1).

**R5 Scale neutralised (F38, G12).** Baby zombie (`IsBaby:1b`), giant (`summon minecraft:giant`, shot at
its shin `0 -59 3.5`), slime `Size:3`. Screenshot each: the arrow is the same size as on the adult
zombie in R1 — not tiny on the baby, not huge on the giant. Then `kill @e[tag=t]` on a mob with arrows
and screenshot 5 ticks later: the death animation shrinks nothing into a glitch (no stretched or
missing model, no flicker of the whole screen).

**R6 GUI-pose guard (F36, G17) — the most important rendering test.**

*Rewritten in review 2.* The first version shot RigBot and expected RigBot's own entry in the cache. It
never gets one, on any version, 26.2 included: the server sends a hit to `PlayerLookup.tracking(target)`,
which never contains the target itself, and `START_TRACKING` never fires for yourself — so the local
player's own arrows are never in the local cache (in F5 you wear vanilla's random arrows; other players
see yours placed correctly). See `docs/review-2.md` finding 3. The only GUI previews that can show an
entity with records are the mount screens (horse, donkey, mule, llama), and a ridden mount is always
drawn in the world first (`LevelRenderer` skips culling for `hasIndirectPassenger`), so a GUI-pose
freeze cannot be provoked deterministically with one client. What the rig CAN check:
1. Zombie at z 6 in view (so the world bracket fires): probe `seenLevelEntitySubmit` = `true` and
   `insideLevelEntitySubmit` = `false`. **On 1.21–1.21.8 this also proves the `renderEntity` hook and its
   untransformed-pose check agree with the real world pass**; `false` there means the mod is running
   fail-open and G17 is off. This is the most important single probe of the whole plan on 1.21–1.21.8.
2. Mount preview does not disturb the world placement:
   `summon minecraft:horse 0 -60 6 {Tame:1b,NoAI:1b,Tags:["h"],Rotation:[90f,0f]}` (side on to RigBot;
   no Resistance needed, one arrow does not kill a horse), flank shot
   `summon minecraft:arrow 0 -59.1 3.5 {Motion:[0d,0d,2d],NoGravity:1b}`, `wait_ticks 10`, snapshot shows
   the horse's entry resolved (`/body*` from 1.21.2, `/#n*` on 1.21/1.21.1), screenshot `r6-world-a`.
3. `ride RigBot mount @e[tag=h,limit=1]`, `press_key key.inventory` (opens the horse screen with the horse
   preview), `wait_ticks 20`, screenshot `r6-horse-screen`: the preview horse wears our arrow on the same
   flank spot, no second random one. `close_screen`, `ride RigBot dismount`, `tp RigBot 0 -60 0 0 0`,
   `wait_ticks 10`, screenshot `r6-world-b` — identical to `r6-world-a`.
4. Restore: `kill @e[tag=h]`.

**R7 Players: no double arrows (F9, G16) — needs a second client.** With one client there is no player
whose hits reach this client's cache (see R6). Until the rig has a second client, only check the 26.2
behaviour for yourself: shoot RigBot twice in the back (25 ticks apart), `press_key key.togglePerspective`,
screenshot: RigBot wears vanilla's two arrows (count right, placement vanilla's), snapshot has no entry
for RigBot's id. With a second client B: shoot B, screenshot B from this client — exactly as many arrows
as hits, each where it hit, none jittering between frames.

**R8 Rejoin / backlog / relative storage (F6, F7, G1, G9).** Zombie with a head arrow (R1). `tp RigBot
0 -60 400` (out of tracking range), `wait_ticks 60`, snapshot `targets=0` (unloaded client-side, cache
dropped). Move the target while nobody watches: `tp @e[tag=t] 3 -60 9`. `tp RigBot 0 -60 0 facing 3
-58.3 9`, `wait_ticks 40`. Snapshot `[/head*]` again (backlog resend on START_TRACKING, resolved fresh).
Screenshot: the arrow is in the face again, not at the zombie's old position and not in its feet.

**R9 Turned between hit and resolve (F39, G6).** Iron golem NoAI at z 6. `tp RigBot 0 -60 0 180 0`
(looking away — the golem is culled, nothing resolves): chest shot from the south as in R2; `wait_ticks
5`; snapshot `?0`. `tp @e[tag=t] 0 -60 6 90 0`, `wait_ticks 40`, then `tp RigBot 0 -60 0 0 0`,
`wait_ticks 10`. Snapshot `/body*`. Screenshot: the arrow is still on the
golem's chest front (which now faces east/west), where it hit — not floating off to the side of the
golem and not on its back. (If the golem's body yaw did not follow the `tp` rotation, the screenshot
shows it; the check is that arrow and chest agree.)

**R10 Glowing outline (26.2 `outlineColor` / 1.21.x outline buffers).** Zombie with a head arrow,
`effect give @e[tag=t] minecraft:glowing infinite 0 true`, screenshot: the outline traces the arrow too.

**R11 Decay (F10, G15).** A zombie with one arrow; `wait_ticks 700` (vanilla heals one arrow after
20·(30−1) = 580 ticks). Snapshot `targets=0`; screenshot: no arrow.

**R12 Config off (F22)** — needs a pre-seeded `config/betterarrows.json` with `"stuckArrows": {"enabled":
false}` (rig feature request if not supported): shots then show vanilla behaviour (zombies: no arrows;
player: vanilla's random arrows), snapshot `targets=0`.

**R13 Rider on a mount (G6, and on 1.21/1.21.1 the passenger branch of the recomputed body yaw).**
`summon minecraft:horse 0 -60 6 {Tame:1b,NoAI:1b,Rotation:[90f,0f],Tags:["m"],Passengers:[{id:"minecraft:zombie",NoAI:1b,PersistenceRequired:1b,Tags:["t"],Rotation:[0f,0f]}]}`
(the rider's head yaw differs from the mount's body yaw by 90°, so the rider's body is clamped to the
mount — the case `renderedBodyRot` reproduces by hand on 1.21/1.21.1). `effect give @e[tag=t]
minecraft:fire_resistance infinite 0 true`. Torso shot from the south at the rider's chest height
(`summon minecraft:arrow 0 -57.9 3.5 {Motion:[0d,0d,2d],NoGravity:1b}`; adjust y to the rider's torso from
a first screenshot). `wait_ticks 10`, probe `/body*` or an arm, screenshot `r13-rider` from the firing side
and from `tp RigBot 3 -58 3 facing 0 -58 6`. Correct: the arrow sits on the rider's torso where the shot
went in, not rotated around the rider by the mount/rider yaw difference. Compare 1.21.1 with 1.21.2 and
26.2 side by side — same spot.

## L. 1.21 / 1.21.1 only — legacy model roots and the dummy-arrow draw
The walk reproduces each 1.21.1 model base class's `renderToBuffer` transforms. A wrong transform shows
as an arrow floating off or buried in the mesh — only on the mob family that uses it. For each mob: NoAI,
summoned at z 6, one front shot at the middle of the named part, `wait_ticks 10`, probe, screenshot from
the front and from 45° to the side (`tp RigBot 3 -60 2 facing 0 -59 6`). Correct everywhere: the shaft
enters the mesh surface at the part, about half outside.

| Mob (NBT) | Base class exercised | Aim | Probe path |
|---|---|---|---|
| zombie `IsBaby:1b` | `AgeableListModel` young, head scaled | head (y -59.25) | `/head` |
| pig `Age:-24000` | `AgeableListModel` young, `scaleHead` + offsets | head, then a new pig: body | `/#0`, `/#1` |
| pig adult | `AgeableListModel` adult | leg | `/#[2-5]` |
| turtle `HasEgg:1b` | egg-belly `translate(0,-0.08,0)` | shell side | any, arrow on the shell |
| llama adult, llama `Age:-24000` | `LlamaModel` (own transforms both ages) | neck/head, body | `/head`, `/body` |
| rabbit adult, rabbit `Age:-24000` | `RabbitModel` (scaled even as adult) | body | `/body` |
| camel `Age:-24000` | `CamelModel` young | hump/body | a camel part |
| armadillo `Age:-24000` | `AgeableHierarchicalModel` young | body | a part |
| villager `Age:-24000` | `HierarchicalModel` + renderer scale | head | `/head` |
| horse, cow, sheep (adult) | `AgeableListModel` | body | `/#n` |
| player (RigBot, R6) | `PlayerModel` names | back | `/body` (never `/body/jacket`) |

Also on 1.21/1.21.1: compare the arrow in `r1-head` side by side with the same shot on 1.21.2 and 26.2
— same length, thickness, texture and fletching orientation (the dummy-arrow draw must look like
`ArrowModel`). And F3+B (hitboxes on): no extra hitbox box around the stuck arrow.

## P. 26.2 parity
Run R1, R2, R4, R6, R8, R13 on 26.2 with the new jar, then with `TestRig\baseline\26.2\betterarrows-1.0.jar`
(skip the snapshot probes there — the baseline has no `describeForDiagnostics`). Screenshots must match
pairwise (same arrow positions and orientations; the scene is deterministic with NoAI targets).

## C. Compatibility runs (review 2 — the rig has never run with these)
Most real 1.21.x packs carry **Sodium** and many **Iris**; neither was available to the porter or the
reviewer. If the rig can add extra mods to a run, repeat R1, R4 (head), R5 and L (1.21/1.21.1) with Sodium
on one version per generation (1.21.1, 1.21.4, 1.21.10, 26.2): Sodium replaces `ModelPart` drawing, and the
walk reads `ModelPart`'s own fields — nothing should change. With Iris and a shadow-casting shader pack
(e.g. Complementary) on 1.21.1 and 1.21.4: arrows must still resolve (probe `/head*`), must not be doubled
in the main view, and must cast a shadow that sits on the mob (the shadow pass is a separate extraction,
so it draws its own copy; on 1.21–1.21.8 it either passes the untransformed-pose check and resolves
correctly, or fails it and stays out of the bracket — both are fine, a misplaced arrow is not).

## Rig feature requests (nice to have)
- Pre-seeding a mod config file per scenario (for `debugLogging=true` — then `log_contains
  "\[stuck\] part='/head'"` checks every resolution with its distance — and for R12).
- A second client, for F32/G19, for R7 (another player's stuck arrows, vanilla's silenced) and for
  watching another player's arrows at all — with one client no player-model placement is ever tested.
- Extra mods per run (Sodium, Iris + a shader pack) for suite C.
