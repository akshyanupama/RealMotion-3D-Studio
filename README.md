# RealMotion 3D Studio

RealMotion 3D Studio is an Android/Kotlin app for viewing and playing rigged 3D character animation clips. It uses Jetpack Compose and SceneView/Filament for GLB/glTF rendering, touch camera controls, animation clip selection, and play/pause controls.

## Download and install the APK

GitHub Actions builds a debug APK for each push and pull request.

1. Open this repository on GitHub and select **Actions**.
2. Open a successful **Build Android debug APK** workflow run.
3. In **Artifacts**, download `realm-motion-debug-apk` and unzip it.
4. Transfer `app-debug.apk` to your Android device and open it. If prompted, allow your file manager or browser to install unknown apps, then confirm **Install**.

The app requires Android 7.0 (API 24) or newer and OpenGL ES 3.0. A debug APK is intended for testing, not Play Store distribution.

## Build locally

Install JDK 17 and Android SDK Platform 37, then run:

```bash
./gradlew assembleDebug
```

The APK is written to `app/build/outputs/apk/debug/app-debug.apk`.

## Add a human character

This repository does not bundle a commercial human model. Use a model you own or have permission to use, with a rig and embedded animation clips.

1. In `app/src/main/java/com/realmotion/studio/MainActivity.kt`, replace `HUMAN_MODEL_URL` with a direct HTTPS URL to the animated `.glb`.
2. Alternatively, add the model at `app/src/main/assets/models/human.glb` and set the constant to `models/human.glb`.

## Scope and licenses

This starter previews a rigged character and plays embedded clips. Character sculpting, custom rigging, facial/lip-sync tools, timeline/keyframe editing, audio recording, and MP4 rendering/export are not included.

SceneView is open-source under Apache-2.0 and uses Google's Filament renderer. Check the licenses of any 3D models, textures, motion-capture clips, and audio you add.
