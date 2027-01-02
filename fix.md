You are a senior Java developer working on the `AOSpro/jim` terminal text editor (built with Java 25 and Lanterna). 

I am experiencing terminal rendering glitches, screen tearing/flickering, and text clipping/truncation on the edges of the terminal window (e.g., long lines in the `:help` view get cut off on the right edge like `"Esc cance"`, and the bottom status bar text gets clipped on the left edge like `"ELP | Press any key to return"`).

Please inspect `Main.java` and `com.aospro.jim.ui.EditorRenderer` (and any related UI/pane rendering classes) and apply the following fixes cleanly:

1. **Fix Unconditional Redraws & Handle Terminal Resizing in `Main.java`:**
   - Stop calling `renderer.draw(screen, editor)` unconditionally every 10ms in the idle `while` loop, as this causes severe terminal flickering and tearing.
   - Implement a dirty-flag (`needsRedraw`) approach so the screen is only redrawn on startup, when a `KeyStroke` is processed, when a pending action expires and changes state, or when the terminal size changes.
   - Call `screen.doResizeIfNecessary()` at the start of each loop iteration so Lanterna's internal buffer stays synchronized with the actual terminal dimensions.
   - Use `screen.refresh(Screen.RefreshType.DELTA)` or `AUTOMATIC` instead of forcing full-screen clears/refreshes on every frame.

2. **Fix Text Clipping & Word Wrapping in `EditorRenderer` (`:help` screen & buffers):**
   - Query the live terminal dimensions via `screen.getTerminalSize()` (`getColumns()` and `getRows()`) before rendering.
   - Implement dynamic line-wrapping for the `:help` page text so lines exceeding `terminalColumns - 2` wrap cleanly onto the next line instead of being truncated at the right viewport boundary.
   - Ensure vertical bounds are respected so wrapped help text does not overwrite the bottom status bar.

3. **Fix Status Bar Coordinate Alignment & Cursor Visibility:**
   - Ensure the status bar always renders starting strictly at column `0` on the bottom row (`rows - 1`), completely isolated from any horizontal scroll offset (`scrollX`) or line-number gutter offsets used by the text editor panes.
   - Explicitly hide the cursor (`screen.setCursorPosition(null)`) when viewing read-only screens like `:help` so it does not overlap or obscure the first character of the status bar.

4. **Verification:**
   - Keep rendering logic strictly decoupled from `core` editor state.
   - Update or add JUnit 5 tests if applicable and verify everything passes with `mvn clean verify`.

Provide the exact code changes needed for `Main.java` and `EditorRenderer.java`.
