# Port notes — Better Arrows, 1.21 … 1.21.11 + 26.2

> Historical Fabric port. For current loader support and build targets, see the [README](../README.md) and [version matrix](../stonecutter.properties.toml).

Stonecutter multiversion port from the single-version 26.2 codebase. Phase 1 (commits `558f8ab` …
`6d5126c`) converted the build and ported the common/server code; phase 2 (this revision, commits
`8f9d5b7` onward) reviewed phase 1 and ported the stuck-arrow rendering. This is the record required
by `MINECRAFT - TestRig\docs\porting-playbook.md` step 5. Runtime checks the rig must still make are in
`docs/rig-test-plan.md`; the render API facts per node are in `docs/render-api-map.md` (read its
"Phase 2 corrections" section first — two of its phase-1 claims were wrong).

Nothing here was launched. Every claim below comes from `javap` on the jars Loom/Gradle resolved, from
a bytecode audit of the built jars against every Minecraft version they claim, or from the compiler.

## Nodes → Minecraft range

| Stonecutter node | Minecraft range | Fabric API (compiled against, lowest of range) | Cloth Config | Mod Menu | Java |
|---|---|---|---|---|---|
| `1.21.1` | `>=1.21 <=1.21.1` | `0.102.0+1.21` | `15.0.140` | `11.0.4` | 21 |
| `1.21.3` | `>=1.21.2 <=1.21.3` | `0.106.1+1.21.2` | `16.0.143` | `12.0.1` | 21 |
| `1.21.4` | `1.21.4` (exact) | `0.119.4+1.21.4` | `17.0.144` | `13.0.4` | 21 |
| `1.21.5` | `1.21.5` (exact) | `0.128.2+1.21.5` | `18.0.145` | `14.0.2` | 21 |
| `1.21.8` | `>=1.21.6 <=1.21.8` | `0.128.2+1.21.6` | `19.0.147` | `15.0.2` | 21 |
| `1.21.10` | `>=1.21.9 <=1.21.10` | `0.134.1+1.21.9` | `20.0.149` | `16.0.1` | 21 |
| `1.21.11` | `1.21.11` (exact) | `0.141.6+1.21.11` | `21.11.153` | `17.0.0` | 21 |
| `26.2` (vcsVersion / active) | `~26.2` (as the original) | `0.158.0+26.2` | `26.2.155` | `20.0.2` | 25 |

`1.21.4`/`1.21.5` are exact versions: Fabric Loader 0.19.3 reads `~1.21.4` as `>=1.21.4 <1.22`
(BMP review 1, finding 3). `1.21.11` was `~1.21.11` until review 2 made it exact too: today it only
matches 1.21.11 (no later 1.21.x exists), but `~` would claim an untested 1.21.12 — the project rule
is exact ranges; same choice as Unusual Achievements. `26.2` keeps `~26.2`, the original 26.2
release's own range (all three mods keep it; no 26.2.x hotfix exists as of 2026-09).

