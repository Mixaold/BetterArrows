# Review 2 — Better Arrows rendering port (independent review of phase 2)

**Status: COMPLETE** (2026-09-27). Written by a first Opus reviewer who was cut off by a usage limit
after fixing finding 1 in the working tree; finished by a second, independent Opus reviewer — see
"Completion" at the end (fix re-verified, all 8 nodes rebuilt, linkcheck on all 13 versions, range
decision). Commits: `1f3a77c` (fix, range, dist, port-notes, rig-test-plan) and the commit that adds
this file. **Finding 3: postponed by the user (2026-09-27) to a separate later update** (not implemented).

Reviewed: branch `multiversion`, commits `558f8ab` … `e067ffe` against the 26.2 original `a45f705`.
Nothing was launched; every claim below is from `javap -p -c` on the Loom-mapped Minecraft jars of each
node and on the rig's intermediary jars of every point release, from the built jars, from
`TestRig\tools\linkcheck`, or from reading the code. Severity: **Critical** = crash/won't load on a
supported setup, **High** = visibly wrong, **Medium** = wrong in specific situations, **Low** = edge case,
**Info** = no action in the mod.

## Verdict

The port is sound. The shared `StuckArrowCore` is the 26.2 math, not a rewrite of it: the nine geometry
methods are bytecode-identical to the baseline and the four walk/resolve/draw methods differ only by
parameter plumbing. Each generation's adapter feeds it the same inputs the 26.2 render state carries
(lerped position, the renderer's body yaw, a per-extraction token, the model's drawn pose), and every
guard in `parity/betterarrows.md` is present on every generation. The claims in `port-notes.md` that I
spot-checked held (details under "Verified"). One real defect (shared with the 26.2 original) was fixed;
the rig test plan had two tests that could never pass and was corrected; one 26.2 design gap is reported
for a user decision.

## Findings

| # | Sev | Where | Finding | Status |
|---|---|---|---|---|
| 1 | Medium | every node, **26.2 original too** | Failure containment (F33) left the pose stack unbalanced | **Fixed** |
| 2 | High (test plan) | `docs/rig-test-plan.md` R6, R7 | Both tests assumed the local player's own hits reach its client — they never do | **Fixed in the plan** |
| 3 | Medium | every node, **26.2 original design** | You never receive your own hits: in F5 you wear vanilla's random arrows | **Postponed by the user** (2026-09-27, separate later update) |
| 4 | Low | 1.21 – 1.21.8 | G17 gate armed later than on 26.2 | Accepted, documented |
| 5 | Low | 1.21 / 1.21.1 | Baby llama parts: slight arrow skew | Accepted, documented |
| 6 | Low | every node, **26.2 original** | Client-only dummy entities share the entity-id space with server ids | Reported, not fixed |
| 7 | Info | `TestRig\tools\linkcheck` | 6 false positives on Fabric's interface-injected attachment methods | For the tool's author |
| 8 | Info | rig probe | `describeForDiagnostics` is not thread-safe if the rig calls it off the client thread | For the rig |

### 1. Exception mid-walk left the pose stack unbalanced (Medium; fixed)
**Evidence.** The walk pushes one pose per level it descends (`searchCubes`, `renderMatching`), one per
drawn arrow (`renderArrow`), and on 1.21.1 up to two more for a model's baby transform
(`LegacyModelRoots`). Every adapter wraps the walk in `try { … } catch (Exception e) { logOnce }`, but an
exception thrown below a push skips all the matching pops. `LivingEntityRenderer` then pops once and the
stack stays too deep: everything drawn after it in the frame is offset, and at the end of the entity
pass `LevelRenderer#checkPoseStack` throws `IllegalStateException("Pose stack not empty")` — javap: 1.21.1
`renderLevel` calls it at offset 1088, right after the `renderEntity` loop; 26.2 has the same method and
string. So F33 ("errors degrade to no arrow") turned into a crash. More likely on 1.21.1, where drawing an
arrow constructs an `Arrow` and calls the arrow entity renderer (other mods' mixins into that renderer
run there), but present on 26.2 too.
**Fix.** `StuckArrowCore#unwind(PoseStack, PoseStack.Pose base)`: each adapter takes
`poseStack.last()` before the walk and, in its catch block, pops until `last()` is that object again
(bounded to 64 pops, itself exception-proof). Identity is the right test on every node: `pushPose` puts a
new `Pose` object on top up to 1.21.4 (`Deque`) and the next pooled slot from 1.21.5 on (`List` +
`lastIndex`) — boundary corrected by the completing reviewer, see "Completion";
`clear()`/`isEmpty()` differ between versions and are not used. Normal-play behaviour is unchanged on
every node, 26.2 included (the only 26.2 difference is one `poseStack.last()` read per entity that has
stuck arrows, and the catch path). Verified in the built jars: one `StuckArrowCore.unwind` call in each
node's `StuckArrowRenderLayer`.

