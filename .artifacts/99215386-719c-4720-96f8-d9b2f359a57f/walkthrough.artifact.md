# Walkthrough - Tutorial Separation & Mode Selection

Decoupled the initial game tutorial from the Stage 1 gameplay and added a dedicated "START TUTORIAL" button to the level selection screen. Also improved visibility by removing the dark overlay during instructions.

## Changes

### [strings.xml](file:///C:/Temp/20260905_AndroidStudioProjects/K9Defense/app/src/main/res/values/strings.xml) & [strings.xml (ko)](file:///C:/Temp/20260905_AndroidStudioProjects/K9Defense/app/src/main/res/values-ko/strings.xml)
- Added `tutorial_mode` string: "START TUTORIAL" (EN) / "튜토리얼 시작" (KO).

### [GameView.kt](file:///C:/Temp/20260905_AndroidStudioProjects/K9Defense/app/src/main/java/com/nowman/k9defense/GameView.kt)

- **Dedicated Tutorial Selection**:
    - Added a "TUTORIAL" button to the level selection screen.
    - Selecting Wave 1 now starts the battle directly (with a countdown).
    - The tutorial now only triggers when the player explicitly clicks the "START TUTORIAL" button.
- **Tutorial & Wave Separation**:
    - Wave 1's "READY?" warning no longer overlaps with tutorial text.
    - Completing the tutorial (Step 8) now automatically triggers the Wave 1 start sequence.
- **Improved Visibility**:
    - Removed the dark background overlay during the tutorial, allowing players to see the game field and their tank clearly while learning the controls.

## Verification Results

### Automated Tests
- Gradle build `app:assembleDebug` completed successfully.

### Manual Verification
- **Level Selection**: Verified that the "START TUTORIAL" button appears and functions correctly.
- **Wave 1 Start**: Verified that clicking "1" in the wave grid starts the wave immediately without instructions.
- **Bright Tutorial**: Verified that the game world is bright and fully visible during tutorial steps.
- **Smooth Transition**: Verified that Wave 1 starts immediately after the tutorial is finished.
