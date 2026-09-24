# Render API map — 1.21.1 … 1.21.11 + 26.2

Facts only, gathered with `javap -p` (and `-c` where it matters) against each node's own mapped
`minecraft-common.jar` / `minecraft-clientonly.jar` under
`%USERPROFILE%\.gradle\caches\fabric-loom\minecraftMaven\...` (obfuscated nodes, official Mojang
mappings applied by Loom) and `%USERPROFILE%\.gradle\caches\fabric-loom\26.2\` (unobfuscated), plus
the Fabric API module jars nested inside each node's `fabric-api-<version>.jar` under
`META-INF/jars/`. Nothing here is guessed from training-data memory of post-1.21.6/26.x APIs, per
the playbook's rule 3 — every class/method/field below was resolved directly. This is the phase-2
handoff: **nothing in this document was implemented**, per the phase-1 scope (rendering explicitly
not ported). Written for whoever ports `StuckArrowRenderLayer`, `ArrowLayerMixin`,
`LevelRendererSubmitEntitiesMixin`, `LivingEntityRendererExtractStateMixin`,
`LivingEntityRenderStateMixin`, `ModelPartAccessor`, `client/state/StuckArrowsAccess`,
`LevelRenderTracker`, and the layer registration in `BetterArrowsModClient`.

## Phase 2 corrections (read first)

Phase 2 implemented the rendering on every node (see `docs/port-notes.md` → "Rendering"). Checking
this map against the jars turned up these corrections; the sections below are otherwise accurate.

- **Layer registration callback name.** On every 1.21.x Fabric API floor (0.102.0, 0.106.1, 0.119.4,
  0.128.2+1.21.5, 0.128.2+1.21.6, 0.134.1, 0.141.6) the callback is
  `LivingEntityFeatureRendererRegistrationCallback` (javap of each floor's `fabric-rendering-v1`);
  `LivingEntityRenderLayerRegistrationCallback` exists only in 26.2's floor. Signatures: 0.102.0
  `registerRenderers(EntityType, LivingEntityRenderer<?,?>, RegistrationHelper, Context)` with
  `register(RenderLayer<T extends LivingEntity, ? extends EntityModel<T>>)`; 0.106.1 … 0.141.6
  `LivingEntityRenderer<?,?,?>` with `register(RenderLayer<T extends EntityRenderState, ...>)`.
- **`entityCutout` on 1.21.11 did not disappear — it moved** to
  `net.minecraft.client.renderer.rendertype.RenderTypes.entityCutout(Identifier)` (26.2:
  `RenderTypes.entityCutoutCull`). Phase 2 does not call either: it uses `Model#renderType(texture)`,
  which is what 26.2's `submitModel(..., Identifier, ...)` default method itself does.
- **The 1.21.10 floor's missing world render events are irrelevant**: phase 2 brackets world entity
  rendering with a mixin on every node (`submitEntities` from 1.21.9, the per-entity private
  `renderEntity` before), never with Fabric events.
- **1.21.1 does not need hand-written arrow geometry**: vanilla 1.21.1's own `ArrowLayer` draws a stuck
  arrow by rendering a dummy `Arrow` through the entity renderer, and 1.21.1's `ArrowRenderer` geometry
  is exactly what 1.21.2 turned into `ArrowModel`. Phase 2 does the same.
- **1.21.1 has no `Model#root()`**, which this map did not say: only `HierarchicalModel` has `root()`;
  `AgeableListModel`, `ListModel`, `LlamaModel`, `RabbitModel` keep their parts elsewhere and draw them
  under their own baby transforms. See `LegacyModelRoots`.

## The four generations (summary)