### 2. Rig tests R6 and R7 could never pass (High for the rig; fixed in the plan)
**Evidence.** `AbstractArrowMixin#betterArrows$record` sends a hit to `PlayerLookup.tracking(target)`;
that is the entity tracker's `seenBy` set, which never contains the tracked entity itself. The backlog
resend is `EntityTrackingEvents.START_TRACKING`, which never fires for yourself either. So RigBot's own
hits never reach RigBot's cache: R6 step 3 (`?0` for RigBot) and R7 (three resolved arrows on RigBot)
would both have failed on every version, 26.2 included, and sent the next agent debugging a working mod.
**Fix.** R6 now checks what one client can check — the bracket probes (`seenLevelEntitySubmit`,
`insideLevelEntitySubmit`; the key proof on 1.21–1.21.8), and that a mount's GUI preview (horse screen)
shows our arrow at the world spot without disturbing the world placement. R7 is marked as needing a
second client (rig feature request); with one client it only checks the 26.2 behaviour for yourself.
A deterministic GUI-freeze test is impossible in the 26.2 design: the only previews that can show an
entity with records are mount screens, and a ridden mount is always drawn in the world first
(`LevelRenderer` skips culling for `hasIndirectPassenger`, javap 1.21.1 and 1.21.8).

### 3. The hit player never receives its own stuck arrows (Medium; 26.2 original; postponed by the user 2026-09-27)
Same root as finding 2, seen as a player: in third person or in your inventory preview you wear
vanilla's pseudo-random arrows, while everyone else sees yours at the real hit points (and F9 keeps
vanilla's arrows on you because we have no record). HANDOFF's G17 story ("get shot, open the inventory")
suggests self-hits were once meant to be covered. Not fixed here because it is a behaviour change for the
live 26.2 players and needs lifecycle design, not a one-line send: also send to the target when it is a
`ServerPlayer` (with `canSend`), resend the target's own records on join, respawn and dimension change
(no `START_TRACKING` for yourself; the client player entity is replaced on respawn/dimension change and
its cache entry dropped by `ENTITY_UNLOAD`). **If this is done, finding 4 stops being theoretical**: the
inventory preview of yourself becomes the main G17 exposure, so on 1.21–1.21.8 the gate should then be
armed from the world pass itself (e.g. `seenLevelEntitySubmit` also set at `renderEntities` /
`renderLevel` HEAD) and rig R6 can be restored to its original form.

### 4. G17 is armed later on 1.21 – 1.21.8 (Low; accepted)
`LevelRenderTracker` is fail-open until its hook has fired once. On 26.2 (and 1.21.9+) that hook is
`submitEntities`, called unconditionally every frame from `submitFeatures` (javap 26.2, offset 14). On
1.21–1.21.8 it is the first *untransformed* `renderEntity` call, i.e. the first time any entity other than
yourself (in first person) is drawn in the world. Before that, a GUI preview could resolve against its
own pose. Given finding 3 (no self records) and the mount-culling rule in finding 2, no GUI preview can
show an entity with an unresolved record before the world pass has drawn it, so this is not reachable in
the current design. Deliberately not "fixed" by arming the gate from `renderEntities`: that separates
the flag from the hook that opens the bracket, the exact trap HANDOFF warns about (a pipeline where the
per-entity bracket never opens would then fail closed and the mod would look dead).

