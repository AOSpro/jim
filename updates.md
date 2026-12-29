JIM v0.2.0 Release Notes

This release introduces a redesigned, composable Action + Target command grammar for Normal mode, a unified ~/.jim/ configuration architecture with filetype support, command history persistence, and smart clipboard handling.

✨ What's New


1. Composable Command Grammar (Action + Target)

Replaced legacy single-purpose shortcuts with a unified, conflict-free command grammar. Any action can now be combined seamlessly with any target.

Actions

• c (Copy): Copy target content to the clipboard.
• p (Paste): Paste clipboard content relative to the target.
• d (Delete): Permanently delete target content without overwriting the clipboard.
• x (Cut): Cut target content to the clipboard.
• = (Format): Auto-indent and format target code.
• \ (Primary Action): Context-dependent primary action (defaults to Jump / Move to target).
• ` (Secondary Action): Context-dependent secondary action (defaults to Select / Mark target).

Targets & Modifiers

• b: Before cursor (from scope start to cursor).
• a: After cursor (from cursor to scope end).
• l: Current line.
• <number>: Specific line number (e.g., d15, \42, =10).
• 0: Beginning of the current line.
• $: End of the current line.
• {: Beginning of the file.
• }: End of the file.
• [: Nearest bracket before cursor.
• ]: Nearest bracket after cursor.

2. Updated Direct Shortcuts (Normal Mode)

• /: Open quick forward search directly from Normal mode.
• Ctrl+/: Toggle line comment on the current line (uses filetype comment syntax from ~/.jim/ft/).
• r: Redo the last undone change (replaces Ctrl+r).

3. Configurable Command Sequence Timeout

• Added a configurable timeout (default: 2000ms) for multi-key command sequences (such as numeric line targets like d120).
• Commands execute automatically once the timeout expires, or immediately upon pressing Enter (Esc cancels the sequence).

4. Smart Line-Wise & Character-Wise Clipboard

• The internal clipboard tracks whether copied or cut content is line-wise (e.g., cl, x}, c15) or character-wise (e.g., cb, xa, c0).
• Pasting (pa / pb) automatically inserts full lines above/below the current line when pasting line-wise content, or inline relative to the cursor for character-wise content.

5. Unified ~/.jim/ Directory Architecture

Consolidated all editor configurations, filetype rules, and command history into a single directory at ~/.jim/ (replacing ~/.jimrc):

• Safe Upgrades: defaults.jim serves as an up-to-date reference of default values, while user customizations in config.jim remain untouched across updates.
• Filetype Rules (ft/): Automatically loads <extension>.jim when opening a file to apply language-specific settings such as comment prefixes (Ctrl+/) and indentation rules.
• Persistent History (history.jim): Stores up to 1,000 recent commands and search queries across sessions.
• Quick Access: Added :config and :defaults commands to inspect or edit configuration files directly inside JIM.

⚠️ Breaking Changes

• Configuration Path: ~/.jimrc is deprecated in favor of ~/.jim/config.jim.
• Normal Mode Keymap: Previous Vim-style sequences (dd, dw, de, gg, G, Ctrl+r) have been replaced by the new Action + Target grammar (dl, \{, \}, r).

🛠️ Upgrade Instructions

Download the latest binaries (jim.jar, .deb, .rpm, .AppImage, .exe, or .dmg) from the Releases page, or pull the latest main branch and rebuild with:
```bash
mvn clean package
```