| Gen | Nodes | `LivingEntityRenderer` shape | Arrow-count render state | World-entity submit hook |
|---|---|---|---|---|
| **1** | `1.21.1` | `render(T, float, float, PoseStack, MultiBufferSource, int)` — generic on the live entity `T`, no render-state extraction at all | none — `ArrowLayer.numStuck(T)` reads `LivingEntity` directly | none — `LevelRenderer` calls a private `renderEntity(Entity, ...)` inline from `renderLevel`; no `submitEntities`, no `SubmitNodeCollector` |
| **2** | `1.21.3`, `1.21.4`, `1.21.5`, `1.21.8` | `render(S, PoseStack, MultiBufferSource, int)` — render-state (`S extends LivingEntityRenderState`) exists, `extractRenderState(T, S, float)` exists, but still the OLD buffer-based `render`, not `submit` | `PlayerRenderState.arrowCount` (int field) | still none — same private `renderEntity(...)` call inside `renderLevel`, no `SubmitNodeCollector` anywhere in `LevelRenderer` |
| **3** | `1.21.10`, `1.21.11` | `submit(S, PoseStack, SubmitNodeCollector, CameraRenderState)` — the collector architecture begins | `AvatarRenderState.arrowCount` (renamed from `PlayerRenderState`); `ArrowRenderState` now flows through `StuckInBodyLayer<M, S>`'s second type param | `LevelRenderer.submitEntities(PoseStack, LevelRenderState, SubmitNodeCollector)` **first appears here** — narrower than assumed; 1.21.9/1.21.10 is the real boundary, not "somewhere before 1.21.6" |
| **4** | `26.2` | identical shape to Gen 3, but `CameraRenderState`/`LevelRenderState` move to a `.state.level` sub-package, `LevelRenderer.renderLevel` is renamed to `LevelRenderer.render`, `RenderType` moves to `.rendertype`, and `SubmitNodeCollector` gains a `submitModel(Model, S, PoseStack, Identifier, int, int, int, CrumblingOverlay)` overload that takes the texture directly instead of a `RenderType` | same as Gen 3 | `submitEntities` present, same shape as Gen 3 modulo the package move |

1.21.11 sits with Gen 3 structurally (same method shapes) but already carries several of the
**package-only** moves that land at 26.2 too (`AbstractArrow` → `.projectile.arrow`,
`ResourceLocation` → `Identifier`, `PlayerModel` → `.model.player`, `ArrowModel` →
`.model.object.projectile`, `RenderType` → `.rendertype`) — see the per-class tables below for
exactly which move lands where. Only `CameraRenderState`/`LevelRenderState`'s `.state.level` move,
`LevelRenderer.renderLevel` → `render`, and the new `submitModel(Identifier, ...)` overload wait
until 26.2.

## `LivingEntityRenderer`

| Node | Type params | Render/submit method | `extractRenderState` |
|---|---|---|---|
| 1.21.1 | `<T extends LivingEntity, M extends EntityModel<T>>` | `render(T, float, float, PoseStack, MultiBufferSource, int)` | does not exist |
| 1.21.3–1.21.8 | `<T extends LivingEntity, S extends LivingEntityRenderState, M extends EntityModel<? super S>>` | `render(S, PoseStack, MultiBufferSource, int)` | `extractRenderState(T, S, float)` |
| 1.21.10–1.21.11 | same as above | `submit(S, PoseStack, SubmitNodeCollector, net.minecraft.client.renderer.state.CameraRenderState)` | `extractRenderState(T, S, float)` |
| 26.2 | same as above | `submit(S, PoseStack, SubmitNodeCollector, net.minecraft.client.renderer.state.level.CameraRenderState)` | `extractRenderState(T, S, float)` |

`LivingEntityRenderer` implements `RenderLayerParent<T, M>` on 1.21.1 and `RenderLayerParent<S, M>`
from 1.21.3 onward (see below).

## `RenderLayer<S, M>` (entity layers) and `RenderLayerParent`

| Node | `RenderLayer` type params | Abstract method |
|---|---|---|
| 1.21.1 | `<T extends Entity, M extends EntityModel<T>>` | `abstract void render(PoseStack, MultiBufferSource, int, T, float, float, float, float, float, float)` (10 args) |
| 1.21.3–1.21.8 | `<S extends EntityRenderState, M extends EntityModel<? super S>>` | `abstract void render(PoseStack, MultiBufferSource, int, S, float, float)` (6 args) |
| 1.21.10–26.2 | same type params | `abstract void submit(PoseStack, SubmitNodeCollector, int, S, float, float)` |

