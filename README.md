# Bight

Bight teaches five knots in the PICO emulator. A blue curve shows where the orange rope goes next. Turn a knot around to see which strand passes behind the other one.

![A clove hitch in Bight](docs/clove.jpg)

## Install the app

Download `Bight-1.0.apk` from the [latest release](https://github.com/rishabhcli/bight/releases/latest), start the PICO 6.3 emulator and run:

```sh
pico-cli app install Bight-1.0.apk
pico-cli app launch io.github.rishabhcli.bight
```

## Try a lesson

Pick a knot from the pictures at the top of the card, then press **Next step** and watch each move. For the overhand, press it three times, waiting for each move to finish. Press **Pull tight** to set the overhand knot. **Back** loosens it again. To compare a granny knot with a reef knot, choose **Quiz**, try the lower half and then the upper half.

**Tie it yourself** starts the selected lesson over. Pinch the blue dot and follow the curve. The emulator ray moves in two dimensions. Direct pinch also checks depth, but that input still needs a physical headset test. Bight teaches knot shapes, not climbing or rescue.

## Run from source

Use JDK 21, Android SDK 35 and the PICO 6.3 toolchain with an arm64 emulator. Set `ANDROID_HOME` to your SDK path and start the official emulator. From the repository root:

```sh
./gradlew testDebugUnitTest assembleDebug
pico-cli app install app/build/outputs/apk/debug/app-debug.apk --replace
pico-cli app launch io.github.rishabhcli.bight
```

Android requires matching signing certificates for updates. Use a separate emulator for debug builds if you already have the signed release installed.

## Check a crossing

`tools/knots.mjs` defines each path. Regenerate the bundled data with `(cd tools && node export.mjs)`. The exporter checks strand clearance and invariants of closed paths at the sampled tightening frames. The reef and granny share a determinant, so it also checks the signs of their crossings. The clove hitch has a separate winding and post clearance check.

`Tube.kt` writes the strand geometry into a reusable mesh. `Lead.kt` limits how far a single drag can move the tail. To replay the first figure-eight move from the default emulator pose, choose **Figure eight**, then **Tie it yourself** and run:

```sh
node tools/drag-path.mjs eight 0.16 0.58 /tmp/bight-eight.json 5200
pico-cli emulator input drag /tmp/bight-eight.json --source eye_hand
```

`tools/stress.sh 150` presses random buttons through the PICO CLI and stops if the app closes.

## License

MIT
