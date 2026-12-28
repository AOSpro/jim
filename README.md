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
| Normal | `i` | Enter Insert mode |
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

Press any key to close the help page. Command mode is not active when the help page is shown.

## Project Structure

```text
src/
├── main/
│   ├── java/com/aospro/jim/
│   │   ├── Main.java          # Entry point and CLI argument handling
│   │   ├── buffer/            # In-memory text storage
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
- `TextBuffer` stores text as a list of lines and tracks revisions.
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

## Contributing

Contributions are welcome. Before submitting a change:

1. Create a focused branch for the change.
2. Add or update JUnit tests for changed behavior.
3. Run `mvn clean verify`.
4. Keep terminal rendering and editor state changes clearly separated.
5. Submit a pull request with a concise description and test evidence.

## Roadmap

- [ ] Piece-table or gap-buffer text storage
- [ ] Multi-level undo and redo
- [ ] Additional Vim motions and operators
- [ ] Search and replace
- [ ] Syntax highlighting
- [ ] Configurable key bindings

## License

JIM is released under the [MIT License](LICENSE).