`RenderLayerParent<T, M>` (1.21.1) → `RenderLayerParent<S, M>` (1.21.3 onward) mirrors the same
split exactly — `StuckArrowRenderLayer<S, M>`'s own generic signature (`extends RenderLayer<S, M>`)
only ever type-checks against 1.21.3+ nodes, never 1.21.1.

## `ArrowLayer` / `StuckInBodyLayer` (where stuck arrows/tridents are placed, and how count is read)

| Node | `ArrowLayer` | `StuckInBodyLayer` | `numStuck` reads |
|---|---|---|---|
| 1.21.1 | `ArrowLayer<T extends LivingEntity, M extends PlayerModel<T>> extends StuckInBodyLayer<T, M>` | `StuckInBodyLayer<T, M> extends RenderLayer<T, M>`; `render(PoseStack, MultiBufferSource, int, T, float×6)`; `renderStuckItem(PoseStack, MultiBufferSource, int, Entity, float×4)` is **abstract** (`ArrowLayer` implements it itself, drawing a raw item-in-hand-style render — no shared placement helper) | the live `LivingEntity` (`T`) directly |
| 1.21.3–1.21.8 | `ArrowLayer<M extends PlayerModel> extends StuckInBodyLayer<M>` (single type param) | `StuckInBodyLayer<M> extends RenderLayer<PlayerRenderState, M>`; holds `Model`/`ResourceLocation texture`/`PlacementStyle` fields itself now (generic placement machinery, not per-subclass); `private void renderStuckItem(PoseStack, MultiBufferSource, int, float, float, float)`; `private static float snapToFace(float)` — this is where the "random-ish" per-arrow placement angle is derived | `PlayerRenderState.arrowCount` (`int` field) |
| 1.21.10–1.21.11 | `ArrowLayer<M extends PlayerModel> extends StuckInBodyLayer<M, ArrowRenderState>` (second type param is now the per-stuck-object model's own render-state type, `ArrowRenderState`) | `StuckInBodyLayer<M, S> extends RenderLayer<AvatarRenderState, M>`; now holds `Model<S> model`, `S modelState`, `ResourceLocation texture` (1.21.10) or `Identifier texture` (1.21.11); `private void submitStuckItem(PoseStack, SubmitNodeCollector, int, float, float, float, int)`; same `snapToFace` | `AvatarRenderState.arrowCount` |
| 26.2 | same shape as 1.21.11 | same shape as 1.21.11, `Identifier texture` | `AvatarRenderState.arrowCount` |

`PlacementStyle` (nested enum on `StuckInBodyLayer`) exists on every node from 1.21.3 onward and is
unchanged in name; `ArrowLayer`'s own constructor passes it (`IN_BODY` presumably, not confirmed by
name — only existence/enclosing-class checked). On 1.21.1 there is no `PlacementStyle`/shared
placement code at all; `ArrowLayer` re-implements everything itself.

**This mod's own mixin target** (`ArrowLayerMixin` injects into `numStuck` at `@At("RETURN")`)
only has a matching descriptor from 1.21.3 onward with the OLD `PlayerRenderState` (needs its own
compat branch for 1.21.3–1.21.8), and only matches the code as currently written
(`AvatarRenderState`) on 1.21.10/1.21.11/26.2. On 1.21.1 there is no render-state `numStuck`
overload to inject into at all — a 1.21.1 port needs a different hook (likely `@Redirect`/`@Inject`
straight into `ArrowLayer.render(...)`'s own arrow-count read, or the entity's `getArrowCount()`
call site directly).

## Render state classes

