# NOVA Client 0.2.0 (stage 2, not yet compiled or tested)

## Get the JAR
Option A (no installs): create a GitHub repository, upload these files (including the hidden
`.github` folder), open the Actions tab, open the latest "build" run, download `nova-client`.
Option B: install JDK 21 and Gradle 9.2.1, then run `gradle build`. Output: build/libs/.
Use the JAR without "-sources" in its name.

## Install
Install Fabric Loader for 1.21.11 (fabricmc.net/use), then put the JAR in the `mods` folder.
Fabric API is bundled. Add Sodium for 1.21.11 separately for the large FPS gain.

## In game
Right Shift opens the menu. Click toggles, right-click changes color, drag HUD items to move, scroll over one to resize.
Hold C to zoom. K starts and stops the stopwatch.

## Benchmarking fairly
Same world, spot, view direction, window size; stand still; wait for chunks to load.
Results are saved in config/nova-benchmarks.txt.
