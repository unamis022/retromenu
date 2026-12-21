# Retro Shooter Menu (Fabric, Minecraft 26.3)

Status: source only. It has not been compiled or run in game.

## Build
Needs JDK 25. In this folder:
  Windows:      gradlew.bat build
  macOS/Linux:  sh gradlew build
The mod is build/libs/retromenu-1.0.0.jar.
No JDK? Upload this folder to a GitHub repository; the included workflow builds the jar
(Actions tab, newest run, "retromenu" download).

## Install
Install Fabric Loader for 26.3, then put the jar and Fabric API into your `mods` folder.

## Customise
- Emblem: replace src/main/resources/assets/retromenu/textures/gui/emblem.png (square PNG).
- Font: replace src/main/resources/assets/retromenu/font/dejavu_bold.ttf.
- Labels, positions, colours: RetroMenu.java and Draw.java.
