# Port notes — Better Arrows, 1.21 … 1.21.11 + 26.2 (Phase 1)

Stonecutter multiversion port from the single-version 26.2 codebase. Phase 1 scope only: Stonecutter
conversion, the **main (common/server)** source set compiling on every node, the **non-render**
client source set compiling on every node, and a render-API map for phase 2 (the client stuck-arrow
rendering itself — `StuckArrowRenderLayer` and the render mixins — is deliberately NOT ported here,
per the task). This document is the record required by
`MINECRAFT - TestRig\docs\porting-playbook.md` step 5: node → range, every version condition
(file:line, what differs, verified how), version gaps, and open questions.

## Nodes → Minecraft range

| Stonecutter node | Minecraft range | Fabric API (compiled against, lowest of range) | Cloth Config | Mod Menu | Java |
|---|---|---|---|---|---|
| `1.21.1` | `>=1.21 <=1.21.1` | `0.102.0+1.21` | `15.0.140` | `11.0.4` | 21 |
| `1.21.3` | `>=1.21.2 <=1.21.3` | `0.106.1+1.21.2` | `16.0.143` | `12.0.1` | 21 |
| `1.21.4` | `1.21.4` (exact) | `0.119.4+1.21.4` | `17.0.144` | `13.0.4` | 21 |
| `1.21.5` | `1.21.5` (exact) | `0.128.2+1.21.5` | `18.0.145` | `14.0.2` | 21 |
| `1.21.8` | `>=1.21.6 <=1.21.8` | `0.128.2+1.21.6` | `19.0.147` | `15.0.2` | 21 |
| `1.21.10` | `>=1.21.9 <=1.21.10` | `0.134.1+1.21.9` | `20.0.149` | `16.0.1` | 21 |
| `1.21.11` | `~1.21.11` | `0.141.6+1.21.11` | `21.11.153` | `17.0.0` | 21 |
| `26.2` (vcsVersion / active) | `~26.2` | `0.158.0+26.2` | `26.2.155` | `20.0.2` | 25 |

