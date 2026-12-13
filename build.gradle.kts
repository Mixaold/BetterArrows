plugins {
    // Applies EITHER net.fabricmc.fabric-loom-remap (obfuscated nodes) OR net.fabricmc.fabric-loom
    // (unobfuscated nodes) automatically, based on comparing the active Stonecutter node's version
    // against "26". See MINECRAFT - TestRig\docs\build-template.md Q1.
    id("dev.kikugie.loom-back-compat")
    id("maven-publish")
}

val modId = property("mod.id") as String
val modName = property("mod.name") as String
val modVersion = property("mod.version") as String

val fabricLoader = property("deps.fabric_loader") as String
val fabricApi: String = sc.properties["deps.fabric_api"]
val clothConfig: String = sc.properties["deps.cloth_config"]
val modmenu: String = sc.properties["deps.modmenu"]

val mcCompat: String = sc.properties["mod.mc_compat"]
val jarSuffix: String = sc.properties["mod.jar_suffix"]
val javaVersionStr: String = sc.properties["mod.java_version"]
val javaRelease = javaVersionStr.toInt()

// Same threshold loom-back-compat itself uses (Stonecutter version >= 26 => unobfuscated).
val unobfuscated = sc.current.version.substringBefore(".").toInt() >= 26

version = "$modVersion+$jarSuffix"
group = property("mod.group") as String
base.archivesName.set(modId)

repositories {
    mavenCentral()
    exclusiveContent {
        forRepository {
            maven("https://api.modrinth.com/maven") { name = "Modrinth" }
        }
        filter {
            includeGroup("maven.modrinth")
        }
    }
    maven("https://maven.terraformersmc.com/releases/") { name = "Mod Menu" }
}

dependencies {
    minecraft("com.mojang:minecraft:${sc.current.version}")

    // Obfuscated (1.21.x) nodes need a mapping set to turn intermediary names back into
    // net.minecraft.* names. Unobfuscated (26.x) nodes ship Mojang's real names already and must
    // NOT declare a mappings() dependency.
    if (!unobfuscated) {
        mappings(loom.officialMojangMappings())
    }

    modImplementation("net.fabricmc:fabric-loader:$fabricLoader")
    modImplementation("net.fabricmc.fabric-api:fabric-api:$fabricApi")

    // org.jspecify.annotations.Nullable (used in StuckArrowClientCache.java) resolves transitively
    // on some nodes but not others - same "cannot find symbol" the Better Mob Particles port hit on
    // its 1.21.10 node. Declared explicitly for every node rather than relying on transitive luck.
    compileOnly("org.jspecify:jspecify:1.0.1")

    // Draws the settings screen. Required at runtime: without it there is no screen to open.
    modImplementation("maven.modrinth:cloth-config:$clothConfig+fabric") {
        exclude(group = "net.fabricmc.fabric-api")
    }
    // Only supplies the button that opens that screen, so it stays optional at runtime - the mod
    // works fine without it, you just configure by file.
    modCompileOnly("com.terraformersmc:modmenu:$modmenu")
}

loom {
    splitEnvironmentSourceSets()

    mods {
        register(modId) {
            sourceSet(sourceSets["main"])
            sourceSet(sourceSets["client"])
        }
    }

    runConfigs.all {
        runDir = "../../run/${sc.current.version}"
    }
}

java {
    withSourcesJar()
    sourceCompatibility = JavaVersion.toVersion(javaRelease)
    targetCompatibility = JavaVersion.toVersion(javaRelease)
    toolchain {
        languageVersion.set(JavaLanguageVersion.of(javaRelease))
    }
}

tasks.withType<JavaCompile>().configureEach {
    options.encoding = "UTF-8"
    options.release.set(javaRelease)
}

// Only the 1.21.1 node (Minecraft 1.21-1.21.1) predates Model#root(): the stuck-arrow walk needs
// accessors into that version's model base classes (see client/render/LegacyModelRoots). They sit
// in a mixin config of their own, shipped and declared only in that node's jar.
val legacyModels = sc.current.version == "1.21.1"
val legacyMixinConfig = "betterarrows.legacy.client.mixins.json"

// Unlike Better Mob Particles, this mod ships mixins (both a common config and a client-only one)
// on EVERY node - it has always relied on mixins, even in the original 26.2 release.
// Both source sets: the client mixin configs live in src/client/resources and are processed by
// processClientResources, not processResources - without this their ${compat_level} reached the
// jar unexpanded.
tasks.withType<ProcessResources>().configureEach {
    val props = mapOf(
        "id" to modId,
        "name" to modName,
        "version" to modVersion,
        "minecraft" to mcCompat,
        "java" to ">=$javaRelease",
        "loader" to fabricLoader,
        // Compiled against the LOWEST Fabric API in this node's range (see stonecutter.properties.toml
        // comments / dependency-table.md); the +mc suffix isn't part of the fabric.mod.json constraint.
        "fabric_api_min" to fabricApi.substringBefore("+"),
        "compat_level" to if (javaRelease >= 25) "JAVA_25" else "JAVA_21"
    )
    inputs.properties(props)
    inputs.property("legacy_models", legacyModels)
    filesMatching("fabric.mod.json") {
        expand(props)
        if (legacyModels) {
            // Declares the legacy config right after the common one. A line filter rather than a
            // ${placeholder}: Loom parses the source fabric.mod.json, so it has to stay valid JSON.
            filter { line ->
                if (line.trim() == "\"betterarrows.mixins.json\",")
                    "$line\n\t\t{\n\t\t\t\"config\": \"$legacyMixinConfig\",\n\t\t\t\"environment\": \"client\"\n\t\t},"
                else line
            }
        }
    }
    filesMatching("*.mixins.json") { expand(props) }
    if (!legacyModels) {
        exclude(legacyMixinConfig)
    }
}

tasks.jar {
    from(rootProject.file("LICENSE")) {
        rename { "${it}_$modId" }
    }
}

publishing {
    publications {
        create<MavenPublication>("mavenJava") {
            from(components["java"])
        }
    }
    repositories {
        // Add repositories to publish to here.
    }
}
