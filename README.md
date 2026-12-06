# SnakeOrCamel

[![JetBrains Marketplace](https://img.shields.io/jetbrains/plugin/v/23755-snakeorcamel.svg)](https://plugins.jetbrains.com/plugin/23755-snakeorcamel)
[![Downloads](https://img.shields.io/jetbrains/plugin/d/23755-snakeorcamel.svg)](https://plugins.jetbrains.com/plugin/23755-snakeorcamel)

**SnakeOrCamel** is an IntelliJ Platform plugin for converting between naming conventions, formatting JSON in a dedicated tool window, and inserting file or line references into an AI agent terminal.

## Features

- **Case Conversion**:
  - Convert between **snake_case** / **kebab-case** and **camelCase**
  - Multi-selection support with grouped Undo/Redo and Dumb Mode support
  - Accessible from the editor context menu (**Snake or Camel**), **Code → Format** menu, or keyboard shortcut (`⌃ + ⌘ + C` on macOS / `Ctrl + Alt + C` on Windows and Linux)

- **JSON Prettier**:
  - Dedicated **JSON Prettier** tool window anchored to the right sidebar (works in Dumb Mode)
  - Format and validate JSON, display top-level array item counts, expand/collapse folds, and copy formatted output with one click

- **Agent Terminal (opt-in)**:
  - Share Claude, Codex, Antigravity (`agy`), Junie, or Custom launch profiles and the default agent across projects in the same IDE.
  - Insert file or selected-line references into the **dedicated default-agent Terminal tab**, preserving the question without pressing Enter.
  - Disabled by default. Enable under **Settings → Tools → SnakeOrCamel → Agent Terminal** after reviewing shortcut conflicts and behavior.
  - Use **Tools → SnakeOrCamel → Run Agent…** or the editor reference action. The reference shortcut is `⌥⌘K` on macOS / `Ctrl+Alt+K` on Windows and Linux when no existing assignment conflicts.

## Usage

1. **Select** the text you want to convert
2. **Convert** using one of these methods:
   - Right-click and select **Snake or Camel** from the context menu
   - Press `⌃ + ⌘ + C` (macOS) or `Ctrl + Alt + C` (Windows/Linux)
   - Select **Snake or Camel** from the Code Format menu

![SnakeOrCamel in action](./docs/snakeOrCamel.gif)

## Use Cases

- **Cross-language Development**: Convert between Java/JavaScript camelCase and Python snake_case
- **Database Integration**: Transform SQL column names (snake_case) to programming variables (camelCase)
- **API Development**: Format minified JSON and match naming conventions
- **AI-assisted Coding**: Select a method and insert `@path/to/File.java#L12-L18` into your agent terminal prompt

## Installation

- **JetBrains Marketplace**: [SnakeOrCamel Plugin](https://plugins.jetbrains.com/plugin/23755-snakeorcamel)
- **Within IDE**: Go to Preferences → Plugins → Marketplace → Search for "SnakeOrCamel"

## Supported IDEs

Requires **IntelliJ IDEA 2026.2.4 or later** (build `262.11879.100+`) with a Java 25 runtime. Binary compatibility verification targets IDEA **2026.2.4**, **2026.2.5**, and **2026.3**.

## Development

Install **JDK 25** and set `JAVA_HOME` to it. Gradle, compilation, and all tests use Java 25.

The build uses the project wrapper (Gradle **9.9.2**) and IntelliJ Platform Gradle Plugin **2.20.1**. Compilation and the default sandbox use IntelliJ IDEA **2026.2.4**.

```bash
./gradlew --version
./gradlew clean build verifyPlugin
./gradlew runIde
```

`build` runs unit and platform fixture tests through `test`. Reports are in `build/reports/tests/`. Plugin Verifier reports are in `build/reports/pluginVerifier/`. The distribution ZIP is in `build/distributions/`. Use `./gradlew runIde` for manual sandbox smoke testing of UI changes.

## Feedback & Contributions

Feedback, feature requests, and contributions are welcome! Please feel free to submit issues or pull requests on our [GitHub repository](https://github.com/hongmoSung/snakeOrCamel).

## License

This plugin is available under the terms of the [LICENSE](./LICENSE) file.
