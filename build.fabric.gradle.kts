plugins {
    id("dev.kikugie.loom-back-compat")
}

stonecutter {
    constants["fabric"] = true
    constants["forge"] = false
    constants["neoforge"] = false
    constants["cloth_config"] = true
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
val javaRelease = (sc.properties["mod.java_version"] as String).toInt()
val mcVer = sc.current.version
val unobfuscated = mcVer.substringBefore(".").toInt() >= 26
val isLegacyTags = !unobfuscated && sc.eval(mcVer, "<=1.20.4")
val isLegacyModels = !unobfuscated && sc.eval(mcVer, "<=1.21.1")
val hasAgeableHierarchical = !unobfuscated && sc.eval(mcVer, ">=1.20.1") && sc.eval(mcVer, "<=1.21.1")
val is116 = mcVer == "1.16.5"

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
    minecraft("com.mojang:minecraft:$mcVer")
    if (!unobfuscated) {
        mappings(loom.officialMojangMappings())
    }
    modImplementation("net.fabricmc:fabric-loader:$fabricLoader")
    modImplementation("net.fabricmc.fabric-api:fabric-api:$fabricApi")
    compileOnly("org.jspecify:jspecify:1.0.0")

    // Cloth Config & Mod Menu are BOTH optional at runtime!
    modCompileOnly("maven.modrinth:cloth-config:$clothConfig") {
        exclude(group = "net.fabricmc.fabric-api")
    }
    modCompileOnly("com.terraformersmc:modmenu:$modmenu") {
        isTransitive = false
    }
}

loom {
    mods {
        register(modId) {
            sourceSet(sourceSets["main"])
        }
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
    if (javaRelease >= 9) {
        options.release.set(javaRelease)
    }
}

tasks.withType<ProcessResources>().configureEach {
    val compatLevel = when {
        javaRelease >= 25 -> "JAVA_25"
        javaRelease >= 21 -> "JAVA_21"
        javaRelease >= 17 -> "JAVA_17"
        else -> "JAVA_8"
    }
    val fabricApiId = if (is116) "fabric" else "fabric-api"
    val fabricApiMin = if (is116) "*" else ">=${fabricApi.substringBefore("+")}"
    val clientMixins = buildList {
        add("\"ArrowLayerMixin\"")
        add("\"LevelRendererSubmitEntitiesMixin\"")
        add("\"LivingEntityRenderStateMixin\"")
        add("\"LivingEntityRendererExtractStateMixin\"")
        add("\"ModelPartAccessor\"")
        add("\"RadianteEntitySubmitMixin\"")
        if (is116) {
            add("\"LivingEntityRendererInitMixin\"")
        }
    }.joinToString(",\n\t\t")
    val legacyMixins = buildList {
        if (hasAgeableHierarchical) add("\"AgeableHierarchicalModelAccessor\"")
        add("\"AgeableListModelAccessor\"")
        add("\"LlamaModelAccessor\"")
        add("\"RabbitModelAccessor\"")
        add("\"TurtleModelAccessor\"")
    }.joinToString(",\n\t\t")
    val props = mapOf(
        "id" to modId,
        "name" to modName,
        "version" to modVersion,
        "minecraft" to mcCompat,
        "java" to ">=$javaRelease",
        "loader" to fabricLoader,
        "fabric_api_id" to fabricApiId,
        "fabric_api_min" to fabricApiMin,
        "compat_level" to compatLevel,
        "refmap_entry" to "",
        "client_mixins" to clientMixins,
        "legacy_mixins" to legacyMixins
    )
    inputs.properties(props)
    inputs.property("is_legacy_models", isLegacyModels)
    inputs.property("is_legacy_tags", isLegacyTags)

    exclude("META-INF/mods.toml", "META-INF/neoforge.mods.toml", "betterarrows.forge116.mixins.json")
    if (!isLegacyModels) {
        exclude("betterarrows.legacy.client.mixins.json")
    }

    filesMatching("fabric.mod.json") {
        expand(props)
        if (isLegacyModels) {
            filter { line ->
                if (line.trim() == "\"betterarrows.mixins.json\",")
                    "$line\n\t\t{\n\t\t\t\"config\": \"betterarrows.legacy.client.mixins.json\",\n\t\t\t\"environment\": \"client\"\n\t\t},"
                else line
            }
        }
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
}

val finalJar = tasks.named(if (unobfuscated) "jar" else "remapJar")
tasks.register<Copy>("dist") {
    dependsOn(finalJar)
    from(finalJar)
    into(rootProject.file("dist"))
}
