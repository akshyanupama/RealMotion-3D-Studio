# RealMotion 3D Studio (Android starter)

An Android/Kotlin + Jetpack Compose starter for viewing and playing rigged 3D character animation clips.

## Included
- Native Android project
- SceneView + Filament real-time 3D renderer
- GLB/glTF model loading
- Touch camera interaction provided by SceneView
- Animation clip selection and play/pause controls
- Dark studio-style interface

## Important: add a human character
This repository does not bundle a commercial human model. Use a model you own or have permission to use.
It must be a rigged `.glb` with animation clips embedded.

1. Open `app/src/main/java/com/realmotion/studio/MainActivity.kt`.
2. Replace `HUMAN_MODEL_URL` with a direct HTTPS URL to your animated `.glb`.
3. Or put the model at `app/src/main/assets/models/human.glb` and change the constant to `models/human.glb`.
4. Open the project in Android Studio and sync Gradle.

## Build requirements
- Android Studio compatible with Android Gradle Plugin 9.4.1
- JDK 21
- Android SDK compile API 37
- Android device API 24+ with OpenGL ES 3.0

## GitHub
Create a new GitHub repository, then upload this folder or push it with Git.

## Current scope
This is a starter MVP, not a finished professional animation suite. It previews a rigged character and plays animation clips. Character sculpting, custom rigging, facial/lip-sync tools, timeline/keyframe editing, audio recording, and MP4 rendering/export still need to be implemented and tested.

## Rendering engine
SceneView is open-source under Apache-2.0 and uses Google's Filament renderer. Check the licenses of any 3D models, textures, motion-capture clips, and audio you add.
