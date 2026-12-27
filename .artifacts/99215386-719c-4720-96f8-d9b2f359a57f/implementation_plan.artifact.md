# Implementation Plan - Tutorial UI Centering & Auto-wrapping

Improve the tutorial popups (both initial tutorial and Supply Chance tutorial) by vertically centering the text within the black boxes and using automatic text wrapping to prevent overflow.

## User Review Required

> [!IMPORTANT]
> - **Vertical Centering**: Text will be mathematically centered within the semi-transparent black boxes.
> - **Auto-wrapping**: `StaticLayout` will be used for all tutorial text to ensure strings wrap automatically if they exceed the box width.
> - **Unified Style**: The "black box" style will be applied consistently across all tutorial steps, including the Supply Chance Mode instructions.

## Proposed Changes

### [GameView.kt](file:///C:/Temp/20260905_AndroidStudioProjects/K9Defense/app/src/main/java/com/nowman/k9defense/GameView.kt)

#### [NEW] Helper Method: `drawDynamicTutorialBox`
- Implement a method that:
  - Takes an array of text objects (text, color, size).
  - Calculates the total height using `StaticLayout` for each segment.
  - Draws a correctly-sized round-rect background.
  - Draws all text segments centered both horizontally and vertically within that box.

#### [MODIFY] `drawTutorialUI`
- Replace hardcoded coordinate drawings with calls to the new helper method.

#### [MODIFY] `drawCaptureTutorialUI`
- Add the same black box background style and use the helper method for text centering and wrapping.

## Verification Plan

### Automated Tests
- Run Gradle build (`app:assembleDebug`) to ensure no compilation errors.

### Manual Verification
- Trigger both the initial tutorial and the Supply Chance tutorial.
- Verify that the black boxes appear correctly sized and that all text is vertically centered and does not overflow the box edges.