The untransformed-pose check itself is right: the world pass hands `renderEntity` a fresh `PoseStack`
nothing touches (javap: 1.21.1 `new PoseStack` at 728 → `aload 24` at 1070, no use between; 1.21.8
`method_62214` offset 162 → `renderEntities` → `aload_1` straight into `renderEntity` at 218), the view
rotation lives in RenderSystem's model-view matrix, and GUI previews (inventory, horse/llama screens,
smithing armor stand; `GuiEntityRenderer` picture-in-picture from 1.21.6) reach the entity renderer
through `EntityRenderDispatcher` directly, never through `renderEntity`, so they are always outside the
bracket. A shadow pass that calls `renderEntity` with an identity stack resolves exactly as the main
pass does (target and pose share the same camera doubles); one with a rotation baked in is kept out.

### 5. Baby llama parts on 1.21 / 1.21.1 (Low; accepted)
1.21.1's `LlamaModel#renderToBuffer` draws baby parts under non-uniform scales (head 0.714 × 0.649 ×
0.794, body 0.625 × 0.455 × 0.455, legs 0.455 × 0.413 × 0.455; javap). `LegacyModelRoots` reproduces them
correctly, so placement is right, but the scale neutralisation (26.2 math, unchanged) divides the pose's
basis vectors by their lengths, which leaves a slight skew and up to a few degrees of direction error on
a rotated, non-uniformly scaled part. Only baby (trader) llamas; 26.2 applies the same math to any
non-uniformly scaled pose (e.g. a squishing slime).

### 6. Client-only dummy entities share the entity-id space (Low; 26.2 original; not fixed)
`LivingEntityRendererExtractStateMixin` keys the cache on `entity.getId()`. The smithing screen's preview
`ArmorStand` is constructed on the client and takes its id from the client's `ENTITY_COUNTER`; on a
dedicated server, entity ids come from the server's counter, so the dummy can share an id with a real
entity in our cache. Its extraction (`arrowCount` 0) would then trim that entity's records older than 2 s
and draw any resolved ones on the armor stand. In singleplayer both sides share one static counter, so it
cannot happen there. Probability is tiny; the fix (check `client.level.getEntity(id) == entity` inside
`getForRender`, only when a record exists) touches the 26.2 hot path, so it is left for a deliberate
26.2 change.

### 7. Linkcheck false positives (Info)
First use of `TestRig\tools\linkcheck` (its usage doc does not exist yet; the script ran as is). Every jar
against every Minecraft version it claims — 1.21, 1.21.1, 1.21.2, 1.21.3, 1.21.4, 1.21.5, 1.21.6, 1.21.7,
1.21.8, 1.21.9, 1.21.10, 1.21.11, 26.2 — reports exactly 6 errors and nothing else: `getAttachedOrElse`,
`setAttached`, `removeAttached` on `LivingEntity`. The 26.2 **baseline** jar reports the same 6. They are
`AttachmentTarget` default methods that Fabric API injects into `Entity` (`loom:injected_interfaces` in
its module's `fabric.mod.json`); the tool does not model interface injection yet. With those excluded,
every reference (6876 – 8264 per jar) resolves on every claimed version.

### 8. `describeForDiagnostics` from another thread (Info)
The rig-only snapshot reads the cache's `HashMap`/`ArrayList`s without locking. Called on the client
thread it is exact; called from another thread it can, rarely, throw `ConcurrentModificationException`
*in the probe*. The game is unaffected either way (it is never called by the mod, has no side effects,
and costs nothing when not called).

## Gap decision (port-notes "Version gaps" 1)

**Approved.** Modded mobs whose model extends `EntityModel` directly (the Blockbench / MCreator "Modded
Entity" template) get no stuck arrows on 1.21 / 1.21.1 — vanilla's behaviour, never a misplaced arrow.
Everything vanilla and every modded model built on a vanilla base class is covered; GeckoLib-style mobs
are not `LivingEntityRenderer`s and are uncovered on every version (not a version gap). Options weighed:

- *Every `ModelPart` field as a root* — cheap, but blind to transforms the model applies in its own
  `renderToBuffer`; would draw floating arrows. Rejected on HANDOFF's rule, a missing arrow beats a
  floating one.
- *Record the parts the model's own `renderToBuffer` draws, with their pose* (hook `ModelPart#render`
  while it runs) — exact, but Sodium, present in most 1.21.1 packs, takes `ModelPart#render` over from a
  HEAD injection; whether our recording runs first depends on injector order that cannot be verified
  offline, and the rig has no modded mob to exercise it. Shipping it now would be untested code whose
  coverage is unknown.
- *Re-invoke the model's `renderToBuffer` from our layer with a no-op `VertexConsumer`* while a
  `ModelPart#render` HEAD hook records top-level parts (Sodium only takes over for its own buffer
  writers) — the viable follow-up, but it runs a foreign model's render code a second time per frame and
  meets other mods' `ModelPart#render` hooks (Entity Texture Features' emissive pass); needs a rig with a
  modded mob before it ships.

