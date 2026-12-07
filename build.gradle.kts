import org.jetbrains.intellij.platform.gradle.IntelliJPlatformType
import org.jetbrains.intellij.platform.gradle.TestFrameworkType
import org.jetbrains.intellij.platform.gradle.tasks.VerifyPluginTask

plugins {
    id("java")
    id("org.jetbrains.intellij.platform") version "2.20.1"
    id("com.diffplug.spotless") version "8.12.0"
}

group = "io.snakeOrCamel"
version = "1.2.7"

java {
    toolchain {
        languageVersion.set(JavaLanguageVersion.of(25))
    }
}

spotless {
    java {
        target("src/**/*.java")
        palantirJavaFormat("2.103.0").style("PALANTIR")
        removeUnusedImports()
        formatAnnotations()
        trimTrailingWhitespace()
        endWithNewline()
    }
}

repositories {
    mavenCentral()
    intellijPlatform {
        defaultRepositories()
    }
}

dependencies {
    intellijPlatform {
        create(IntelliJPlatformType.IntellijIdea, "2026.2.4")
        bundledPlugin("org.jetbrains.plugins.terminal")
        bundledPlugin("com.intellij.modules.json")
        pluginVerifier()
        testFramework(TestFrameworkType.Platform)
    }

    implementation("com.google.code.gson:gson:2.15.0")

    testImplementation(platform("org.junit:junit-bom:5.10.2"))
    testImplementation("org.junit.jupiter:junit-jupiter")
    testImplementation("junit:junit:4.13.2")
    testRuntimeOnly("org.junit.vintage:junit-vintage-engine")
    testRuntimeOnly("org.junit.platform:junit-platform-launcher")
}

intellijPlatform {
    pluginVerification {
        failureLevel.set(listOf(
            VerifyPluginTask.FailureLevel.COMPATIBILITY_PROBLEMS,
            VerifyPluginTask.FailureLevel.INTERNAL_API_USAGES,
            VerifyPluginTask.FailureLevel.OVERRIDE_ONLY_API_USAGES,
            VerifyPluginTask.FailureLevel.MISSING_DEPENDENCIES,
            VerifyPluginTask.FailureLevel.INVALID_PLUGIN,
            VerifyPluginTask.FailureLevel.PLUGIN_STRUCTURE_WARNINGS,
        ))
        ides {
            current()
            create(IntelliJPlatformType.IntellijIdea, "2026.2.5")
            create(IntelliJPlatformType.IntellijIdea, "2026.3")
        }
    }
}

// Exercise the actual installed IDE in an isolated sandbox without changing the compile SDK.
providers.gradleProperty("localIdePath").orNull?.let { idePath ->
    intellijPlatform.pluginVerification.ides.local(file(idePath))
    intellijPlatformTesting.runIde.register("runLocalIde") {
        localPath = file(idePath)
        task {
            jvmArgs("-Didea.log.debug.categories=#io.snakeorcamel.agentterminal.AgentSessions")
        }
    }
}

tasks {
    withType<JavaCompile> {
        options.compilerArgs.add("-Xlint:deprecation")
    }

    test {
        useJUnitPlatform()
    }

    patchPluginXml {
        sinceBuild.set("262.11879.100")
        changeNotes.set("""
            <h2>1.2.7</h2>
            <ul>
                <li>Added Antigravity (<code>agy</code>) and Junie (<code>junie</code>) launch profiles and presets in Agent Terminal settings.</li>
                <li>Fixed Case Convert shortcuts across platforms (<code>Ctrl+Alt+C</code> on Windows/Linux, <code>Ctrl+Cmd+C</code> on macOS), enabled Dumb Mode support, named Undo commands, and guarded read-only editors and guarded blocks.</li>
                <li>Improved JSON Prettier with Dumb Mode support, single-pass formatting, New UI and dark-theme tool window icons, error tooltips, and fixed duplicate error prefixes.</li>
                <li>Moved Agent Terminal settings to application scope, replaced the profile editor with an inline-validated IntelliJ dialog, navigated to Keymap settings in place, and hardened keymap/session lifecycle handling.</li>
            </ul>
            <h2>1.2.6</h2>
            <ul>
                <li>Updated the Gradle build tooling.</li>
                <li>Expanded binary compatibility checks to IntelliJ IDEA 2026.2.5 and 2026.3.</li>
            </ul>
            <h2>1.2.5</h2>
            <ul>
                <li>Share Agent Terminal launch commands and the default agent profile across projects in the same IDE.</li>
                <li>Import existing project profiles the first time you use Agent Terminal in a configured project, if shared profiles have not been set up yet.</li>
            </ul>
            <h2>1.2.4</h2>
            <ul>
                <li>Run Agent and file references share a dedicated project/profile terminal tab, regardless of tab order.</li>
                <li>Coalesce startup and duplicate references; preserve exited tabs and create a fresh agent tab after confirmed exit.</li>
                <li>Keep session ownership across tab moves and wait safely when process state is unknown.</li>
            </ul>
            <h2>1.2.3</h2>
            <ul>
                <li>Fixed first-terminal reference startup with Powerlevel10k or unavailable Reworked shell integration.</li>
                <li>Queue the default agent once in a newly owned tab before showing Terminal; insert the reference without Enter after startup.</li>
            </ul>
            <h2>1.2.2</h2>
            <ul>
                <li>Replaced deprecated profile chooser dialogs and added compatibility verification for IDEA 2026.3 RC.</li>
                <li>Fixed JSON formatting from Swing button events without an implicit write-intent lock.</li>
            </ul>
            <h2>1.2.1</h2>
            <ul>
                <li>Replaced internal Reworked Terminal API usage with a public API for session identity tracking.</li>
            </ul>
            <h2>1.2.0</h2>
            <ul>
                <li>Requires IntelliJ IDEA 2026.2.4 or newer with Java 25.</li>
                <li>Added opt-in Agent Terminal integration with project-local Claude, Codex, and Custom launch profiles.</li>
                <li>Added file and selected-line references targeting the first visible Terminal tab without submitting the prompt.</li>
                <li>Added readiness detection, timeout recovery, and reversible shortcut assignment with persistent conflict backups.</li>
                <li>Kept Terminal integration optional so Case Converter and JSON Prettier remain available without the Terminal plugin.</li>
            </ul>
            <h2>1.1.0</h2>
            <ul>
                <li>Added JSON Prettier tool window for formatting JSON</li>
            </ul>
        """.trimIndent())
    }

    signPlugin {
        certificateChain.set(providers.environmentVariable("CERTIFICATE_CHAIN"))
        privateKey.set(providers.environmentVariable("PRIVATE_KEY"))
        password.set(providers.environmentVariable("PRIVATE_KEY_PASSWORD"))
    }

    publishPlugin {
        token.set(providers.environmentVariable("PUBLISH_TOKEN"))
    }
}