| Class | 1.21.1 | 1.21.3–1.21.8 | 1.21.10–1.21.11 | 26.2 |
|---|---|---|---|---|
| `EntityRenderState` | does not exist | exists; fields: `x,y,z`, `ageInTicks`, `boundingBoxWidth/Height`, `eyeHeight`, `distanceToCameraSq`, `isInvisible`, `isDiscrete`, `displayFireAnimation`, `passengerOffset`, `nameTag`, `nameTagAttachment`, `leashState` (singular) | adds `entityType`, `lightCoords`, **`outlineColor`** (`int`), `leashStates` (now a `List`), `hitboxesRenderState`/`serverHitboxesRenderState`, `shadowRadius`, `shadowPieces` | same as Gen 3 plus `scoreText`; drops the two hitboxes-render-state fields (moved elsewhere, not traced further) |
| `LivingEntityRenderState` | does not exist | exists, extends `EntityRenderState`; `bodyRot`, `yRot`, `xRot` (all `float`, exactly what `StuckArrowRenderLayer.resolve()`/`renderArrow()` already read) | same | same |
| `ArrowRenderState` | does not exist | exists (`xRot`, `yRot`, `shake`) — used by the arrow ENTITY's own renderer, not yet wired into `StuckInBodyLayer` | same fields; now also the second type param of `StuckInBodyLayer<M, ArrowRenderState>` | same |
| `PlayerRenderState` | does not exist | exists; carries `arrowCount` | **gone** (folded into `AvatarRenderState`) | gone |
| `AvatarRenderState` | does not exist | does not exist | exists; carries `arrowCount` | exists |

