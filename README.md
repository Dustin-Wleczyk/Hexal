# Hexal for NeoForge 26.3

**Unofficial port for Minecraft 26.3, NeoForge 26.3.0.98 through 26.3.0.102 and Java 25.** All credit for the original project goes to its original owners, authors and credited contributors. [Original project](https://github.com/FallingColors/Hexal) · [Pinned source and original notices](https://github.com/FallingColors/Hexal/tree/b0d90daa44ab278974dc735934b927478a6e84c7)

Please do not open pull requests on this fork. Send proposed changes for the original project to its maintainers under their contribution rules. Report problems specific to the NeoForge 26.3 port in this fork’s issue tracker when enabled. See the original material below for its authors, artist, translation, and contributor credits and relative asset links. Recorded attribution: talia-12 (2022)

## Build the port

From the root of a local checkout of the `neoforge-26.3` branch, use JDK 25 and the Gradle wrapper in `port/`. Guide conversion also uses Python 3. The first build needs network access for the wrapper, plugins and ordinary Gradle dependencies.

Set `HEXPORT_MAVEN` to a Maven directory containing the exact paths and SHA-256 values in the [build-input lock](port/dependency-lock.json). Use the pinned Hex Casting JAR and POM and any additional files listed for this project. The historical HexPort-produced artifacts are currently available through the local build-input kit. A fresh checkout needs access to those exact files before it can build.

```sh
cd port
./gradlew "-PhexLocalMaven=${HEXPORT_MAVEN:?Set HEXPORT_MAVEN to the extracted maven directory}" :jar
```

In Windows PowerShell, run `cd port` followed by `.\gradlew.bat "-PhexLocalMaven=$env:HEXPORT_MAVEN" :jar`. The gameplay JAR appears in `port/build/libs/` relative to the repository root. Copy that JAR and its required mods into a fresh NeoForge 26.3.0.98 through 26.3.0.102 profile’s `mods/` directory.

### Required runtime dependencies

- Hex Casting `[1.0.0]`
- Kotlin for Forge `[6.4.0,)`
- MoreIotas `[0.1.2+26.3.1,)`
- GeckoLib `[5.5.7,6)`

### Optional runtime integrations

Modonomicon `[2.23.1]`

### Pinned local build and verification inputs

- `com.klikli_dev:modonomicon-26.3-neoforge:2.23.1` (JAR and POM). [Publisher Maven instructions](https://klikli-dev.github.io/modonomicon/docs/getting-started/maven-dependencies/)
- `at.petrak.hexcasting:hexcasting:1.0.0+26.3.r34.e4eb6b46ee9b` (pinned-base)
- `maven.modrinth:geckolib:5.5.7` (hexal-runtime)
- `org.hexcasting.addons.fixture:moreiotas:0.1.2+26.3.1.r34.b22010d34be5` (hexal-runtime)

## Notices

The upstream credits include petrak@ and other Hex Casting developers. The pinned upstream source remains at the repository root. The NeoForge 26.3 implementation, build, and guide inputs live in `port/`. [Port provenance](port/PORT-SOURCE.json)


## Original upstream documentation

# Hexal

A minecraft mod which is an addon for [Hex Casting](https://github.com/gamma-delta/HexMod/), adding new patterns (as well as whatever else I feel like).

## Branches

* `main`: Active development for Minecraft 1.20.1.
* `1.19.2`: Long-term support for Minecraft 1.19.2.
* `1.18.2`: Long-term support for Minecraft 1.18.2.

## Maven

Hexal is available on https://maven.hexxy.media. To depend on it, add something like this to your Gradle build script:

```kotlin
repositories {
    maven {
        url = uri("https://maven.hexxy.media")
    }
}

dependencies {
    // common (xplat template)
    modImplementation("ram.talia.hexal:hexal-common-$minecraftVersion:$hexalVersion")

    // common (Architectury)
    modImplementation("ram.talia.hexal:hexal-fabric-$minecraftVersion:$hexalVersion")

    // fabric
    modImplementation("ram.talia.hexal:hexal-fabric-$minecraftVersion:$hexalVersion")

    // forge (ForgeGradle)
    modImplementation(fg.deobf("ram.talia.hexal:hexal-forge-$minecraftVersion:$hexalVersion"))

    // forge (Architectury)
    modImplementation("ram.talia.hexal:hexal-forge-$minecraftVersion:$hexalVersion")
}
```

## Release behavior

Phase Block is a Fabric-only spell in the pinned original. It is deferred for the first NeoForge release.

## Build inputs from public sources

To prepare the locked dependencies from public sources, use the [Hex Casting bootstrap](https://github.com/Dustin-Wleczyk/HexMod/blob/neoforge-26.3/port/README.md#build-from-source) with this port and its producer checkouts. Pass its Maven directory to the documented wrapper command.
