<div align="center">
  <img src="./logo.svg" alt="JIM - Java Terminal Text Editor Logo" width="220" />
  <h1>JIM</h1>
  <p><strong>Java Terminal Text Editor</strong></p>
  <p>A lightweight and fast terminal-based text editor built in Java.</p>
</div>

---

[![Java](https://img.shields.io/badge/Java-25%2B-orange)](https://openjdk.org/)
[![Maven](https://img.shields.io/badge/Maven-3.8%2B-red)](https://maven.apache.org/)
[![License: MIT](https://img.shields.io/badge/License-MIT-yellow.svg)](LICENSE)

**JIM** (*Java IMproved*) is a lightweight, modal terminal-based text editor (TUI) built from scratch in Java, inspired by **Vim**.

Designed and architected by **aospro**, this project demonstrates low-level terminal control, modal state-machine design, and efficient text-buffer data structures without relying on heavy GUI frameworks.

---

## ✨ Key Features

- **Modal Editing Workflow:** Seamless switching between `NORMAL`, `INSERT`, and `COMMAND` modes.
- **Zero-Flicker Terminal UI:** Powered by Lanterna for direct raw-mode keystroke handling, line numbering, and dynamic status bars.
- **Clean Architecture:** Strict separation of concerns isolating the core text buffer and state machine from the terminal rendering layer.
- **Cross-Platform:** Runs natively across Linux, macOS, and Windows terminals.

---

## 🏗️ Project Architecture

```text
com.aospro.jim
├── Main.java                 # Application entry point & CLI argument parsing
├── core/                     # Editor engine, modal state machine & cursor bounds
├── buffer/                   # High-performance text storage & Undo/Redo management
├── input/                    # Keystroke dispatcher & Vim-like command parser
├── ui/                       # Terminal renderer, viewport scrolling & status bar
└── io/                       # UTF-8 file I/O operations
```

---

## 🚀 Getting Started

### Prerequisites
- **Java Development Kit (JDK) 25** or higher
- **Apache Maven 3.8+**

### Build & Run
Clone the repository and run the editor directly via Maven:

```bash
git clone https://github.com/AOSpro/jim.git
cd jim
mvn compile exec:java -Dexec.mainClass="com.aospro.jim.Main" -Dexec.args="README.md"
```

Pass one optional path to edit an existing file or create a new file:

```bash
java -jar target/jim.jar README.md
```

### Build Standalone JAR
Package JIM into a single self-contained executable JAR (target/jim.jar):

```bash
mvn clean package
java -jar target/jim.jar
```

(Optional) Add a shell alias to launch jim from any directory on Linux/macOS:

```bash
echo 'alias jim="java -jar /absolute/path/to/jim/target/jim.jar"' >> ~/.bashrc
source ~/.bashrc
```

---

## ⌨️ Keybindings

| Mode | Key / Command | Action |
| :--- | :--- | :--- |
| **Normal** | `h`, `j`, `k`, `l` | Move cursor left, down, up, right |
| **Normal** | `i` | Enter `INSERT` mode |
| **Normal** | `:` | Enter `COMMAND` mode |
| **Insert** | `Esc` | Return to `NORMAL` mode |
| **Command** | `:w` + `Enter` | Save current file |
| **Command** | `:w <path>` + `Enter` | Save to a path |
| **Command** | `:wq` + `Enter` | Save and quit |
| **Command** | `:q` + `Enter` | Quit if there are no unsaved changes |
| **Command** | `:q!` + `Enter` | Quit without saving |
| **Command** | `:help` + `Enter` | Show help; press any key to return |

---

## 🗺️ Roadmap

- [x] Raw terminal initialization & modal state loop (`NORMAL`, `INSERT`, `COMMAND`)
- [x] Basic navigation (`h, j, k, l`) and dynamic status bar
- [x] File loading and saving (`:w`, `:wq`, CLI file arguments)
- [ ] High-performance `PieceTable` text buffer implementation
- [ ] Multi-step Undo/Redo command history
- [ ] Composite Vim motions (e.g., `d2w`, `ci"`)
- [ ] Syntax highlighting engine

---

## 👨‍💻 Author & License

- **Original Concept & Architecture:** **aospro**
- **License:** This project is licensed under the **MIT License** — see the [LICENSE](LICENSE) file for details. Any derivative work or redistribution must retain attribution to the original author.
- **Acknowledgments:** Terminal rendering is powered by [Lanterna](https://github.com/mabe02/lanterna) (LGPL-3.0).