`outlineColor` matters directly: `StuckArrowRenderLayer.renderArrow` passes `state.outlineColor` into
`collector.submitModel(...)`. That field is only on `EntityRenderState` from Gen 3 (1.21.10) onward —
Gen 2 nodes have no outline-color field to pass at all, so a Gen-2 port of `submitModel`-equivalent
drawing (which doesn't exist yet either, see below) would need a different call shape.

## `SubmitNodeCollector` / `MultiBufferSource` / render-type factory

| Node | Drawing API available to a `RenderLayer` | Texture → draw-call path |
|---|---|---|
| 1.21.1 | `MultiBufferSource` only; `RenderLayer.render(...)` gets a `MultiBufferSource` directly, draw immediately (immediate-mode, same frame) | `RenderType.entityCutout(ResourceLocation)` (and `entityCutoutNoCull[ZOffset]` variants) exist and are the normal way to pick a render type from a texture |
| 1.21.3–1.21.8 | `MultiBufferSource` only, same immediate-mode `render(...)` | same `RenderType.entityCutout(ResourceLocation)` family |
| 1.21.10–1.21.11 | `SubmitNodeCollector` (extends `OrderedSubmitNodeCollector`); `submit(...)` records draw intent for later, doesn't draw immediately. `OrderedSubmitNodeCollector.submitModel(Model<? super S>, S, PoseStack, RenderType, int, int, int, TextureAtlasSprite, int, CrumblingOverlay)` and a 7-arg overload without the sprite/order int both take a `RenderType`, not a texture directly — the caller must still resolve `RenderType.entityCutout(...)`-equivalent itself. `RenderType` is at `net.minecraft.client.renderer.RenderType` on 1.21.10, moves to `net.minecraft.client.renderer.rendertype.RenderType` on 1.21.11. **`RenderType.entityCutout` no longer exists on 1.21.11** (removed along with the whole static-factory family — not found anywhere on `rendertype.RenderType` by name search) |
| 26.2 | Same `SubmitNodeCollector`/`OrderedSubmitNodeCollector`, plus a **new** overload: `submitModel(Model<? super S>, S, PoseStack, Identifier, int, int, int, CrumblingOverlay)` — takes the texture `Identifier` directly, no `RenderType` needed at all. This is the exact overload `StuckArrowRenderLayer.renderArrow` already calls (`collector.submitModel(arrowModel, arrowRenderState, poseStack, ARROW_TEXTURE, light, OverlayTexture.NO_OVERLAY, state.outlineColor, null)` — 8 args, `Identifier` in the texture slot). A second, more novel overload also exists: `submitModel(Model<S>, S, PoseStack, int, int, int, SpriteId, SpriteGetter, int, CrumblingOverlay)`. Also gained `submitModelPart` overloads carrying extra `int`/`CrumblingOverlay` params. |

**Consequence for phase 2**: the mod's current `renderArrow()` call (`submitModel(..., Identifier
ARROW_TEXTURE, ...)`) compiles ONLY on 26.2. On 1.21.10/1.21.11 the equivalent call needs a
`RenderType` built by hand (no more `entityCutout` static factory on 1.21.11 — needs its own
lookup, not traced further here since it's phase 2's job) instead of passing the `Identifier`
straight through. On 1.21.1–1.21.8 there is no `SubmitNodeCollector`/`submitModel` at all; drawing
has to go through `ModelPart`'s own render path against a `VertexConsumer` obtained from
`MultiBufferSource.getBuffer(RenderType)`, inside the OLD immediate-mode `render(...)` override, not
`submit(...)`.

## `LevelRenderer` — where world entities actually get submitted, and the GUI-preview trap

| Node | Entity-submission shape | Fabric API world/level render events (rendering-v1 module, this node's Fabric API floor) |
|---|---|---|
| 1.21.1 | `renderLevel(DeltaTracker, boolean, Camera, GameRenderer, LightTexture, Matrix4f, Matrix4f)`; private `renderEntity(Entity, double, double, double, float, PoseStack, MultiBufferSource)` called inline, once per entity, no separate submit phase | `net.fabricmc.fabric.api.client.rendering.v1.WorldRenderEvents` (flat package) — `BEFORE_ENTITIES`/`AFTER_ENTITIES`/`START`/`END`/etc, module `0.102.0` |
| 1.21.3 | `renderLevel(GraphicsResourceAllocator, DeltaTracker, boolean, Camera, GameRenderer, LightTexture, Matrix4f, Matrix4f)`; same private `renderEntity(...)` | same flat-package `WorldRenderEvents` (module tracks fabric-api version, still flat through at least the `1.21.8` node's floor, module `12.4.0` in `0.128.2+1.21.6`) |
| 1.21.8 | `renderLevel(GraphicsResourceAllocator, DeltaTracker, boolean, Camera, Matrix4f, Matrix4f, GpuBufferSlice, Vector4f, boolean)`; same private `renderEntity(...)`, still no submit phase | flat-package `WorldRenderEvents` still present (module `12.4.0`) |
| 1.21.10 | `renderLevel(GraphicsResourceAllocator, DeltaTracker, boolean, Camera, Matrix4f, Matrix4f, Matrix4f, GpuBufferSlice, Vector4f, boolean)`; **`private void submitEntities(PoseStack, net.minecraft.client.renderer.state.LevelRenderState, SubmitNodeCollector)` first appears here** | **neither `WorldRenderEvents` nor `LevelRenderEvents` exists in this node's floor** (`0.134.1+1.21.9`, rendering-v1 module `16.0.1`) — a real gap in the Fabric API surface for exactly this node; a mixin straight into `LevelRenderer` is the only option here, or raise the floor (own decision for phase 2, not made here) |
| 1.21.11 | same `submitEntities` shape as 1.21.10 | `net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderEvents` reappears, new `.world` sub-package, new event set (`StartMain`, `EndMain`, `BeforeEntities`, `AfterEntities`, `AfterBlockOutlineExtraction`, `EndExtraction`, ...), module `16.2.10` in `0.141.6+1.21.11` |
| 26.2 | `LevelRenderer.renderLevel` is **renamed to `render`**: `render(GraphicsResourceAllocator, DeltaTracker, boolean, net.minecraft.client.renderer.state.level.CameraRenderState, Matrix4fc, GpuBufferSlice, Vector4f, boolean)`; `submitEntities(PoseStack, net.minecraft.client.renderer.state.level.LevelRenderState, SubmitNodeCollector)` (same shape, `.state.level` package) | `net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents`, renamed again from `.world.WorldRenderEvents`, new `.level` sub-package; `StartMain`/`EndMain` still present under this name — **this is the exact pair HANDOFF.md's guard G17 says never to use** for the resolve-gate (they fire inside the GPU draw phase, strictly after `submitFeatures`/`submitEntities`) |

**This is the mod's single highest-risk hook.** `LevelRendererSubmitEntitiesMixin`/`LevelRenderTracker`
(the G17 gate — "only resolve an arrow while genuinely rendering the world, not the GUI entity
preview") has a real `submitEntities` target ONLY on 1.21.10/1.21.11/26.2. On every node from 1.21.1
through 1.21.8 there is no `submitEntities` at all — the equivalent bracket has to be built around
the private `renderEntity(...)` call (or `renderLevel` itself) instead, which is a structural
rewrite, not a rename. The Fabric API rendering-event surface cannot substitute for this on the
1.21.10 node specifically (see the gap above) or safely on any node before it (`WorldRenderEvents`'
old `BEFORE_ENTITIES`/`AFTER_ENTITIES` bracket the OLD immediate-mode entity render loop on those
nodes, which might be usable instead of a mixin — not tested here, flagged for phase 2).

## GUI entity preview path (`InventoryScreen`)

| Node | Static entity-preview renderers on `InventoryScreen` |
|---|---|
| 1.21.1, 1.21.3 | `renderEntityInInventoryFollowsMouse(GuiGraphics, int×5, float×3, LivingEntity)` and `renderEntityInInventory(GuiGraphics, float×3, Vector3f, Quaternionf, Quaternionf, LivingEntity)` |
| 1.21.10 | `renderEntityInInventoryFollowsMouse(...)` (same shape) and a changed `renderEntityInInventory(GuiGraphics, int×4, float, Vector3f, Quaternionf, Quaternionf, LivingEntity)` (gained four leading `int`s) |
| 1.21.11 | only `renderEntityInInventoryFollowsMouse(...)` found by name; the plain `renderEntityInInventory` overload was not found under that name (renamed or restructured further — not traced past this point, low priority since G17's mechanism doesn't depend on the exact GUI method, only on excluding it) |
| 26.2 | neither found under these names on `InventoryScreen` directly (likely moved/restructured with the rest of the GUI-render rework) |

This table exists only to confirm the GUI-preview code path keeps moving independently of the world
path across every generation — it does NOT change the phase-2 recommendation: gate on whatever the
world-submission hook is (see `LevelRenderer` table above), never try to positively detect "this is
the GUI" by name-matching a preview method that keeps being restructured.

## `ModelPart` / `EntityModel` — low risk, stable across every node

| Member | Stability |
|---|---|
| `ModelPart` private fields `cubes` (`List<ModelPart.Cube>`), `children` (`Map<String, ModelPart>`) | **identical name and type on every node, 1.21.1 through 26.2.** `ModelPartAccessor`'s two `@Accessor`s need no changes at all. |
| `ModelPart.Cube` fields `minX/minY/minZ/maxX/maxY/maxZ` (`float`) | identical on every node checked (spot-checked 1.21.1 and 26.2). |
| `ModelPart#translateAndRotate(PoseStack)`, `ModelPart#visit(PoseStack, ModelPart.Visitor)` | identical signatures on every node checked. |
| `EntityModel<T>` generic bound | `T extends Entity` on 1.21.1; `T extends EntityRenderState` from 1.21.3 onward. `EntityModel` extends plain `Model` on 1.21.1/1.21.3–1.21.8, extends `Model<T>` (now itself generic) from 1.21.10 onward. |