Recorded as the follow-up design in `port-notes.md`.

## Verified (no action)

**Guards, per generation** (26.2 = gen 4; 1.21.10/1.21.11 = gen 3 `submitModel`; 1.21.3/4/5/8 = gen 2
immediate mode; 1.21.1 = gen 1 dummy arrow + `LegacyModelRoots`):
- *Core math, all generations* — freeze-once resolve (G2), vanilla-bone anchor vs `EMF_` nodes (G26),
  `DEPTH_PENALTY` (G25), forward ray-enter / inside slab walk (G4, G27), quaternion orientation (G3), yaw
  delta (G6), scale neutralisation + `safeInverse` (G12, F38), path-only early-exit walk (G5, G26), 4
  resolves/frame (G21), 120-attempt give-up (G20), `MAX_RESOLVE_DIST_SQ` 144 / `MAX_LOCAL_OFFSET_BLOCKS`
  16 (G23, G24), `isUsable` + manual clamp (G13), NaN checks (G22), both debug lines incl. `boneFwd`
  (F28, G28): `StuckArrowCore`, one copy for all nodes. Bytecode of the geometry methods equals the
  baseline's; the rest diffed at source level.
- *Inputs per generation* — position = lerped `xOld..getX()` everywhere (render state `x/y/z` on 2–4;
  recomputed on 1 exactly as `LevelRenderer#renderEntity` does); body yaw = `state.bodyRot` on 2–4, on 1
  recomputed exactly as `LivingEntityRenderer#render` offsets 40–190 (incl. the passenger clamp —
  equivalent to later `solveBodyRot`); camera = `cameraRenderState.pos` on 3–4, `renderEntity`'s own
  camera doubles on 1–2 (= `Camera#getPosition`, the origin of the entity's pose).
- *Duplicate-draw guard (G10)* — token per extraction on 2–4, per `LivingEntityRenderer#render` call on 1
  (HEAD of the method that draws model and layers once each); a shadow pass is a new extraction/call and
  draws again, as on 26.2.
- *Vanilla suppression (F9, G16)* — `numStuck` at RETURN on `AvatarRenderState` / `PlayerRenderState` /
  the live `LivingEntity`; only once ≥ 1 resolved arrow exists; `require = 0`.
- *Count trimming + grace (G15), disconnect clear (G9), target-unload (G8), backlog resend, endermen
  (G11), hitId dedupe (G18), `canSend` (G19)* — unchanged code paths on every node.
- *Fail-open gate (F36)* — `require = 0` on all four bracket injections; see finding 4.
- *Gen 1 geometry* — dummy-arrow draw = `ArrowModel` placement/orientation/scale (javap `ArrowRenderer
  #render`: Y(90−90), Z(0), X(45°), scale 0.05625 = 0.9/16, translate −4, cross quads x −8…8 → −12…4, back
  quad at −11, `RenderType.entityCutout`, `NO_OVERLAY`); same constructor call as vanilla 1.21.1
  `ArrowLayer#renderStuckItem`; renderer called directly (no hitbox/shadow/fire; no name tag — no custom
  name). Gen 2: `setupAnim` + `renderToBuffer` in `ArrowModel#renderType`, as 26.2's collector does. Gen 3:
  the RenderType `submitModel` default method forwards `(light, overlay, −1, null, outline, crumbling)` on
  1.21.9, 1.21.10, 1.21.11 exactly as 26.2's texture overload does.
- *`LegacyModelRoots`* — javap of every 1.21.1 `renderToBuffer` override in `net.minecraft.client.model`:
  the entity models among them are exactly `HierarchicalModel`, `AgeableHierarchicalModel`, `CamelModel`,
  `AgeableListModel`, `ListModel`, `LlamaModel`, `RabbitModel`, `TurtleModel`, `ColorableAgeableListModel`
  and `ColorableHierarchicalModel` (the last two only tint). Every constant and order in the file matches
  (AgeableListModel young head/body transforms, AgeableHierarchicalModel `youngScaleFactor`/`bodyYOffset`,
  camel 0.45 / 1.834375, turtle −0.08 while `eggBelly.visible`, llama and rabbit part orders and scales
  for both ages). Every accessor cast happens before any push. Unknown model class → no roots → REJECTED
  → given up after 120 frames: never a floating or giant arrow.
- *Allocation / cost* — per entity that has stuck arrows: two small lambdas and an `int[1]` per frame
  (26.2 original already allocated per arrow); per entity per frame on 1–2: a 16-float identity check.
  No change for entities without arrows. All cache access on the render thread.
- *Client/common split* — `Compat` (common) references no client class; the 1.21.1 `LivingEntity` duck
  is in the client-only config.

**Ranges.** `fabric.mod.json` of all 8 `dist\` jars read back: minecraft `>=1.21 <=1.21.1`, `>=1.21.2
<=1.21.3`, `1.21.4`, `1.21.5`, `>=1.21.6 <=1.21.8`, `>=1.21.9 <=1.21.10`, `1.21.11` (was `~1.21.11`,
made exact at completion — see "Completion"), `~26.2`; `java >=21`
(26.2 `>=25`); `fabric-api` = the lowest version's Fabric API (0.102.0, 0.106.1, 0.119.4, 0.128.2,
0.128.2, 0.134.1, 0.141.6, 0.158.0); `cloth-config *`; mixin configs `JAVA_21` (26.2 `JAVA_25`)
substituted in all three configs; the legacy config only in the 1.21.1 jar, `required: false`. javap
spot-checks of the riskiest mixin targets on the rig's intermediary jars: `class_761.method_22977`
(`renderEntity`), `class_922.method_62355` (`extractRenderState`), `class_973.method_22134(class_10055)`
(`numStuck`), `class_630.field_3663/3661` on 1.21.6, 1.21.7, 1.21.8; `class_761.method_72916`
(`submitEntities`) plus the 1.21.10 jar's layer references (`class_11785.method_73489`, `class_3879
.method_23500/method_63512`, `class_10017.field_61821`, `class_3887.method_4199`) on 1.21.9 and 1.21.10;
`Arrow(Level, DDD, ItemStack, ItemStack)` on 1.21. All present. Plus linkcheck on all 13 pairs
(finding 7). *Observation*: every 1.21.x jar requires Fabric Loader `>=0.19.3` (project-wide template
choice); players on older loaders get a clear "update loader" message, not a crash.

**26.2 parity.** Jar entries vs `baseline\26.2\betterarrows.entries.txt`: + `compat/Compat`,
+ `StuckArrowCore` (+ 4 nested), − `StuckArrowRenderLayer$Best` — as port-notes says. Behaviour identical
in normal play; the one deliberate difference is finding 1's failure-path fix. The rig-only
`describeForDiagnostics()` is package-private, never called by the mod, side-effect free.

## Rig test plan changes (`docs/rig-test-plan.md`)
- R6 rewritten (finding 2): bracket probes + mount-screen preview; states why a GUI-freeze cannot be
  provoked with one client.
- R7 marked as needing a second client; one-client fallback checks the 26.2 behaviour for yourself.
- New R13: a zombie riding a horse with a 90° yaw difference — exercises the passenger branch of the
  recomputed body yaw on 1.21/1.21.1 and G6 everywhere.
- P suite: R6 (new), R13 added, R7 removed.
- New suite C: Sodium on one version per generation, Iris + a shadow shader on 1.21.1 and 1.21.4 (the
  untransformed-pose reasoning and the shadow-pass duplicate-guard semantics have never run).
- Feature requests: second client (now also for R7), extra mods per run.

## Files changed in this review
`src/client/java/net/betterarrows/client/render/StuckArrowCore.java` (`unwind`),
`src/client/java/net/betterarrows/client/render/StuckArrowRenderLayer.java` (all four branches),
`stonecutter.properties.toml` (1.21.11 range, at completion), `docs/port-notes.md`,
`docs/rig-test-plan.md`, this file, `dist\*.jar` (rebuilt, all 8 nodes in one invocation,
`BUILD SUCCESSFUL`).

## Completion (second, independent reviewer, 2026-09-27)

Nothing was launched. Starting point: HEAD `e067ffe` plus the first reviewer's uncommitted working
tree.

### Finding 1 fix — verified
- **Every generation calls it.** `StuckArrowRenderLayer` has four Stonecutter branches covering all 8
  nodes (`>=26.2` → 26.2; `>=1.21.10` → 1.21.10, 1.21.11; `>=1.21.3` → 1.21.3, 1.21.4, 1.21.5,
  1.21.8; `else` → 1.21.1). Each reads `poseStack.last()` right before its `try` and calls
  `StuckArrowCore.unwind(poseStack, base)` first thing in its `catch (Exception)`, before `logOnce`.
  The walk is only ever entered through these four `StuckArrowCore.render` calls; every push in
  `StuckArrowCore` / `LegacyModelRoots` happens below them.
- **Bytecode, all 8 dist jars** (javap of `StuckArrowRenderLayer`): exactly one `unwind` call and one
  `render` call; `last()` (`class_4587.method_23760` / `PoseStack.last`) sits before the protected
  range, `render` inside it, `unwind` inside the `java/lang/Exception` handler (e.g. 1.21.1: `last`@28,
  try 33–122, `render`@119, handler@125, `unwind`@130; the other seven: `last`@24, try 29–88/90,
  handler@91/93, `unwind`@96/98). `unwind` is `(class_4587, class_4587$class_4665)V` on 1.21.x and
  `(PoseStack, PoseStack$Pose)V` on 26.2.
- **`unwind` itself.** Loop bounded by `MAX_UNWIND` = 64 (far deeper than any model tree plus the few
  extra poses the walk and the arrow draw push); stops when `last() == base`; the whole loop is in
  `try { … } catch (RuntimeException)`, and `last()` / `popPose()` only throw
  `NoSuchElementException` (a `RuntimeException`). If foreign code ever over-popped below `base` and
  then threw, the loop pops to the bottom and ends on that caught exception — a crash either way,
  caused by that code, not made worse by this.
- **Pose identity, checked on the real `PoseStack` of every node** (javap of the Loom-mapped client
  jars of all 8 nodes, plus `class_4587` in the rig's intermediary jars of 1.21, 1.21.2, 1.21.6, 1.21.7,
  1.21.9): **up to 1.21.4** the stack is a `Deque`; `pushPose` = `addLast(new Pose(getLast()))`,
  `popPose` = `removeLast()`, `last()` = `getLast()`. **From 1.21.5 on** (1.21.5 … 1.21.11, 26.2) it is a
  pooled `List` + `lastIndex`: `pushPose` increments `lastIndex` and either `add(last().copy())` or
  `get(lastIndex).set(last())`, so each slot is its own object; `popPose` throws
  `NoSuchElementException` at index 0, else decrements; `last()` = `get(lastIndex)`. In both, a push
  puts a *different* object on top and popping back yields *the same* object `base`, so identity is
  exact. The first reviewer's text said the switch was at 1.21.9; it is at 1.21.5 (conclusion
  unchanged). Corrected in the `unwind` javadoc and in finding 1 above.
- **Normal path unchanged vs the 26.2 original** (`main:…/StuckArrowRenderLayer.java`): original =
  empty check → `try { submitArrows(…) } catch (Exception e) { logOnce }`; now = empty check →
  `base = poseStack.last()` → `try { StuckArrowCore.render(…) } catch (Exception e) { unwind; logOnce }`.
  `last()` is a pure read on every version; the rest of the normal path is the first reviewer's
  bytecode/source comparison ("26.2 parity" above), which this change does not touch.

No problem found; the only change I made to the fix is the javadoc boundary correction.

### Rebuild
All 8 nodes in one Gradle invocation (`gradlew.bat :1.21.1:build :1.21.3:build :1.21.4:build
:1.21.5:build :1.21.8:build :1.21.10:build :1.21.11:build :26.2:build --stacktrace`, `-Xmx2G` from
`gradle.properties`, JDK 25): **`BUILD SUCCESSFUL in 1m 3s`** (`build_review.log`). The 8
`versions/<node>/build/libs` jars copied to `dist\` (all timestamped 2026-09-27 15:55–15:56); their
`fabric.mod.json` ranges read back as listed under "Ranges".

### Linkcheck — all 13 versions
`TestRig\tools\linkcheck\linkcheck.ps1 -Jar <dist jar> -Mc <version>` (intermediary Minecraft
client+server jars from the rig cache, the rig's Fabric API for that version, Cloth Config, Mod Menu,
Loader/Mixin/libraries, JDK). Known = the 6 `getAttachedOrElse`/`setAttached`/`removeAttached`
references on `LivingEntity` (finding 7).

| MC | Jar | Refs checked | Errors | Warnings | Known | Other |
|---|---|---|---|---|---|---|
| 1.21 | `1.21-1.21.1` | 8264 | 6 | 0 | 6 | 0 |
| 1.21.1 | `1.21-1.21.1` | 8264 | 6 | 0 | 6 | 0 |
| 1.21.2 | `1.21.2-1.21.3` | 6996 | 6 | 0 | 6 | 0 |
| 1.21.3 | `1.21.2-1.21.3` | 6996 | 6 | 0 | 6 | 0 |
| 1.21.4 | `1.21.4` | 7008 | 6 | 0 | 6 | 0 |
| 1.21.5 | `1.21.5` | 7020 | 6 | 0 | 6 | 0 |
| 1.21.6 | `1.21.6-1.21.8` | 7020 | 6 | 0 | 6 | 0 |
| 1.21.7 | `1.21.6-1.21.8` | 7020 | 6 | 0 | 6 | 0 |
| 1.21.8 | `1.21.6-1.21.8` | 7020 | 6 | 0 | 6 | 0 |
| 1.21.9 | `1.21.9-1.21.10` | 6876 | 6 | 0 | 6 | 0 |
| 1.21.10 | `1.21.9-1.21.10` | 6876 | 6 | 0 | 6 | 0 |
| 1.21.11 | `1.21.11` | 6876 | 6 | 0 | 6 | 0 |
| 26.2 | `26.2` | 6876 | 6 | 0 | 6 | 0 |

No other finding on any pair. The 6 were re-confirmed as false positives: the rig's Fabric API
attachment module (checked for 1.21 = `0.102.0`, our floor; 1.21.9 = `0.134.1`; 26.2) declares
`AttachmentTarget` as a `loom:injected_interfaces` entry for `class_1297` (`Entity`) and
`AttachmentTarget` has the three default methods with the referenced signatures.

### Range decision (task: consistency with the other two mods)
Compared the `fabric.mod.json` of every dist jar of all three mods and the original 26.2 release
(`main`, `c40aeb8` "Better Arrows 1.0": `"minecraft": "~26.2"`).
- 1.21–1.21.10 jars: identical ranges in all three mods.
- **1.21.11**: Better Mob Particles `~1.21.11`, Unusual Achievements `1.21.11` (its review 1 made it
  exact), Better Arrows `~1.21.11`. **Changed to exact `1.21.11`**: HANDOFF's rule is "ranges are exact
  (no `~`)" and "a version is only in a jar's range if proven"; `~1.21.11` is `>=1.21.11 <1.22` and
  would claim any later 1.21.x that nobody has tested. Today no later 1.21.x exists (Mojang's
  manifest: after 1.21.11 comes 26.1), so this changes no current player's install. Rebuilt,
  read back (`"minecraft": "1.21.11"`), linkcheck re-run on the new jar (row 1.21.11 above).
- **26.2**: all three mods keep `~26.2`, the original release's own range (26.2 parity). No 26.2.x
  hotfix exists (Mojang manifest of 2026-09-22; 26.3 is out), so today it matches 26.2 only. Kept.
  Note: 26.1 did get hotfixes (26.1.1, 26.1.2); if a 26.2.1 ever appears, all three mods' 26.2 jars
  would claim it untested — the original release made the same claim.
- **For the orchestrator**: Better Mob Particles' 1.21.11 jar still says `~1.21.11` — the one
  remaining inconsistency across the three mods (not touched here: other repo).

### Still open
- Finding 3 — **postponed by the user (2026-09-27)**: fix in a separate later update (not implemented).
- Runtime: nothing here was launched; the rig plan (`docs/rig-test-plan.md`) is next.
