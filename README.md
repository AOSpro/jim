<div align="center">
  <img src="./logo.svg" alt="JIM logo" width="220" />

  # JIM

  **Java Terminal Text Editor**

  A lightweight, Vim-inspired terminal editor built in Java.
</div>

<div align="center">

[![Java](https://img.shields.io/badge/Java-25%2B-ED8B00?logo=openjdk&logoColor=white)](https://openjdk.org/)
[![Maven](https://img.shields.io/badge/Maven-3.8%2B-C71A36?logo=apachemaven&logoColor=white)](https://maven.apache.org/)
[![JUnit](https://img.shields.io/badge/Tests-JUnit_5-25A162)](https://junit.org/)
[![License: MIT](https://img.shields.io/badge/License-MIT-yellow.svg)](LICENSE)

</div>

## Overview

**JIM** (*Java Improved*) is a modal terminal text editor written from scratch in Java. Version 0.2.0 uses a composable Action + Target command model, arrow-key navigation, line numbering, file loading and saving, and a built-in help screen.

JIM uses [Lanterna](https://github.com/mabe02/lanterna) for terminal rendering and raw keyboard input, with no GUI framework required.

## Features

- Modal editing with **Normal**, **Insert**, and **Command** modes
- Arrow-key cursor movement in Normal and Insert modes
- UTF-8 file loading and saving
- Preservation of CRLF, LF, and CR line endings
- Line-number gutter and horizontal/vertical viewport scrolling
- Unsaved-change protection and forced quit support
- Gap-buffer text storage, undo, and redo
- Action + Target delete, copy, and paste commands
- Search, repeat search, and line/buffer substitution
- Java syntax highlighting for `.java` files
- Unified configuration, filetype settings, command history, and persistent clipboard registers
- Built-in help screen
- Self-contained executable JAR
- JUnit 5 coverage for the text buffer and editor state

## Requirements

- JDK **25 or newer**
- Apache Maven **3.8 or newer**
- A terminal with cursor and keyboard support

Verify the available tools:

```bash
java -version
mvn -version
```

## Installation

Clone the repository:

```bash
git clone https://github.com/AOSpro/jim.git
cd jim
```

## Building

Build JIM and run the test suite:

```bash
mvn clean test
```

Create the executable JAR:

```bash
mvn clean package
```

The shaded JAR is created at:

```text
target/jim.jar
```

## Running

Open JIM with an empty buffer:

```bash
java -jar target/jim.jar
```

Open an existing file or create a new file:

```bash
java -jar target/jim.jar path/to/file.txt
```

You can also run JIM directly through Maven:

```bash
mvn compile exec:java
mvn compile exec:java -Dexec.args="path/to/file.txt"
```

To launch JIM from elsewhere on Linux or macOS, add an alias:

```bash
echo 'alias jim="java -jar /absolute/path/to/jim/target/jim.jar"' >> ~/.bashrc
source ~/.bashrc
```

## Editor Guide

JIM starts in **Normal** mode.

### Modes

| Mode | Purpose |
| --- | --- |
| **Normal** | Navigate and enter commands |
| **Insert** | Type and edit text |
| **Command** | Enter a colon-prefixed command |

### Key bindings

| Mode | Key / Command | Action |
| --- | --- | --- |
| Normal | Arrow keys | Move the cursor |
| Normal | `i` | Enter Insert mode |
| Normal | `d`, `c`, `p` then target | Delete, copy, or paste to/from a target |
| Normal | Target `l` | Current line |
| Normal | Target `b` | Content before the cursor |
| Normal | Target digits, e.g. `120` | The numbered line (1-based) |
| Normal | `u`, `r` | Undo, redo |
| Normal | `:` | Enter Command mode |
| Insert | Character keys | Insert text |
| Insert | `Enter` | Insert a new line |
| Insert | `Backspace` | Delete the previous character or join lines |
| Insert | `Delete` | Delete the character under the cursor |
| Insert | Arrow keys | Move the cursor |
| Insert | `Esc` | Return to Normal mode |
| Command | `Esc` | Cancel the command |

### Commands

| Command | Action |
| --- | --- |
| `:w` | Save the current file |
| `:w <path>` | Save to a specific path |
| `:wq` | Save and quit |
| `:wq <path>` | Save to a specific path and quit |
| `:q` | Quit if the buffer has no unsaved changes |
| `:q!` | Quit without saving |
| `:help` | Display the built-in help page |
| `:search <text>` | Search forward for text |
| `:s/old/new/[g]` | Replace on the current line (`g` replaces every match) |
| `:%s/old/new/[g]` | Replace across the buffer |

Press any key to close the help page. Command mode is not active when the help page is shown.

An action remains visibly pending in the status bar while waiting for a target. If a digit target is entered, it completes after the configured command timeout. The default timeout is 200 ms; unsupported targets are discarded without modifying the buffer. `h`, `j`, `k`, and `l` are reserved and do not move the cursor; word motions and Normal-mode `Enter` are not implemented. `Ctrl+r` is disabled.

### Configuration and persisted data

JIM creates `~/.jim/` and `~/.jim/ft/` automatically. Settings from `defaults.jim` load first, followed by overrides in `config.jim`.

```text
~/.jim/
├── config.jim       # User overrides (for example command_timeout_ms=200)
├── defaults.jim     # Shipped defaults
├── clipboard.jim    # Numbered registers 0-9; never stores register +
├── history.jim      # Command-mode history, up to 1000 entries by default
└── ft/
    └── java.jim     # Automatically loaded for .java files
```

The history limit can be changed with `history_max_size` in `config.jim`. Any extension may have an `ft/<extension>.jim` file; lookup uses the lowercased final extension (so `archive.tar.gz` uses `gz`). Files without an extension do not load filetype settings.

Register `0` contains the latest copy/cut, and `1`-`9` contain older entries. Copy/cut also uses the system clipboard when `xclip`, `xsel`, or `pbcopy` is available. If no supported clipboard utility is available, the internal registers continue to work and JIM reports the system clipboard fallback in the status bar; OSC 52 is not assumed.

The old `~/.jimrc` is no longer read. If present, JIM displays a status-bar warning directing you to `~/.jim/config.jim`.

## Project Structure

```text
src/
├── main/
│   ├── java/com/aospro/jim/
│   │   ├── Main.java          # Entry point and CLI argument handling
│   │   ├── buffer/            # Gap-buffer text storage
│   │   ├── core/              # Editor state, actions, and targets
│   │   ├── io/                # Files, config, history, and clipboard registers
│   │   └── ui/                # Lanterna rendering
│   └── resources/
└── test/
    └── java/com/aospro/jim/
        ├── buffer/            # TextBuffer tests
        └── core/              # Editor behavior tests
```

## Architecture

- `Main` initializes Lanterna, configuration, and persistence, then runs the editor event loop.
- `Editor` owns editor modes, cursor position, action/target execution, and modification state.
- `JimConfig`, `CommandHistory`, and `ClipboardRegisters` keep configuration and persisted data outside the editor core.
- `TextBuffer` stores text in a gap buffer and tracks revisions.
- `FileIO` handles UTF-8 reading and writing.
- `EditorRenderer` manages the terminal view, status bar, help page, and cursor visibility.

## Testing

Run all unit tests:

```bash
mvn test
```

Run the package lifecycle and test suite:

```bash
mvn clean verify
```

## Releases

Tagged commits create a GitHub release containing:

- `jim.jar` - the cross-platform executable JAR
- `JIM-*-x86_64.AppImage` - Linux AppImage
- `jim_*.deb` - Debian/Ubuntu package
- `jim-*.rpm` - RPM-based Linux package
- `jim-*.exe` - Windows installer
- `JIM-*.dmg` - macOS disk image

To publish a release, create and push a semantic version tag:

```bash
git tag v0.2.0
git push origin v0.2.0
```

Prerelease tags such as `v0.2.0-beta.1` are also accepted. The native installers use the numeric portion of the tag as their package version.

Every release also includes `SHA256SUMS`, which lists SHA-256 hashes for verifying downloaded binaries.

## Contributing

Contributions are welcome. Before submitting a change:

1. Create a focused branch for the change.
2. Add or update JUnit tests for changed behavior.
3. Run `mvn clean verify`.
4. Keep terminal rendering and editor state changes clearly separated.
5. Submit a pull request with a concise description and test evidence.

## Roadmap

The v0.2.0 command-system release intentionally defers:

- [ ] `h/j/k/l` movement and word motions
- [ ] Normal-mode `Enter`
- [ ] `Ctrl+r`
- [ ] Filtering sensitive command history
- [ ] Migration from `~/.jimrc`

## License

JIM is released under the [MIT License](LICENSE).
