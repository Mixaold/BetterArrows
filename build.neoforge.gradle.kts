import groovy.json.JsonSlurper
import net.neoforged.nfrtgradle.NeoFormRuntimeTask
import java.util.zip.ZipFile

plugins {
    id("java")
    id("net.neoforged.moddev")
}

val modId = property("mod.id") as String
val modName = property("mod.name") as String
val modVersion = property("mod.version") as String

val mcCompat: String = sc.properties["mod.mc_compat"]
val jarSuffix: String = sc.properties["mod.jar_suffix"]
val javaRelease = (sc.properties["mod.java_version"] as String).toInt()
val neoForgeVer: String = sc.properties["deps.neoforge"]
val neoForgeRange: String = sc.properties["deps.neoforge_range"]
val loaderRange: String = sc.properties["deps.loader_range"]
val clothConfig: String = sc.properties["deps.cloth_config"]
val mcVer = sc.current.version
val unobfuscated = mcVer.substringBefore(".").toInt() >= 26
val usesLegacyModsToml = !unobfuscated && sc.eval(mcVer, "<=1.20.4")
val isLegacyTags = !unobfuscated && sc.eval(mcVer, "<=1.20.4")
val isLegacyModels = !unobfuscated && sc.eval(mcVer, "<=1.21.1")
val hasAgeableHierarchical = !unobfuscated && sc.eval(mcVer, ">=1.20.1") && sc.eval(mcVer, "<=1.21.1")
val hasCloth = clothConfig.isNotBlank()

stonecutter {
    constants["fabric"] = false
    constants["forge"] = false
    constants["neoforge"] = true
    constants["cloth_config"] = hasCloth
}

version = "$modVersion+$jarSuffix"
group = property("mod.group") as String
base.archivesName.set(modId)

val localMojangMetaDir = file("E:/Prochee/Coding/MINECRAFT - TestRig/cache/mojang-meta")
repositories.withType<MavenArtifactRepository>().configureEach {
    val u = url.toString()
    if (u.contains("maven.neoforged.net/mojang-meta") && localMojangMetaDir.isDirectory) {
        setUrl(localMojangMetaDir.toURI())
    } else if (u.contains("maven.neoforged.net")) {
        setUrl(uri("https://maven.creeperhost.net/"))
    }
}
repositories {
    exclusiveContent {
        forRepository {
            maven("https://api.modrinth.com/maven") { name = "Modrinth" }
        }
        filter {
            includeGroup("maven.modrinth")
        }
    }
    maven("https://maven.creeperhost.net/") { name = "NeoForge CreeperHost Mirror" }
    maven("https://libraries.minecraft.net/") { name = "Mojang Libraries" }
    maven("https://bmclapi2.bangbang93.com/maven") { name = "BMCLAPI Fallback" }
    mavenCentral()
}

neoForge {
    version = neoForgeVer
    mods {
        register(modId) {
            sourceSet(sourceSets["main"])
        }
    }
}

dependencies {
    compileOnly("org.jspecify:jspecify:1.0.0")
    if (hasCloth) {
        compileOnly("maven.modrinth:cloth-config:$clothConfig")
    }
}

