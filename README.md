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

**JIM** (*Java Improved*) is a modal terminal text editor written from scratch in Java. It provides a simple Vim-like editing workflow in the terminal, with line numbering, cursor movement, file loading and saving, and a built-in help screen.

JIM uses [Lanterna](https://github.com/mabe02/lanterna) for terminal rendering and raw keyboard input, with no GUI framework required.

## Features

- Modal editing with **Normal**, **Insert**, and **Command** modes
- Vim-style cursor movement with `h`, `j`, `k`, `l` and arrow keys
- UTF-8 file loading and saving
- Preservation of CRLF, LF, and CR line endings
- Line-number gutter and horizontal/vertical viewport scrolling
- Unsaved-change protection and forced quit support
- Gap-buffer text storage, undo, and redo
- Word motions, line motions, and delete operators
- Search, repeat search, and line/buffer substitution
- Java syntax highlighting for `.java` files
- Configurable Normal-mode key bindings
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
| Normal | `h`, `j`, `k`, `l` | Move left, down, up, or right |
| Normal | Arrow keys | Move the cursor |
| Normal | `w`, `b`, `e` | Move to next, previous, or end of word |
| Normal | `0`, `$`, `gg`, `G` | Move to line start/end or first/last line |
| Normal | `i` | Enter Insert mode |
| Normal | `x` | Delete the character under the cursor |
| Normal | `dd`, `dw`, `de`, `d$`, `d0` | Delete a line, word, to word end, line end, or line start |
| Normal | `u`, `Ctrl+r` | Undo, redo |
| Normal | `n`, `N` | Repeat the last search forward, backward |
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

### Custom key bindings

Override Normal-mode keys in `~/.jimrc` with `Override Normal-mode keys in `~/.jimrc` with `normal.<key>=<action>` entries. Actions include `left`, `right`, `up`, `down`, `insert`, `command`, `undo`, `redo`, `delete-character`, `line-start`, `line-end`, `next-word`, `previous-word`, `end-word`, `delete-operator`, `g-prefix`, `last-line`, `next-match`, and `previous-match`.

For example, to use `k` to enter Insert mode:

```properties
normal.k=insert
```

## Project Structure

```text
src/
├── main/
│   ├── java/com/aospro/jim/
│   │   ├── Main.java          # Entry point and CLI argument handling
│   │   ├── buffer/            # Gap-buffer text storage
│   │   ├── core/              # Editor state and mode handling
│   │   ├── io/                # UTF-8 file operations
│   │   └── ui/                # Lanterna rendering
│   └── resources/
└── test/
    └── java/com/aospro/jim/
        ├── buffer/            # TextBuffer tests
        └── core/              # Editor behavior tests
```

## Architecture

- `Main` initializes Lanterna and runs the editor event loop.
- `Editor` owns the editor modes, cursor position, command parsing, and modification state.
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
git tag v0.1.0
git push origin v0.1.0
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

The v0.1.0 roadmap is complete:

- [x] Gap-buffer text storage
- [x] Multi-level undo and redo (up to 1,000 edits)
- [x] Additional Vim motions and delete operators
- [x] Search and replace
- [x] Java syntax highlighting
- [x] Configurable Normal-mode key bindings

## License

JIM is released under the [MIT License](LICENSE).