`StuckArrowRenderLayer`'s own tree-walk logic (`searchCubes`/`renderMatching`, the ray-cast math,
`DEPTH_PENALTY`, `MAX_RESOLVE_DIST_SQ`, the anchor/EMF-node logic) has **no dependency on any of the
above boundaries** — it only touches `ModelPart`/`Cube`, which are stable everywhere. The entire
port risk in that class is concentrated in its `submit`/`renderArrow` entry points (render-state
generic, `SubmitNodeCollector` vs `MultiBufferSource`), not its geometry-search internals.

## Arrow model / arrow-entity renderer

| Node | Model-based arrow rendering (`ArrowModel`) | `ModelLayers.ARROW` | `TippableArrowRenderer.NORMAL_ARROW_LOCATION` |
|---|---|---|---|
| 1.21.1 | **does not exist** — `ArrowRenderer<T extends AbstractArrow>` draws the arrow with hand-written `PoseStack`/`VertexConsumer` calls directly in `render(T, float, float, PoseStack, MultiBufferSource, int)`, no `ModelPart` involved at all | does not exist | exists, type `ResourceLocation` |
| 1.21.3–1.21.10 | `net.minecraft.client.model.ArrowModel(ModelPart)`, extends `EntityModel<ArrowRenderState>`, `createBodyLayer()` static factory | exists (`ModelLayerLocation`) | exists, type `ResourceLocation` |
| 1.21.11, 26.2 | `net.minecraft.client.model.object.projectile.ArrowModel(ModelPart)` — package move only, constructor/`createBodyLayer()` identical | exists | exists, type `Identifier` |