tasks.withType<NeoFormRuntimeTask>().configureEach {
    val userdevCfg = configurations.detachedConfiguration(
        dependencies.create("net.neoforged:neoforge:$neoForgeVer:userdev")
    ).apply { isTransitive = false }
    val exactCoords = linkedSetOf<String>()
    try {
        val userdevJar = userdevCfg.resolve().singleOrNull()
        if (userdevJar != null && userdevJar.isFile) {
            ZipFile(userdevJar).use { zf ->
                val entry = zf.getEntry("config.json")
                if (entry != null) {
                    @Suppress("UNCHECKED_CAST")
                    val cfg = JsonSlurper().parse(zf.getInputStream(entry)) as Map<String, Any?>
                    (cfg["libraries"] as? List<*>)?.forEach { if (it is String) exactCoords.add(it) }
                    (cfg["modules"] as? List<*>)?.forEach { if (it is String) exactCoords.add(it) }
                }
            }
        }
    } catch (_: Exception) {
    }
    if (exactCoords.isNotEmpty()) {
        val exactCfg = configurations.detachedConfiguration(
            *exactCoords.map { dependencies.create(it) }.toTypedArray()
        ).apply { isTransitive = false }
        addArtifactsToManifest(exactCfg)
    }
    val toolExtras = configurations.detachedConfiguration(
        dependencies.create("org.ow2.asm:asm:9.6"),
        dependencies.create("org.slf4j:slf4j-api:2.0.7"),
        dependencies.create("org.jspecify:jspecify:1.0.0")
    ).apply { isTransitive = false }
    addArtifactsToManifest(toolExtras)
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
    if (javaRelease >= 9) {
        options.release.set(javaRelease)
    }
    exclude("**/BetterArrowsModMenu.java")
    if (!hasCloth) {
        exclude("**/ClothConfigScreenFactory.java")
    }
}

tasks.withType<ProcessResources>().configureEach {
    val compatLevel = when {
        javaRelease >= 25 -> "JAVA_25"
        javaRelease >= 21 -> "JAVA_21"
        else -> "JAVA_17"
    }
    val clientMixins = listOf(
        "\"ArrowLayerMixin\"",
        "\"LevelRendererSubmitEntitiesMixin\"",
        "\"LivingEntityRenderStateMixin\"",
        "\"LivingEntityRendererExtractStateMixin\"",
        "\"LivingEntityRendererInitMixin\"",
        "\"ModelPartAccessor\"",
        "\"RadianteEntitySubmitMixin\""
    ).joinToString(",\n\t\t")
    val legacyMixins = buildList {
        if (hasAgeableHierarchical) add("\"AgeableHierarchicalModelAccessor\"")
        add("\"AgeableListModelAccessor\"")
        add("\"LlamaModelAccessor\"")
        add("\"RabbitModelAccessor\"")
        add("\"TurtleModelAccessor\"")
    }.joinToString(",\n\t\t")
    val legacyMixinToml = if (isLegacyModels) "\n[[mixins]]\nconfig=\"$modId.legacy.client.mixins.json\"\n" else ""
    val props = mapOf(
        "id" to modId,
        "name" to modName,
        "version" to modVersion,
        "minecraft" to mcCompat,
        "loader_id" to "neoforge",
        "loader_dep_range" to neoForgeRange,
        "loader_range" to loaderRange,
        "compat_level" to compatLevel,
        "refmap_entry" to "",
        "client_mixins" to clientMixins,
        "legacy_mixins" to legacyMixins,
        "legacy_mixin_toml" to legacyMixinToml
    )
    inputs.properties(props)
    exclude("fabric.mod.json", "betterarrows.forge116.mixins.json")
    if (!isLegacyModels) {
        exclude("betterarrows.legacy.client.mixins.json")
    }
    if (usesLegacyModsToml) {
        exclude("META-INF/neoforge.mods.toml")
        filesMatching("META-INF/mods.toml") { expand(props) }
    } else {
        exclude("META-INF/mods.toml")
        filesMatching("META-INF/neoforge.mods.toml") { expand(props) }
    }
    filesMatching("*.mixins.json") { expand(props) }

    if (isLegacyTags) {
        eachFile {
            if (path.startsWith("data/betterarrows/tags/block/")) {
                path = path.replace("tags/block/", "tags/blocks/")
            }
        }
    }
}

tasks.named<Jar>("jar") {
    from(rootProject.file("LICENSE")) {
        rename { "${it}_$modId" }
    }
    if (usesLegacyModsToml) {
        val configs = buildList {
            add("$modId.mixins.json")
            add("$modId.client.mixins.json")
            if (isLegacyModels) add("$modId.legacy.client.mixins.json")
        }
        manifest {
            attributes["MixinConfigs"] = configs.joinToString(",")
        }
    }
}

tasks.register<Copy>("dist") {
    dependsOn(tasks.named("jar"))
    from(tasks.named("jar"))
    into(rootProject.file("dist"))
}
