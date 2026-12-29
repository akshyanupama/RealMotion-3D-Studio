# RealMotion 3D Studio

An Android character-animation viewer built with Kotlin, Jetpack Compose, SceneView, and Filament.
The app opens with an offline, rigged human character and offers playback controls for its embedded
animation clips.

## Features

- Bundled CC0 full-body humanoid GLB; no network access is needed for the default character.
- Named Idle, Walk, Run, Dance, and Jump clips plus previous/next navigation through all clips.
- Play/pause controls, camera orbit/pan/zoom gestures, and touch controls to move the character.
- Import a GLB or glTF. For a glTF that references external buffers or textures, select the
  `.gltf` file and all referenced files together in the Android file picker.
- Loading progress and readable errors for models that cannot be opened.

## Bundled character and license

`app/src/main/assets/models/human_male.glb` is a rigged, textured Quaternius Superhero Male
character with 86 embedded animation clips. The character and animations are assembled from
Quaternius's Universal Base Characters and Universal Animation Library packs, each released under
CC0 1.0. The GLB used here is the merged `human_male.glb` from the documented
[no-Blender merge pipeline](https://github.com/NafisRayan/Animate-Rigged-Humanoid-No-Blender).

Sources:

- [Quaternius Universal Base Characters](https://quaternius.com/packs/universalbasecharacters.html)
- [Quaternius Universal Animation Library](https://quaternius.com/packs/universalanimationlibrary.html)
- [Quaternius Universal Animation Library 2](https://quaternius.com/packs/universalanimationlibrary2.html)
- [CC0 1.0 license](https://creativecommons.org/publicdomain/zero/1.0/)

The pack licenses and source details are recorded in [`THIRD_PARTY_NOTICES.md`](THIRD_PARTY_NOTICES.md).

## Build

Use JDK 21, Android SDK API 36, and Gradle 9.4.1:

```sh
gradle assembleDebug
gradle connectedDebugAndroidTest
```

The GitHub Actions workflow builds a debug APK, runs the model-playback smoke test on an Android
emulator, and publishes the APK as a workflow artifact.