The `ArrowModel(ModelPart)` constructor call `new ArrowModel(context.bakeLayer(ModelLayers.ARROW))`
in `StuckArrowRenderLayer`'s own constructor is therefore only ever valid from 1.21.3 onward — 1.21.1
has nothing to construct at all, and a 1.21.1 port of "draw a stuck arrow" needs its own hand-rolled
geometry (or reuse of vanilla's `ArrowRenderer`'s own inline vertex code) rather than an `ArrowModel`.

## Fabric API surface used by `BetterArrowsModClient`

| API | Node floor checked | Signature |
|---|---|---|
| `LivingEntityRenderLayerRegistrationCallback.registerRenderers` param | `0.102.0+1.21` (1.21.1 floor) | `registerRenderers(EntityType<? extends LivingEntity>, LivingEntityRenderer<?,?>, RegistrationHelper, EntityRendererProvider.Context)` — **2** type args on `LivingEntityRenderer` |
| same | `0.134.1+1.21.9` (1.21.10 floor) | `registerRenderers(EntityType<? extends LivingEntity>, LivingEntityRenderer<?,?,?>, RegistrationHelper, EntityRendererProvider.Context)` — **3** type args, tracking the `S` render-state param added to `LivingEntityRenderer` itself |
| `WorldRenderEvents` / `LevelRenderEvents` | see the `LevelRenderer` table above | three different names/packages across the range: flat `WorldRenderEvents` (through the 1.21.8 node's floor) → **absent entirely** (1.21.10 node's floor) → `.world.WorldRenderEvents` (1.21.11 node's floor) → `.level.LevelRenderEvents` (26.2) |

## Generations summary (one line each)

- **Gen 1 — `1.21.1` only.** No render state, no `ModelPart`-based arrow model, no
  `SubmitNodeCollector`; everything is immediate-mode against the live entity and a
  `MultiBufferSource`. The most work of any node — closer to "write it from scratch" than "port".
- **Gen 2 — `1.21.3`, `1.21.4`, `1.21.5`, `1.21.8`.** Render-state extraction and `ModelPart`-based
  `ArrowModel` both exist; drawing is still immediate-mode `render(...)` against a
  `MultiBufferSource`, no `SubmitNodeCollector`; arrow count lives on `PlayerRenderState`.
- **Gen 3 — `1.21.10`, `1.21.11`.** `SubmitNodeCollector`/`submit(...)` architecture begins exactly
  here (not earlier); arrow count moves to `AvatarRenderState`; 1.21.11 additionally carries several
  Mojang package-rename moves (`AbstractArrow`, `Identifier`, `PlayerModel`, `ArrowModel`,
  `RenderType`) that land at the same boundary as everywhere else in this mod.
- **Gen 4 — `26.2`.** Structurally identical to Gen 3, plus a `.state.level` package split for
  `CameraRenderState`/`LevelRenderState`, `LevelRenderer.renderLevel` renamed to `render`, and a new
  `SubmitNodeCollector.submitModel(..., Identifier, ...)` overload that removes the need to resolve a
  `RenderType` by hand — the exact overload the current (26.2-only) `StuckArrowRenderLayer` code
  already calls.

## Open items for phase 2 (not resolved here, by design)

- No `RenderType` lookup was found to replace `entityCutout(ResourceLocation)` on 1.21.11 (removed,
  replacement not traced) — needed for any Gen 3 node port of `submitModel`.
- The 1.21.10 node's Fabric API floor has no world/level render event at all; either raise that
  node's floor (against the playbook's "don't silently narrow/widen without flagging" rule — this
  would need explicit sign-off) or mixin straight into `LevelRenderer` there too.
- Whether `WorldRenderEvents.BEFORE_ENTITIES`/`AFTER_ENTITIES` (Gen 1/2's flat-package event) can
  stand in for the G17 gate on nodes with no `submitEntities` was not tested — flagged, not decided.
- 1.21.1's complete lack of `ArrowModel`/`ModelLayers.ARROW` means the "draw a stuck arrow" step
  needs its own geometry for that node specifically; not designed here.
