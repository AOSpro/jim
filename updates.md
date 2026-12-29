JIM v0.2.0 Release Notes

This release introduces a redesigned, composable Action + Target command grammar for Normal mode, configurable command sequence timeouts, smart clipboard handling, and code formatting shortcuts.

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
• Ctrl+/: Toggle line comment (//) on the current line.
• r: Redo the last undone change (replaces Ctrl+r).

3. Configurable Command Sequence Timeout

• Added a configurable timeout (default: 2000ms) for multi-key command sequences (such as numeric line targets like d120).
• Commands execute automatically once the timeout expires, or immediately upon pressing Enter (Esc cancels the pending sequence).
• Customize the timeout in ~/.jimrc:properties
timeout=2000

4. Smart Line-Wise & Character-Wise Clipboard

• The internal clipboard now tracks whether copied or cut content is line-wise (e.g., cl, x}, c15) or character-wise (e.g., cb, xa, c0).
• Pasting (pa / pb) automatically inserts full lines above/below the current line when pasting line-wise content, or inline relative to the cursor for character-wise content.

⚠️ Breaking Changes

• Normal Mode Keymap: Previous Vim-style sequences (dd, dw, de, gg, G, Ctrl+r) have been replaced by the new Action + Target grammar (dl, \{, \}, r).
• Custom ~/.jimrc Bindings: Existing custom bindings in ~/.jimrc should be updated to match the new action and target identifiers.

🛠️ Upgrade Instructions

Download the latest binaries (jim.jar, .deb, .rpm, .AppImage, .exe, or .dmg) from the Releases page, or pull the latest main branch and rebuild with:
bash
mvn clean package