Jars (`dist\`, copied from `versions/<node>/build/libs/`): `betterarrows-1.0+1.21-1.21.1.jar`,
`betterarrows-1.0+1.21.2-1.21.3.jar`, `betterarrows-1.0+1.21.4.jar`, `betterarrows-1.0+1.21.5.jar`,
`betterarrows-1.0+1.21.6-1.21.8.jar`, `betterarrows-1.0+1.21.9-1.21.10.jar`, `betterarrows-1.0+1.21.11.jar`,
`betterarrows-1.0+26.2.jar`. All 8 nodes `build` (main + client) in one invocation.

Every built `fabric.mod.json` was read back: minecraft range as above, `java >=21` (26.2 `>=25`),
`fabric-api >=<floor>`, `cloth-config *`; mixin configs `JAVA_21` (26.2 `JAVA_25`). Only the 1.21.1 jar
contains and declares `betterarrows.legacy.client.mixins.json`.

## Phase 1 review (phase 2, part a)

Severity: **Critical** = crash / won't load on a supported setup. **High** = visibly wrong behaviour.
**Medium** = wrong in specific situations. **Low** = metadata/docs.

| # | Sev | Finding | Fix |
|---|---|---|---|
| R1 | Critical | `AbstractArrowImpactMixin`'s `@WrapOperation` `@At(INVOKE)` target string still named `Lnet/minecraft/world/entity/projectile/arrow/AbstractArrow;playSound(...)` on every node. Phase 1 changed the import (the class moved at 1.21.11) but a target string is not touched by an import; before 1.21.11 Loom had no class of that name to remap it against and shipped it unresolved (the bytecode audit below showed `MISSING INVOKE ... x0` on all 11 pre-1.21.11 versions). With `defaultRequire: 1` the injection fails as `AbstractArrow` loads — every 1.21–1.21.10 jar would have crashed on the first arrow class load, on client and server. | Target string version-conditioned (`a63ebfe`). Now resolves on all 13 versions. |
| R2 | Critical | The client mixin config shipped with a literal `"compatibilityLevel": "${compat_level}"` on every node, 26.2 included (phase 1 templated `src/client/resources/*.mixins.json` but only configured `processResources`, not `processClientResources`). Phase 1's "byte-identical to baseline" claim was wrong for this file: the baseline has `JAVA_25`. | `build.gradle.kts` templates every `ProcessResources` task. The 26.2 client config is now byte-identical to the baseline again. |
| R3 | High | `SoundType.METAL` was dropped from the hard bounce group on every node, 26.2 included, when `IRON`/`SPAWNER` were split out into conditional calls. METAL exists on all 8 nodes (javap), so iron/gold/diamond blocks etc. lost their ricochet (fell back to the default `{0.5, 0.5}`). | Restored (`8f9d5b7`). The 26.2 bounce table now references the same 70 `SoundType` constants as the baseline, in the same groups (bytecode). |
| R4 | Medium | `Compat.markNeedsSync` set `Entity#hurtMarked` before 1.21.11. That is a different flag (an extra unconditional motion packet). The flag vanilla's deflection raises is `hasImpulse`, which 1.21.11 renamed to `needsSync`: `Projectile#deflect` does `putfield hasImpulse` at offset 22 on 1.21.1/1.21.10 and `putfield needsSync` at the same offset on 1.21.11/26.2; `ServerEntity#sendChanges` reads the same field at the same two sites and clears it at the same place; `hasImpulse` is absent from 1.21.11/26.2 and `needsSync` absent before. | `hasImpulse` on `<1.21.11` (`8f9d5b7`). |
| R5 | Low | `render-api-map.md`: the layer-registration callback is called `LivingEntityFeatureRendererRegistrationCallback` on every 1.21.x floor (0.102.0 … 0.141.6) — only 26.2's floor has `LivingEntityRenderLayerRegistrationCallback`. And `entityCutout` did not vanish on 1.21.11, it moved to `RenderTypes.entityCutout(Identifier)`. | Corrected in that file. |

Checked and OK (evidence):
- **`hurt` vs `hurtOrSimulate`**: `AbstractArrow#onHitEntity` invokes `Entity.hurt(DamageSource,F)Z` at offset 301 on 1.21.1
  and `Entity.hurtOrSimulate` at 301 on 1.21.3 and 1.21.10; the built jars' targets resolve on 1.21
  (`method_5643`) and on 1.21.2 (`method_64420`) as well. The HEAD+RETURN capture is unchanged:
  HEAD stashes `getArrowCount()`, RETURN commits only if it went up (26.2 bytecode identical apart from
  the wrapper/helper split). The count path (`getArrowCount`/`setArrowCount` at 347/352, after the
  `isClientSide`/`getPierceLevel` check at 330/337) is the same on every node.
- **`isBlocking()` on 1.21.1**: its bytecode is exactly `getItemBlockingWith() != null` on 1.21.3
  (isUsingItem, non-empty use item, `UseAnim.BLOCK`, `getUseDuration - useItemRemaining >= 5`).
- **`AbstractArrow` package**: `projectile/` up to 1.21.10, `projectile/arrow/` from 1.21.11 (see R1 for
  the string it missed).
- **`SoundType` table**: `IRON` from 1.21.5, `SPAWNER` from 1.21.3 (also in 1.21.2, audit), `RESIN_BRICKS`
  from 1.21.4, `SHELF` from 1.21.10 (also in 1.21.9, audit); nothing else conditional; nothing that exists
  on a version is left out (after R3).
- **Payload/codec/attachment**: `VAR_LONG` on 1.21.1 only; `canSend` guards untouched; the attachment
  methods (`getAttachedOrElse`/`setAttached`/`removeAttached`) are `AttachmentTarget` defaults that Fabric
  API injects into `Entity` — present in every floor, 0.102.0 … 0.158.0.
- **Ranges inside nodes**: see "Boundary check inside node ranges" — every jar resolves against every
  Minecraft version it claims.

## Rendering (phase 2, part b)

### Structure
- `client/render/StuckArrowCore` — ALL the placement math, version-free: resolve once and freeze in the
  anchor bone's space, `EMF_` anchor logic, `DEPTH_PENALTY`, ray-enter from outside / slab walk inside,
  quaternion from the flight direction, yaw-delta compensation, scale neutralisation with the
  div-by-zero guard, the early-exit tree walk, the per-extraction duplicate guard, the 4-per-frame
  resolve cap, the 120-attempt give-up (in `StuckArrowClientCache`), NaN guards, both debug log lines.
  Moved verbatim from the 26.2 `StuckArrowRenderLayer`: `scoreCube`, both ray functions, `clamp`,
  `depth`, `isUsable`, `safeInverse`, `lastSegment`, `isInjectedNode` are bytecode-identical to the
  26.2 originals after constant-pool normalisation; `resolve`/`searchCubes`/`renderMatching`/
  `renderArrow` differ only by instance→static slot shifts and by taking position/body yaw/head yaw/
  pass token as parameters instead of reading the render state, plus two small interfaces:
  `ModelRoots` (which parts the model draws, under which pre-transform) and `ArrowDrawer` (how one
  arrow model is drawn at the prepared pose).
- `client/render/StuckArrowRenderLayer` — the per-generation adapter (one class per branch).
- `client/render/LegacyModelRoots` + `client/legacymixin/*Accessor` — 1.21.1 node only.
- `StuckArrowClientCache#describeForDiagnostics()` — test instrumentation, all nodes, called by nothing
  in the mod. The rig probes by reflection, and the cache's per-target entries sit behind
  `HashMap$Values`/iterator classes that module encapsulation keeps closed to `setAccessible`, so
  without it the rig could only count targets. Format in `docs/rig-test-plan.md` §1.

### Per generation

| Generation | Nodes | Layer entry / data | Model roots | Arrow drawn with | World-entity bracket | Vanilla stuck arrows |
|---|---|---|---|---|---|---|
| 4 | 26.2 | `submit(PoseStack, SubmitNodeCollector, int, S, ...)`, render state | `singleRoot(model.root())` | `submitModel(..., Identifier texture, ...)` — the original call | `submitEntities` HEAD/RETURN | `numStuck(AvatarRenderState)` |
| 3 | 1.21.10, 1.21.11 | same | same | `submitModel(..., arrowModel.renderType(texture), ...)` — exactly what 26.2's texture overload does (`javap -c OrderedSubmitNodeCollector`: default method → `model.renderType(texture)` → RenderType overload, same other args) | `submitEntities` (package `state`, not `state.level`) | `numStuck(AvatarRenderState)` |
| 2 | 1.21.3, 1.21.4, 1.21.5, 1.21.8 | `render(PoseStack, MultiBufferSource, int, S, ...)`, render state | same | `arrowModel.setupAnim(state)` + `renderToBuffer(pose, buffers.getBuffer(arrowModel.renderType(texture)), light, NO_OVERLAY)` — what 26.2's `ModelFeatureRenderer#prepareModel` does with a submitted model (javap: `setupAnim` then `renderToBuffer`, untinted). A glowing entity's outline comes from the `MultiBufferSource` it is drawn into (vanilla hands the entity an `OutlineBufferSource`), which is what `state.outlineColor` does on 26.2 | `renderEntity` HEAD/RETURN (see below) | `numStuck(PlayerRenderState)` |
| 1 | 1.21.1 (runs on 1.21) | `render(PoseStack, MultiBufferSource, int, T entity, 6 floats)`, live entity; list + pass token live on the entity | `LegacyModelRoots` | the arrow entity renderer with a dummy `Arrow` (yRot 90, xRot 0), as vanilla's own 1.21.1 `ArrowLayer` does — no hitbox/shadow/fire (renderer called directly, not via the dispatcher) | `renderEntity` HEAD/RETURN | `numStuck(LivingEntity)` on the entity |

Texture: always the plain arrow texture, as in the original (it never distinguished tipped/spectral).
The arrow model's render type is `RenderType.entityCutout` on 1.21.2–1.21.10, `RenderTypes.entityCutout`
on 1.21.11 and `RenderTypes.entityCutoutCull` on 26.2 (javap of each `ArrowModel` constructor's lambda) —
in every case the type vanilla draws flying arrows with; 1.21.1's `ArrowRenderer` uses
`RenderType.entityCutout` too.

**1.21.1 arrow geometry = `ArrowModel`.** 1.21.1's `ArrowRenderer#render` applies `Y(yRot - 90)`, `Z(xRot)`,
then `X(45°)`, `scale(0.05625)` (= 0.9/16), `translate(-4,0,0)` and draws the 16×4 cross quads and the
4×4 back quad at x = -7 (-11 px after the translate). 1.21.2's `ArrowModel` is that geometry as a model
(cross box x −12…4, back at −11 scaled 0.8, π/4 rotations, whole mesh scaled 0.9). With yRot 90 / xRot 0
both leading rotations are the identity, so the drawn arrow is the bare geometry with +X along the
flight direction — what every other branch draws. The dummy is cached per level behind a weak
reference (so it is re-created after a garbage collection — vanilla's own `ArrowLayer` builds one per
arrow per frame), never ticked (no shake). Re-checked in review 2 with `javap -c` of 1.21.1
`ArrowRenderer#render` and `ArrowLayer#renderStuckItem` (same constructor, `ItemStack.EMPTY`, null weapon).

**1.21.1 model roots.** 1.21.1 has no `Model#root()`; each base class stores and draws its parts its own
way, often under its own baby transform. `LegacyModelRoots` reproduces, per base class, what its
`renderToBuffer` does before `ModelPart#render` (every constant from `javap -c`): `HierarchicalModel`
(root, nothing else; also `Colorable*`), `AgeableHierarchicalModel` (young: `scale(youngScaleFactor)`,
`translate(0, bodyYOffset/16, 0)`), `CamelModel` (young: `scale(0.45)`, `translate(0, 1.834375, 0)`),
`AgeableListModel` (young: head list under `scale(1.5/babyHeadScale)` if `scaleHead` then
`translate(0, babyYHeadOffset/16, babyZHeadOffset/16)`, body list under `scale(1/babyBodyScale)` then
`translate(0, bodyYOffset/16, 0)`; `TurtleModel` wraps everything in `translate(0, -0.08, 0)` while the egg
belly shows), `ListModel` (parts in order), `LlamaModel` and `RabbitModel` (their own part lists and
baby — for the rabbit also adult — transforms). This covers the model of every vanilla living entity
drawn by a `LivingEntityRenderer` on 1.21.1 (enumerated from `javap` of `net/minecraft/client/model`).
Part names: the walk needs a stable path per part and uses the path depth for `DEPTH_PENALTY`; top-level
parts carry no names on 1.21.1, so humanoid/player parts get the names 1.21.2 gave them, overlays under
their base part (`/head/hat`, `/body/jacket`, `/left_arm/left_sleeve`, …; javap of 1.21.3's
`HumanoidModel`/`PlayerModel` constructors: `hat = head.getChild("hat")` etc.) — so the inflated hat
shell loses to the head bone exactly as on later versions (G25). Llama/rabbit parts get their layer
names; anything else is `/#<n>` in drawing order.

**1.21.1 body yaw.** Nothing hands the layer the body yaw the renderer rotated the model by, so it is
recomputed exactly as `LivingEntityRenderer#render` does (javap offsets 40–190: lerped `yBodyRot`, or on
a living mount the head yaw clamped to ±85° of the mount's body plus a fifth of the excess past 50°) —
the same value later versions store as `LivingEntityRenderState#bodyRot` (`solveBodyRot`). Position:
`lerp(partialTick, xOld, getX())`, as `LevelRenderer#renderEntity` does.

### The GUI-pose bracket (G17) per generation — proof
- **1.21.9+ (1.21.10, 1.21.11, 26.2)**: `LevelRenderer#submitEntities(PoseStack, LevelRenderState,
  SubmitNodeCollector)`, unchanged from 26.2. It is the only caller of `EntityRenderDispatcher#submit`
  in `LevelRenderer` (1.21.10/1.21.11: called from the main-pass lambda `method_62214` with a fresh
  `PoseStack`; 26.2: from `submitFeatures`). Camera from `levelRenderState.cameraRenderState.pos`
  (fields exist on 1.21.10/1.21.11, package `state`).
- **Before 1.21.9** there is no `submitEntities`. Entities are drawn immediately, one
  `private renderEntity(Entity, double camX, double camY, double camZ, float, PoseStack,
  MultiBufferSource)` per entity — the only caller of `EntityRenderDispatcher#render` in
  `LevelRenderer`: 1.21.1 from `renderLevel` (offset 1074), 1.21.2–1.21.8 from `renderEntities`
  (offset 218), identical descriptor on all five nodes (and on 1.21, 1.21.2, 1.21.6, 1.21.7: audit).
  `renderEntity` draws the entity at `lerp(xOld, getX()) - camX`, so its three doubles are the camera
  the pose is built around — used as `entitySubmitCameraPos`. The inventory preview reaches the entity
  renderer through `EntityRenderDispatcher` directly, never through `renderEntity`.
- **Why not Fabric's world render events**: the playbook trap (G17) is about `START_MAIN`/`END_MAIN`; the
  old `WorldRenderEvents.BEFORE/AFTER_ENTITIES` would bracket the same loop on 1.21.1–1.21.8 but the
  mixin gives the exact per-entity call and the camera, and needs no API that a floor may lack (the
  1.21.10 floor has neither event family).
- **Untransformed-pose check (1.21.1–1.21.8 only)**: the world pass hands `renderEntity` a fresh
  `PoseStack` that nothing transforms on the way (javap: 1.21.1 `new PoseStack` at 728 → `aload 24` at
  1070 with no use in between; 1.21.2–1.21.8 `new PoseStack` in `method_62214` → `renderEntities` →
  `aload_1` passed straight to `renderEntity`, no other use). The view rotation is in RenderSystem's
  model-view matrix. A pass that calls this private method with a view transform baked into the pose
  stack (a shader mod's shadow pass calls it through an invoker) would otherwise open the bracket and
  freeze a rotated resolution; such a call keeps it closed and does not count as "seen", so fail-open
  still applies if every call looks like that. 1.21.9+ is left exactly as 26.2.
- Fail-open and `require = 0` on both injections, on every node, as in the original.

### Mixin target audit (built jars vs Minecraft jars)
Loom 1.17 writes intermediary names straight into the mixin annotations (no refmap), so the built jars
themselves were audited (scratch tool `BaMixinAudit.java`, java.lang.classfile): for every mixin in
every config the jar declares — target class present; each `method` selector resolves (with overload
count); each `@At(INVOKE)` target occurs in the target method's bytecode; `@Inject` handler parameters
match the target descriptor; each `@Accessor` field exists with the accessor's type; each `@Invoker`
method exists. Run against the Minecraft jar of **every version each jar claims**: 1.21, 1.21.1, 1.21.2,
1.21.3, 1.21.4, 1.21.5, 1.21.6, 1.21.7, 1.21.8, 1.21.9, 1.21.10, 1.21.11 (rig cache
`client-intermediary.jar`) and 26.2 (Loom's deobf jars). **0 problems on all 13** (before R1: 1 on each
pre-1.21.11 version).

| Mixin | Member | 1.21 / 1.21.1 | 1.21.2 – 1.21.8 | 1.21.9 – 1.21.11 | 26.2 |
|---|---|---|---|---|---|
| AbstractArrowImpactMixin | `@Inject onHitBlock` HEAD / RETURN | `method_24920(class_3965)` | same | same | `onHitBlock(BlockHitResult)` |
| | `@WrapOperation onHitBlock` → INVOKE `playSound(SoundEvent,FF)` | `class_1665.method_5783` ×1 | same | same | `AbstractArrow.playSound` ×1 |
| AbstractArrowMixin | `@WrapOperation onHitEntity` → INVOKE | `class_1297.method_5643` (`hurt`) ×1 | `method_64420` (`hurtOrSimulate`) ×1 | same | `Entity.hurtOrSimulate` ×1 |
| | `@Inject onHitEntity` HEAD / RETURN | `method_7454(class_3966)` | same | same | `onHitEntity` |
| LivingEntityArrowCountMixin | `@Inject setArrowCount` HEAD | `class_1309.method_6097(I)` | same | same | `setArrowCount(I)` |
| ArrowLayerMixin (require 0) | `@Inject numStuck` RETURN | `class_973.method_22134(class_1309)` | `method_22134(class_10055 PlayerRenderState)` | `method_22134(class_10055 AvatarRenderState)` | `numStuck(AvatarRenderState)` |
| LevelRendererSubmitEntitiesMixin (require 0) | HEAD / RETURN | `class_761.method_22977(class_1297,DDDF,class_4587,class_4597)` renderEntity | same | `method_72916(class_4587,class_11658,class_11659)` submitEntities | `submitEntities` |
| LivingEntityRenderStateMixin | `@Mixin` target | `class_1309` LivingEntity | `class_10042` LivingEntityRenderState | same | `LivingEntityRenderState` |
| LivingEntityRendererExtractStateMixin | `@Inject` HEAD | `class_922.method_4054(class_1309,FF,class_4587,class_4597,I)` render | `method_62355(class_1309,class_10042,F)` extractRenderState | same | `extractRenderState` |
| ModelPartAccessor | `cubes` / `children` | `class_630.field_3663` / `field_3661` | same | same | same names |
| AgeableListModelAccessor (1.21.1 only) | 2 invokers, 6 fields | `class_4592`: `method_22946`/`method_22948`, `field_20915…20920` | — | — | — |
| AgeableHierarchicalModelAccessor | 2 fields | `class_8184.field_42875/42876` | — | — | — |
| LlamaModelAccessor / RabbitModelAccessor / TurtleModelAccessor | 8 / 12 / 1 fields | `class_578` / `class_596` / `class_614` | — | — | — |

(`class_10055` is one intermediary class whose Mojang name changed from `PlayerRenderState` to
`AvatarRenderState` at 1.21.9.) Per-version raw output: scratchpad `audit\<node>_on_<mc>.txt`.

### Boundary check inside node ranges
Scratch tool `BaRefCheck.java` (RefCheck from the BMP review, extended to include mixin classes, whose
bodies are merged into Minecraft classes): every `net/minecraft/*` and `net/fabricmc/fabric/*` class,
field and method each jar references, plus inherited abstract methods, resolved against each Minecraft
version the jar claims + the node's Fabric API floor. Result on all 13 (jar, version) pairs: the only
unresolved references are `LivingEntity.getAttachedOrElse/setAttached/removeAttached` — present in the
26.2 baseline too, they are `AttachmentTarget` default methods Fabric API injects into `Entity` at
runtime, and every floor's `fabric-data-attachment-api-v1` has them and declares the injection. So the
1.21.1 jar links on **1.21**, the 1.21.3 jar on **1.21.2**, the 1.21.8 jar on **1.21.6/1.21.7**, the
1.21.10 jar on **1.21.9** — as far as linkage can show.

## Version conditions (every `//?` in the tree)

| # | File | What differs | Versions | Verified |
|---|---|---|---|---|
| 1 | `compat/Compat.java` `id` | `ResourceLocation` → `Identifier` | `>=1.21.11` Identifier | javap (phase 1) |
| 2 | `compat/Compat.java` `markNeedsSync` | `hasImpulse` → `needsSync` (R4) | `>=1.21.11` needsSync | javap -c `Projectile#deflect`, `ServerEntity#sendChanges` |
| 3 | `compat/Compat.java` `isBlocking` | `isBlocking()` on 1.21.1 | `>=1.21.3` getItemBlockingWith | javap -c both bodies |
| 4 | `compat/Compat.java` `playS2C` | `playS2C()` → `clientboundPlay()` | `>=26.2` | javap of each floor's networking module (phase 1) |
| 5 | `compat/Compat.java` `unitVec3` | no `Direction#getUnitVec3` on 1.21.1 | `>=1.21.3` | javap (phase 1) |
| 6 | `compat/Compat.java` `LONG` | no `ByteBufCodecs.LONG` on 1.21.1 | `>=1.21.3` | javap (phase 1) |
| 7 | `mixin/AbstractArrowMixin.java`, `mixin/AbstractArrowImpactMixin.java` imports | `AbstractArrow` package | `>=1.21.11` `.arrow` | jar tf (phase 1) |
| 8 | `mixin/AbstractArrowImpactMixin.java` `@WrapOperation` target | same package, inside the target string (R1) | `>=1.21.11` | bytecode audit, all 13 versions |
| 9 | `mixin/AbstractArrowMixin.java` `@WrapOperation` | `hurt` vs `hurtOrSimulate` | `>=1.21.3` | javap -c `onHitEntity` offset 301; audit |
| 10 | `mixin/AbstractArrowImpactMixin.java` bounce table | `IRON` ≥1.21.5, `SPAWNER` ≥1.21.3, `RESIN_BRICKS` ≥1.21.4, `SHELF` ≥1.21.10, each added to its original group | per constant | javap `SoundType` all nodes; 26.2 constant set = baseline |
| 11 | `network/ArrowStuckPayload.java` | `ID` type | as #1 | as #1 |
| 12 | `client/BetterArrowsModClient.java` | callback `LivingEntityRenderLayerRegistrationCallback` (26.2) vs `LivingEntityFeatureRendererRegistrationCallback` (all 1.21.x floors); `LivingEntityRenderer<?,?>` + `(T, M)` helper on 1.21.1 vs `<?,?,?>` + `(S, M)` | 26.2 / 1.21.3–1.21.11 / 1.21.1 | javap of every floor's rendering module: 0.102.0 `register(RenderLayer<T extends LivingEntity, ...>)`, 0.106.1 … 0.141.6 `register(RenderLayer<T extends EntityRenderState, ...>)` |
| 13 | `client/render/StuckArrowRenderLayer.java` | the four branches in the table above; `ArrowModel` package (`model` → `model.object.projectile` at 1.21.11); `SubmitNodeCollector` vs `MultiBufferSource` | 26.2 / ≥1.21.10 / ≥1.21.3 / 1.21.1 | javap: `RenderLayer` abstract method per node, `OrderedSubmitNodeCollector#submitModel` overloads (1.21.10/1.21.11: RenderType only), `Model#renderType`/`root`/`renderToBuffer(PoseStack,VertexConsumer,II)` on 1.21.3–1.21.11, `ArrowModel` ctor + renderType lambda per node |
| 14 | `client/render/LegacyModelRoots.java`, `client/legacymixin/*` | whole files | `<1.21.3` | javap -c of each model's `renderToBuffer`; audit of every accessor on 1.21 and 1.21.1 |
| 15 | `client/mixin/ArrowLayerMixin.java` | handler parameter `AvatarRenderState` / `PlayerRenderState` / `LivingEntity` | ≥1.21.10 / ≥1.21.3 / 1.21.1 | javap `ArrowLayer#numStuck` per node; audit |
| 16 | `client/mixin/LevelRendererSubmitEntitiesMixin.java` | `submitEntities` (+ `LevelRenderState` package `state.level` on 26.2, `state` on 1.21.10/1.21.11) vs `renderEntity` | ≥1.21.10 / <1.21.10 | javap (see "GUI-pose bracket"); audit incl. 1.21.9 |
| 17 | `client/mixin/LivingEntityRenderStateMixin.java` | target `LivingEntityRenderState` vs `LivingEntity` | ≥1.21.3 / 1.21.1 | javap; audit |
| 18 | `client/mixin/LivingEntityRendererExtractStateMixin.java` | `extractRenderState(LivingEntity, LivingEntityRenderState, F)` vs `render(LivingEntity, F, F, PoseStack, MultiBufferSource, I)` | ≥1.21.3 / 1.21.1 | javap -c 1.21.1 `render` (list/pass stamped before model and layers, offsets 0–626); audit |
| 19 | `client/LevelRenderTracker.java` | camera setter from three doubles + `isUntransformed` | <1.21.10 | — |
| 20 | `build.gradle.kts` | `betterarrows.legacy.client.mixins.json` shipped and declared only on node 1.21.1 (a line filter on `fabric.mod.json`, which must stay valid JSON for Loom) | 1.21.1 | jar read-back |

The legacy mixin config is `"required": false`: if an accessor ever failed to apply, the cast in
`LegacyModelRoots` throws inside the layer's try/catch — logged once, no arrows on that model — rather
than refusing to start. The rig's log/mixin audit still reports it.

## 26.2 unchanged vs `a45f705`
The 26.2 jar was compared with `TestRig\baseline\26.2\betterarrows-1.0.jar`:
- **Entries**: baseline + `compat/Compat` + `StuckArrowCore` (+ 4 nested) − `StuckArrowRenderLayer$Best`
  (moved into the core).
- **Resources**: identical except `fabric.mod.json` (`"fabric-api": ">=0.158.0"`, baseline `"*"` — the
  playbook floor rule, as BMP) and the manifest. Both mixin configs byte-identical (after R2).
- **Bytecode** (`javap -c -p`, constant-pool normalised), unchanged: `BetterArrowsModClient`,
  `LevelRenderTracker`, `StuckArrowClientCache$Entry`/`$Target`, `StuckArrowsAccess`, all five client
  mixins, the config classes, `LivingEntityArrowCountMixin`, `StuckArrowRecord`. Changed, all
  behaviour-neutral: `StuckArrowClientCache` (every method identical; one added, never called by the
  mod: `describeForDiagnostics()`, a read-only snapshot for the rig — see below),
  `BetterArrowsMod`/`ArrowStuckPayload` (calls go through `Compat`, which on 26.2 calls
  exactly what the baseline called), `AbstractArrowMixin` (wrapper + `@Unique` helper split,
  `Compat.isBlocking` = `getItemBlockingWith() != null`), `AbstractArrowImpactMixin` (`Compat.unitVec3` =
  `getUnitVec3()`, `Compat.markNeedsSync` = `needsSync = true`, bounce-table constants split into extra
  calls with the same group values — same 70 constants, none in two groups, so the `IdentityHashMap`
  is identical), `StuckArrowRenderLayer` → `StuckArrowCore` (see "Structure": the math is identical
  and the 26.2 layer makes the same `submitModel` call with the same arguments). Re-checked in review
  2: `scoreCube`, both ray functions, `clamp`, `depth`, `isUsable`, `safeInverse`, `lastSegment`,
  `isInjectedNode` bytecode-equal to the baseline's; source diff of `resolve`/`searchCubes`/
  `renderMatching`/`renderArrow` shows only the parameter plumbing. Review 2 then added one deliberate
  26.2 change, on the failure path only: `StuckArrowCore#unwind` in the layer's catch block (see
  "Review 2").

## Review 2 (independent review of phase 2)
Full write-up: `docs/review-2.md`. Code change: `StuckArrowCore#unwind`, called from every adapter's
catch block — an exception thrown part-way through the walk used to leave its pushed poses on the
stack, which the "log once, draw nothing" containment did not undo; the entity pass then ended with
`LevelRenderer#checkPoseStack` throwing "Pose stack not empty" (a crash), or drew everything after it
offset. Present in the 26.2 original too; normal-play behaviour unchanged on every node. Rebuilt all 8
nodes, `dist\` refreshed. Linkcheck (`TestRig\tools\linkcheck`, first run of that tool): every jar
against every version it claims — the only errors are the 6 `getAttachedOrElse`/`setAttached`/
`removeAttached` references, which the 26.2 baseline jar reports identically: they are Fabric API
interface-injected (`AttachmentTarget` onto `Entity`), which the tool does not model yet.

Known, accepted differences found in review 2 (details there):
- **G17 on 1.21–1.21.8 is armed later than on 26.2.** The fail-open flag is set by the first
  untransformed `renderEntity` call — the first time any entity other than yourself is drawn in the
  world — while 26.2's `submitEntities` runs every frame. Until then a GUI preview could resolve. In
  26.2's design the only GUI previews that can show an entity with records are mount screens, and a
  ridden mount is always drawn in the world (culling is skipped for `hasIndirectPassenger`), so this is
  not reachable in practice. Revisit if the local player ever receives its own hits (finding 3).
- **Baby llamas on 1.21/1.21.1**: `LlamaModel` draws its baby parts under non-uniform scales; the
  scale neutralisation (unchanged from 26.2) leaves a slight skew and a few degrees of direction error
  on those parts only. Same math 26.2 applies to any non-uniformly scaled pose.

## Version gaps
1. **Modded entity models on 1.21 / 1.21.1 only** (F4). A model class that extends `EntityModel`
   directly and draws its parts in its own `renderToBuffer` (i.e. none of `HierarchicalModel`,
   `AgeableHierarchicalModel`, `AgeableListModel`, `ListModel`) exposes no parts on 1.21.1, so arrows on it
   stay unresolved and invisible (vanilla's own random arrows are only ever drawn on players, which are
   covered). Every vanilla living entity model is covered, and modded models built on the vanilla base
   classes are too. From 1.21.2 every model has `Model#root()` and this gap does not exist.

   **Approved in review 2** (`docs/review-2.md`, "Gap decision"). Who is affected: modded mobs whose
   model is the Blockbench / MCreator "Modded Entity" template (`extends EntityModel`, `renderToBuffer`
   calls `part.render` itself) — the well-built ones extend `HierarchicalModel`/`AgeableListModel`
   (covered), and GeckoLib mobs are not drawn by a `LivingEntityRenderer` on any version, so they are no
   version gap. What they get: vanilla's behaviour (no stuck arrows), never a misplaced one. Why it is
   not closed now: the only exact fix is to record which parts the model's own `renderToBuffer` draws
   under which pose (a hook in `ModelPart#render`), and Sodium — in most 1.21.1 packs — takes over that
   method from a HEAD injection, so whether the recording ever runs depends on injector order that can
   neither be verified offline nor exercised by the rig (it has no modded mob). The cheaper fix, taking
   every `ModelPart` field of the model as a root, cannot see transforms the model applies in its own
   `renderToBuffer` and would draw floating arrows — "a missing arrow beats a floating one" (HANDOFF).
   Follow-up design, if players ask: during our layer, re-invoke the model's `renderToBuffer` with a
   no-op `VertexConsumer` (Sodium only takes over for its own buffer writers) while a `ModelPart#render`
   HEAD hook records top-level parts and their pose relative to the layer's pose; use it only for model
   classes `LegacyModelRoots` does not know.

## Open questions / not provable offline (the rig must check these first)
- **Everything at runtime** — nothing was launched. Most important, in order: (1) boot + mixin audit on
  every version incl. 1.21, 1.21.2, 1.21.6, 1.21.7, 1.21.9 (R1 would have crashed there); (2) the
  1.21.1 legacy walk — arrows on baby mobs, llama, rabbit, turtle with egg, camel, armadillo land on the
  mesh; (3) `LevelRenderTracker.seenLevelEntitySubmit` becomes true on 1.21.1–1.21.8 (proves the
  `renderEntity` hook and the untransformed-pose check agree with reality); (4) the inventory/GUI-pose
  guard on each generation; (5) the 1.21.1 dummy-arrow draw looks like the other versions' arrow.
- `hasImpulse` vs `hurtMarked` (R4) is a bytecode argument, not an observation: a ricochet on 1.21.x
  should look as smooth as on 26.2.
- Iris/Sodium were not available to test the shadow-pass reasoning behind the untransformed-pose check.
