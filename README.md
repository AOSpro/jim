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

**JIM** (*Java Improved*) is a modal terminal text editor written from scratch in Java. Version 0.4.0 adds configurable defaults and filetype settings, persistent command history and clipboard registers, workspace commands, and split panes with directional navigation and resizing.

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
| Normal | `Ctrl` + arrow | Focus the adjacent pane in that direction |
| Normal | `Shift` + arrow | Resize the active pane toward that direction |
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
| `:q` | Close the active pane if clean, or quit from the final pane |
| `:q!` | Close the active pane without saving, or quit from the final pane |
| `:pwd` | Show the working directory |
| `:cd [path]` | Change working directory (defaults to the home directory) |
| `:mkdir <directory>` | Create a directory and any missing parents |
| `:ls [path]` | List directory entries; press a key to dismiss the listing |
| `:rm <file>` | Remove a file; directories are not removed |
| `:vs [path]` | Open a vertical split; optional path opens in a new pane |
| `:hs [path]` | Open a horizontal split; optional path opens in a new pane |
| `:help` | Display the built-in help page |
| `:search <text>` | Search forward for text |
| `:s/old/new/[g]` | Replace on the current line (`g` replaces every match) |
| `:%s/old/new/[g]` | Replace across the buffer |

Use `Ctrl+W` in Normal mode to cycle between split panes, or `Ctrl` + an arrow to focus the adjacent pane in that direction. `Shift` + an arrow resizes the active pane toward its adjacent pane. A split without a path shares the current buffer; a split with a path opens that file in its own buffer. `:q` closes the active pane when multiple panes are open, and quits the editor from the final pane. `:q!` closes the active pane without saving, or quits from the final pane.

Press any key to close the help page. Command mode is not active when the help page is shown.

Normal mode supports directional `w`/`W`, `l`/`L`, `f`/`F<char>`, and `g<num>`/`gg`/`G` navigation. Actions use `[c/C/x/X/d/D/p/P][0-9/+?][w/W/l/f/F<char>/g<num>]` syntax: lowercase acts forward/after and uppercase acts backward/before. `/` starts interactive search and `n`/`N` repeats it; Ctrl+Space opens Insert-mode autocomplete.

### Configuration and persisted data

JIM creates `~/.jim/` and its configuration directories automatically. Built-in defaults are installed under `defaults/`; user configuration and filetype settings override them.

```text
~/.jim/
├── defaults/
│   ├── config.jim   # Built-in settings
│   └── ft/          # Built-in filetype settings: c, cpp, java, html, js, css
├── config.jim       # User overrides (for example command_timeout_ms=200)
├── clipboard.jim    # Numbered registers 0-9; never stores register +
├── history.jim      # Command-mode history, up to 1000 entries by default
└── ft/
    └── java.jim     # User filetype overrides
```

Built-in global settings load first, followed by `config.jim`. For each filetype, built-in `defaults/ft/<extension>.jim` settings load first, then user `ft/<extension>.jim` settings. The history limit can be changed with `history_max_size` in `config.jim`. Any extension may have a user filetype file; lookup uses the lowercased final extension (so `archive.tar.gz` uses `gz`). Files without an extension do not load filetype settings.

Register `0` contains the latest copy/cut, and `1`-`9` contain older entries. Copy/cut also uses the system clipboard when `xclip`, `xsel`, or `pbcopy` is available. If no supported clipboard utility is available, the internal registers continue to work and JIM reports the system clipboard fallback in the status bar; OSC 52 is not assumed.

The old `~/.jimrc` is no longer read. If present, JIM displays a status-bar warning directing you to `~/.jim/config.jim`.

## Project Structure

```text
src/
├── main/
│   ├── java/com/aospro/jim/
│   │   ├── Main.java          # Entry point and CLI argument handling
│   │   ├── actions/           # Text-edit, clipboard, and undo/redo actions
│   │   ├── buffer/            # Gap-buffer text storage
│   │   ├── behaviors/         # Cursor, file, search, motion, and clipboard operations
│   │   ├── core/              # Editor state, actions, and targets
│   │   ├── io/                # Files, config, history, and clipboard registers
│   │   ├── modes/             # Editor mode-specific behavior
│   │   │   ├── normal/        # Normal mode
│   │   │   ├── insert/        # Insert mode
│   │   │   └── command/       # Command mode
│   │   ├── states/            # Undo, cursor, and command editor states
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
git tag v0.4.0
git push origin v0.4.0
```

Prerelease tags such as `v0.4.0-beta.1` are also accepted. The native installers use the numeric portion of the tag as their package version.

Every release also includes `SHA256SUMS`, which lists SHA-256 hashes for verifying downloaded binaries.

## Contributing

Contributions are welcome. Before submitting a change:

1. Create a focused branch for the change.
2. Add or update JUnit tests for changed behavior.
3. Run `mvn clean verify`.
4. Keep terminal rendering and editor state changes clearly separated.
5. Submit a pull request with a concise description and test evidence.

## Roadmap

Remaining enhancement ideas:

- [ ] Additional Vim-compatible motions
- [ ] Filtering sensitive command history

## License

JIM is released under the [MIT License](LICENSE).
