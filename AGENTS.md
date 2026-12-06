# AGENTS.md

This file provides project context and working instructions for AI coding agents working in this repository.

## Project Overview

snakeOrCamel is a JetBrains IntelliJ Platform plugin that provides case conversion, JSON formatting, and opt-in AI Agent Terminal integration. It requires the platform and JSON modules declared in `plugin.xml`, with an optional dependency on `org.jetbrains.plugins.terminal` isolated in `snakeorcamel-terminal.xml`. Configured binary compatibility verification targets IntelliJ IDEA 2026.2.4, 2026.2.5, and 2026.3. Verify compatibility with other IntelliJ-based IDEs separately.

**Features:**
- Convert text between snake_case/kebab-case and camelCase
- JSON Prettier tool window for formatting JSON
- Opt-in AI Agent Terminal integration for running agents and inserting file/line references

## Build Commands

Use JDK 25 as `JAVA_HOME`. Source, standard APIs, bytecode, and tests all target Java 25.

```bash
# Build and test the plugin (JAR)
./gradlew build

# Create the installable ZIP in build/distributions
./gradlew buildPlugin

# Run plugin in IDE sandbox for testing
./gradlew runIde

# Clean build, test on Java 25, and verify IDEA 2026.2.4, 2026.2.5, and 2026.3
./gradlew clean build verifyPlugin

# Run utility and IntelliJ platform fixture tests
./gradlew test

# Check / apply Palantir Java Format via Spotless
./gradlew spotlessCheck
./gradlew spotlessApply

# Sign plugin for distribution (requires env vars: CERTIFICATE_CHAIN, PRIVATE_KEY, PRIVATE_KEY_PASSWORD)
./gradlew signPlugin

# Publish to JetBrains Marketplace (requires env var: PUBLISH_TOKEN)
./gradlew publishPlugin
```

## Architecture

Java classes in `src/main/java/io/snakeorcamel/`, grouped into `caseconvert`, `jsonprettier`, and `agentterminal` packages:

**Case Conversion (`caseconvert`):**
- **ConvertUtil.java** - Static utility methods: `toCamelCase(String)` (handles both snake_case and kebab-case) and `toSnakeCase(String)`
- **CaseConvertAction.java** - IntelliJ `DumbAwareAction` (`ActionUpdateThread.BGT`) that guards read-only documents, viewer editors, and guarded blocks, handles multi-caret text selection, auto-detects case format (underscore or hyphen → camelCase, otherwise → snake_case), and performs named (`"Snake or Camel"`) undoable replacement via `WriteCommandAction`

**JSON Prettier (`jsonprettier`):**
- **JsonUtil.java** - Single-pass JSON formatting using Gson: `format(String)` (`FormatResult`), `prettify(String)`, and `getArrayCount(String)`
- **JsonPrettierToolWindowFactory.java** - `ToolWindowFactory, DumbAware` creating the JSON Prettier panel with `Content`-scoped disposal
- **JsonPrettierPanel.java** - IntelliJ JSON editor with format (`"Format JSON"` Undo command), expand/collapse, copy buttons scheduled via `Application.invokeLater`, tooltips, and array item counts

**Agent Terminal (`agentterminal`):**
- **AgentSettings.java** / **AgentProfiles.java** / **LegacyAgentProfiles.java** - Application-scoped settings and shared launch profiles (`RoamingType.DISABLED`), with one-time workspace migration from legacy project profiles
- **AgentKeymap.java** / **AgentStartup.java** - Reversible shortcut assignment (`⌥⌘K` / `Ctrl+Alt+K`) with conflict backup journal and `ProjectActivity` startup reconciliation
- **AgentConfigurable.java** / **AgentProfileDialog.java** - Application-scoped settings UI (`SnakeOrCamel.AgentTerminal`), inline-validated `ProfileEditorDialog` (`DialogWrapper`), and profile chooser dialog
- **AgentRunAction.java** / **AgentInsertReferenceAction.java** / **AgentNotifications.java** - `DumbAwareAction` entry points and balloon notifications
- **AgentSessions.java** / **EditorReference.java** / **FileReferences.java** - EDT-owned session state machine, BGT process probing, startup coalescing, live `RangeMarker` tracking, and `@path#L...` formatting
- **TerminalAccess.java** / **TerminalAdapter.java** / **ClassicTerminalSession.java** / **ModernTerminalSession.java** - Optional Terminal plugin boundary loaded exclusively via `META-INF/snakeorcamel-terminal.xml`, supporting both Classic and Reworked terminal engines

Plugin configuration: `src/main/resources/META-INF/plugin.xml` (+ `META-INF/snakeorcamel-terminal.xml`)
- Case conversion: Action ID `Name.Convert`, shortcuts `Ctrl+Alt+C` (`$default`) and `Ctrl+Cmd+C` (`Mac OS X`, `Mac OS X 10.5+`)
- JSON Prettier: Tool window ID `"JSON Prettier"`, anchored to right sidebar, New UI 20×20 & 16×16 light/dark SVG icons
- Agent Terminal: Application configurable `SnakeOrCamel.AgentTerminal`, actions `SnakeOrCamel.AgentTerminal.Run` and `SnakeOrCamel.AgentTerminal.InsertReference`, `ProjectActivity` startup hook
- Dependencies: `com.intellij.modules.platform`, `com.intellij.modules.json`, optional `org.jetbrains.plugins.terminal`

## Tech Stack

- Build, compilation (`-Xlint:deprecation`), and tests: JDK 25 (class major version 69)
- Gradle 9.9.2 with IntelliJ Platform Gradle Plugin 2.20.1 and Spotless 8.12.0 (`palantir-java-format` 2.103.0)
- Compile, sandbox, and fixture-test IDE is IntelliJ IDEA 2026.2.4 (`sinceBuild` 262.11879.100, no `untilBuild`). Additional binary verification covers IDEA 2026.2.5 and 2026.3.
- `test` runs unit (JUnit 5) and IntelliJ platform fixture tests across `caseconvert`, `jsonprettier`, and `agentterminal`.
- Explicit Gson dependency (`com.google.code.gson:gson`) for JSON processing

Automated tests cover `ConvertUtil` and the registered case conversion action using IntelliJ editor fixtures, including multiple selections and grouped Undo/Redo. Changes to editor actions, Agent Terminal, or the JSON tool window also need manual sandbox smoke tests via `./gradlew runIde`; automated test success alone does not verify those UI behaviors.

Swing callbacks that access IntelliJ documents, PSI or folding models need a regression test through the actual button listener on EDT without implicit write intent. Disable the fixture's EDT/write-action wrappers for these tests and assert the incoming event is unlocked; a direct method call under the default fixture lock can hide threading bugs. Test asynchronous cancellation on disposal, unchanged input on errors, and Undo/Redo where documents are modified. `JsonPrettierPanelPlatformTest` demonstrates this pattern. Binary compatibility checks do not verify these runtime contracts.

Use public IntelliJ IDEA 2026.2.4 APIs and Java 25. Keep Classic and Reworked terminal engines supported.