Same table shape and same values as the Better Mob Particles port (`MINECRAFT - BetterMobParticles\docs\port-notes.md`)
— this is the same dependency matrix, re-verified only where this mod's own code depends on
something BMP's didn't (the payload registry rename, the attachment API, `AbstractArrow`'s package).
`1.21.4`/`1.21.5` are plain exact versions (`"1.21.4"`, not `"~1.21.4"`), matching BMP review 1's
fix: Fabric Loader 0.19.3's `VersionPredicate` reads `~1.21.4` as `>=1.21.4 <1.22`, which would let
that jar load on every later 1.21.x version too. `1.21.11`/`26.2` keep `~` since those only match
their own version. `26.2`'s Fabric API floor (`0.158.0+26.2`) is what the original 26.2 release was
built against, per the playbook's "26.2 keeps the original floor" rule.

Mod Menu on 26.2 corrected to `20.0.2` (dependency-table.md flags the pre-port `gradle.properties`
as pinning the stale `20.0.1`).

Jar naming (`versions/<node>/build/libs/`), all produced by the same build:
`betterarrows-1.0+1.21-1.21.1.jar`, `betterarrows-1.0+1.21.2-1.21.3.jar`, `betterarrows-1.0+1.21.4.jar`,
`betterarrows-1.0+1.21.5.jar`, `betterarrows-1.0+1.21.6-1.21.8.jar`, `betterarrows-1.0+1.21.9-1.21.10.jar`,
`betterarrows-1.0+1.21.11.jar`, `betterarrows-1.0+26.2.jar`.

## Milestone A

The `26.2` node's jar entries match `MINECRAFT - TestRig\baseline\26.2\betterarrows.entries.txt`
exactly (57/57 entries; the only difference in a raw `diff` was CRLF vs LF line endings in the
baseline file, confirmed identical after normalizing). `fabric.mod.json` differs from the baseline
only in `"fabric-api": ">=0.158.0"` (baseline `"*"`), the same floor-declaration policy BMP used.
Both mixin configs (`betterarrows.mixins.json`, `betterarrows.client.mixins.json`) are now templated
for `compatibilityLevel` via `processResources`, but resolve to the same `JAVA_25` value on 26.2 as
the original hand-written file, so the 26.2 jar's mixin configs are byte-identical to the baseline.

## Version conditions / compat helpers

All boundaries below were found by the compiler (a real "cannot find symbol"/"package does not
exist" from `javac`) and then pinned down precisely with `javap -p` (and `-c` where the exact
bytecode offset mattered) against each node's actual mapped Minecraft/Fabric API jar under
`%USERPROFILE%\.gradle\caches\fabric-loom\` and the module jars nested inside each node's
`fabric-api-<version>.jar` under `META-INF/jars/`. None were guessed from training-data memory of
post-1.21.6/26.x APIs, per the playbook's rule 3. Every entry below is a same-behavior alternate
implementation, not a lost feature — see "Version gaps" for why this port has none of the
"substitute a stand-in" kind.

| # | File:line | What differs | Which versions | How verified |
|---|---|---|---|---|
| 1 | `compat/Compat.java` (`Compat.id`) | `net.minecraft.resources.ResourceLocation` renamed to `net.minecraft.resources.Identifier` | `>=1.21.11` has `Identifier`; `<1.21.11` has `ResourceLocation` | `jar tf` + `javap -p` on every node's mapped `minecraft-common.jar`: `ResourceLocation.class` present 1.21.1–1.21.10, `Identifier.class` present only 1.21.11/26.2. Same boundary Better Mob Particles found. |
| 2 | `compat/Compat.java` (`Compat.markNeedsSync`) | `Entity#needsSync` (the resync flag `AbstractArrowImpactMixin` raises after a ricochet/ice-slide bounce) does not exist before 1.21.11; `Entity#hurtMarked` (vanilla's long-standing "force a resync packet" flag) exists on every node and serves the same purpose | `>=1.21.11` sets `needsSync`; `<1.21.11` sets `hurtMarked` | `javap -p` on every node's `Entity`: `needsSync` field present only on 1.21.11/26.2, `hurtMarked` present on all 8. `javap -p -c` on `Entity#push(double,double,double)` for 1.21.10 vs 1.21.11: 1.21.11 sets `needsSync` at the exact bytecode offset 1.21.10 sets `hasImpulse` — same call site, confirming `needsSync` is the newer flag for the same signal, not a different mechanism. |
| 3 | `compat/Compat.java` (`Compat.isBlocking`) | `LivingEntity#getItemBlockingWith()` (added with 1.21.2's "block with any item" rework) does not exist on the 1.21.1 node; `LivingEntity#isBlocking()` (older, still present) covers the same "is this entity actively blocking" question | `>=1.21.3` uses `getItemBlockingWith() != null`; `1.21.1` uses `isBlocking()` | `javap -p` on every node's `LivingEntity`: `getItemBlockingWith` present 1.21.3 onward, absent only on 1.21.1; `isBlocking` present on 1.21.1. |
| 4 | `compat/Compat.java` (`Compat.playS2C`) | Fabric API's S2C play-channel registry method: `PayloadTypeRegistry.playS2C()`/`playC2S()` on every 1.21.x floor in this project; `clientboundPlay()`/`serverboundPlay()` (Mojang-style names) only on 26.2's floor | `<26.2` (every 1.21.x node) uses `playS2C()`; `>=26.2` uses `clientboundPlay()` | Extracted `fabric-networking-api-v1` from `META-INF/jars/` of every node's Fabric API coordinate (downloaded directly from `maven.fabricmc.net` for the floors not yet resolved by a Gradle sync) and ran `javap -p` against each: `playS2C()`/`playC2S()` present in modules `0.102.0` through `5.1.6+6b6d71a53e` (every 1.21.x floor, 1.21.1 through 1.21.11), `clientboundPlay()`/`serverboundPlay()` present only in module `6.3.3+72073ef09e` (26.2's floor). **Note this boundary sits at 26.2 alone, unlike #1/#5/#6/#8 below which all land at 1.21.11.** |
| 5 | `compat/Compat.java` (`Compat.unitVec3`) | `Direction#getUnitVec3()` does not exist on the 1.21.1 node; 1.21.1's `Direction` only exposes the integer `getNormal()`/`getStepX/Y/Z()` | `>=1.21.3` uses `direction.getUnitVec3()`; `1.21.1` builds `new Vec3(getStepX(), getStepY(), getStepZ())` | `javap -p` on every node's `Direction`: `getUnitVec3()` (returns `Vec3`) present 1.21.3 onward, absent (along with `getUnitVec3i()`/`getUnitVec3f()`) on 1.21.1 — 1.21.1 has only `getNormal()` (`Vec3i`) and the three `getStepX/Y/Z()` ints. |
| 6 | `compat/Compat.java` (`Compat.LONG`) | The fixed-width 8-byte `ByteBufCodecs.LONG` stream codec does not exist on the 1.21.1 node; only the variable-width `VAR_LONG` does | `>=1.21.3` uses `ByteBufCodecs.LONG`; `1.21.1` uses `ByteBufCodecs.VAR_LONG` | `javap -p` on every node's `ByteBufCodecs`: `LONG` present 1.21.3 onward, absent only on 1.21.1 (`VAR_LONG`/`VAR_INT`/`FLOAT`/`DOUBLE` present on all 8). Wire format only needs to agree with itself on one node (client and server always run the same jar), so the narrower codec is a safe substitute. |
| 7 | `mixin/AbstractArrowMixin.java:12-16`, `mixin/AbstractArrowImpactMixin.java:14-18` (import) | `AbstractArrow`'s package: `net.minecraft.world.entity.projectile.AbstractArrow` (no `arrow` subpackage) vs `net.minecraft.world.entity.projectile.arrow.AbstractArrow` | `<1.21.11` has the flat package; `>=1.21.11` has the `.arrow` subpackage | `jar tf` on every node's `minecraft-common.jar`: `AbstractArrow.class` under `projectile/` for 1.21.1–1.21.10, under `projectile/arrow/` for 1.21.11/26.2. `onHitBlock`/`onHitEntity` descriptors are identical either way — this is a pure import/package change, no logic difference. |
| 8 | `mixin/AbstractArrowMixin.java:91-120` (`betterArrows$noInvulnerabilityBounce`) | The `@WrapOperation` target: `Entity#hurtOrSimulate(DamageSource, float)` doesn't exist on the 1.21.1 node — `AbstractArrow#onHitEntity` there calls the plain `Entity#hurt(DamageSource, float)` directly | `>=1.21.3` wraps `hurtOrSimulate`; `1.21.1` wraps `hurt` | `javap -p` on `Entity` for every node: 1.21.1 has only `hurt(DamageSource, float): boolean`; 1.21.3 onward has `hurtOrSimulate(...): boolean` (final) plus the newer `hurtServer(ServerLevel, DamageSource, float)` (abstract) — the 1.21.2 combat rework. `javap -p -c` on `AbstractArrow#onHitEntity` confirms which method is actually invoked at the same bytecode offset (301) on both 1.21.1 and 1.21.3: `Entity.hurt` on 1.21.1, `Entity.hurtOrSimulate` on 1.21.3. Both wrapped methods share the same `(DamageSource, float): boolean` shape, so the mixin's Java method body is identical between the two branches; only the `@At(target=...)` string differs. |
| 9 | `mixin/AbstractArrowImpactMixin.java` `betterArrows$buildBounceTable` | Four `SoundType` constants used in the bounce table don't exist on every node: `IRON` (added 1.21.5), `SPAWNER` (added 1.21.3, absent only on 1.21.1), `RESIN_BRICKS` (added 1.21.4), `SHELF` (added 1.21.10) | See per-constant versions above; added as extra conditional `betterArrows$bounceGroup(...)` calls into the SAME map rather than removed from their group, so every node keeps every constant that genuinely exists on it | `javap -p` on `net.minecraft.world.level.block.SoundType` for every node, diffed against the full list the original 26.2 code references: `IRON` missing 1.21.1–1.21.4; `SPAWNER` missing only 1.21.1; `RESIN_BRICKS` missing 1.21.1/1.21.3; `SHELF` missing 1.21.1–1.21.8. All four present on 1.21.10/1.21.11/26.2 (except `IRON`/`SPAWNER`/`RESIN_BRICKS`, present earlier — see the table). Every other `SoundType` constant the mod references (COPPER_BULB, COPPER_GRATE, TRIAL_SPAWNER, HEAVY_CORE, and the whole hard/wood/loose-ground/soft groups) exists on every node including 1.21.1, confirmed the same way. |
| 10 | `mixin/AbstractArrowImpactMixin.java` (`betterArrows$onImpact`/`betterArrows$tryRicochet`/`betterArrows$trySlide`) | `Direction#getUnitVec3()` calls (three call sites) → `Compat.unitVec3(direction)` | see #5 | see #5 |
| 11 | `BetterArrowsMod.java` (`STUCK_ARROWS`/`NO_IMPACT_SOUND`/`ARROWS_SLIDE_ON`) | `Identifier.fromNamespaceAndPath(...)` → `Compat.id(...)` (three call sites) | see #1 | see #1 |
| 12 | `BetterArrowsMod.java:82` (`onInitialize`) | `PayloadTypeRegistry.clientboundPlay()` → `Compat.playS2C()` | see #4 | see #4 |
| 13 | `network/ArrowStuckPayload.java:9-13,31-35` | `ID` field type/import gated the same way as #1 (`Identifier` vs `ResourceLocation`); `CustomPacketPayload.Type<T>` constructor takes whichever type is active | see #1 | Same as #1; `Type`'s constructor parameter renames along with the class itself (a class rename, not an API redesign — every signature referencing `ResourceLocation` updates to `Identifier` together under official mappings). |
| 14 | `network/ArrowStuckPayload.java:45` | `ByteBufCodecs.LONG` → `Compat.LONG` | see #6 | see #6 |
| 15 | `build.gradle.kts` (`compileOnly("org.jspecify:jspecify:1.0.1")`) | `org.jspecify.annotations.Nullable` (used in `client/StuckArrowClientCache.java`) resolved transitively on 26.2 but was a real "package does not exist" on every 1.21.x node | All nodes now declare the dependency explicitly | Direct `javac` failure ("package org.jspecify.annotations does not exist") on `:1.21.1:compileClientJava` before the dependency was added; same fix Better Mob Particles needed (there, only on its 1.21.10 node - here every 1.21.x node needed it, since this mod's only `@Nullable` usage is in `client`, which BMP doesn't have). |
| 16 | `client/BetterArrowsModClient.java` (render-layer registration) | **Not a version-compat fix — an intentional scope exclusion.** The `LivingEntityRenderLayerRegistrationCallback.EVENT.register(...)` call and its `registerStuckArrowLayer` helper (which construct `StuckArrowRenderLayer`, not yet ported) are gated `>=26.2`; every other line in the class (networking receiver, `ClientEntityEvents.ENTITY_UNLOAD`, `ClientPlayConnectionEvents.DISCONNECT`, the entrypoint itself) is version-free and active on every node | Render-layer registration active only on 26.2; rest of the class active everywhere | Confirmed by `:<node>:compileClientJava` on every node: no error is ever attributed to `BetterArrowsModClient.java` itself — see "Client compile status" below. |

## Version gaps

**None.** Every boundary found in this port (#1–#9 above) is a same-behavior alternate
implementation available on the older node — a renamed class, a renamed/restructured method with
an equally-good older equivalent, or (for the `SoundType` table, #9) a vanilla block that genuinely
doesn't exist yet, so the bounce-table entry for it is simply unreachable on that node rather than
requiring a stand-in. Unlike Better Mob Particles' `Blocks.SULFUR`/`Blocks.CREAKING_HEART`
substitutions, nothing here needed a "close enough" replacement block/particle/etc. — every gap
closed with the genuine equivalent API. No reviewer approval is therefore needed under the
playbook's "a reviewer must approve every gap" rule, since there are none to approve.

## Client compile status per node (main compiles everywhere; client fails only where documented)

`:<node>:compileJava` (main/common+server) is `BUILD SUCCESSFUL` on all 8 nodes.

`:<node>:compileClientJava`:

| Node | Result | Files with errors (all pre-existing, deliberately-unported rendering code) |
|---|---|---|
| `26.2` | BUILD SUCCESSFUL | none (unchanged from the original mod) |
| `1.21.1` | FAILED, 32 errors | `ArrowLayerMixin`, `LevelRendererSubmitEntitiesMixin`, `LivingEntityRenderStateMixin`, `LivingEntityRendererExtractStateMixin`, `StuckArrowRenderLayer` |
| `1.21.3` | FAILED, 21 errors | `ArrowLayerMixin`, `LevelRendererSubmitEntitiesMixin`, `StuckArrowRenderLayer` |
| `1.21.4` | FAILED, 21 errors | same three as `1.21.3` |
| `1.21.5` | FAILED, 21 errors | same three |
| `1.21.8` | FAILED, 21 errors | same three |
| `1.21.10` | FAILED, 8 errors | `LevelRendererSubmitEntitiesMixin`, `StuckArrowRenderLayer` (`ArrowLayerMixin` now compiles clean — `ArrowLayer#numStuck(AvatarRenderState)` already matches the code as written from this node onward, see render-api-map.md) |
| `1.21.11` | FAILED, 4 errors | same two as `1.21.10` |

No error on any node is ever attributed to `BetterArrowsModClient`, `client/StuckArrowClientCache`,
`client/config/BetterArrowsConfigScreen`, `client/config/BetterArrowsModMenu`,
`client/mixin/ModelPartAccessor`, or `client/state/StuckArrowsAccess` — confirming the
"non-render client code compiles on every node" requirement. `ModelPartAccessor` in particular
compiles everywhere because `@Accessor` interfaces are not checked against their real target at
compile time (only at runtime, by Mixin's own annotation processor/refmap) — this does NOT mean its
`cubes`/`children` accessors are proven correct on every node at runtime, only that the interface
itself is syntactically valid Java everywhere. (Render-api-map.md's own `javap` check on `ModelPart`
independently confirms `cubes`/`children` are the right field names on every node anyway.)

Builds were run individually per node (`.\gradlew.bat :<node>:compileJava` /
`:<node>:compileClientJava`, not `:build`) rather than in one invocation, and later ones used
`--no-daemon` — this machine hit its known page-file/committed-memory ceiling twice mid-session
(a Gradle Worker Daemon native-memory crash, then once a Gradle daemon itself crashed with
`Native memory allocation (malloc) failed`), both recovered by stopping daemons
(`.\gradlew.bat --stop`) and/or waiting for other processes' committed memory to free, never by
force-killing anything.

## Open questions / anything uncertain

- **Rendering (phase 2) is entirely open** — see `docs/render-api-map.md` for the full API map and
  its own "Open items for phase 2" list (no `RenderType.entityCutout`-equivalent found on 1.21.11;
  the 1.21.10 node's Fabric API floor has no world/level render event at all; 1.21.1 has no
  `ArrowModel`/`ModelLayers.ARROW` to build the stuck arrow's geometry from).
- **Runtime-only items**, not provable from `javap` alone (per the playbook's rule 4, "compiler is
  the oracle, runtime is the judge" — every mixin target below was confirmed to exist with the right
  descriptor, but Mixin only actually applies an `@Inject`/`@WrapOperation`/`@Accessor` at runtime):
  - `AbstractArrowMixin`'s `@WrapOperation` on `Entity#hurt` (1.21.1 node) vs `#hurtOrSimulate`
    (every other node) — both confirmed present with the right descriptor by `javap`, but not
    proven to actually apply at runtime (no rig run in phase 1's scope).
  - `LivingEntityArrowCountMixin`'s `setArrowCount` target — identical descriptor on every node
    (`javap`-confirmed), never runtime-tested here.
  - The four `SoundType` constants added conditionally to the bounce table (#9) were confirmed to
    exist on the versions claimed, but the actual in-game ricochet/bounce behavior for blocks using
    them (e.g. a copper golem statue reporting `SoundType.COPPER`, already unconditional — or an
    iron block reporting the newly-conditional `SoundType.IRON` on 1.21.5+) was not rig-tested.
- **`Compat.markNeedsSync`'s `hurtMarked` substitution (#2) is reasoned from bytecode, not
  rig-tested.** The evidence (same bytecode offset in `Entity#push` sets `needsSync` on 1.21.11
  where it sets `hasImpulse` on 1.21.10) is strong but indirect — it shows `needsSync` replaced
  `hasImpulse` at that one call site, not that `hurtMarked` and `needsSync` are interchangeable for
  every purpose. `hurtMarked` is vanilla's own long-standing "resync this entity" flag and is the
  most plausible substitute found, but the actual on-the-wire behavior (does a ricochet visually
  desync less on 1.21.1 vs 1.21.11 with this substitution) was not tested — flag for the rig once a
  runtime harness for old 1.21.x nodes exists.
- **Node-merge opportunities** (e.g. folding `1.21.4` into `1.21.3`, or `1.21.9`/`1.21.10` into
  `1.21.8`) were not attempted or evaluated here — out of scope for phase 1, and this port's own
  findings argue against it in at least one place: the `SubmitNodeCollector`/`submitEntities`
  architecture boundary sits exactly between the `1.21.8` and `1.21.10` nodes (see
  render-api-map.md), which is real API evidence for keeping that split, not merging across it.
- Whether the 26.2 node's behavior is unchanged end-to-end (not just "same jar entries") was not
  re-verified beyond Milestone A's jar-entries/`fabric.mod.json` diff — no rig run in phase 1.
