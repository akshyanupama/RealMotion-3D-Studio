package com.realmotion.studio

import android.content.Context
import android.net.Uri
import android.os.Bundle
import android.provider.OpenableColumns
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.sceneview.loaders.ModelLoader
import io.github.sceneview.SceneView
import io.github.sceneview.math.Position
import io.github.sceneview.model.ModelInstance
import io.github.sceneview.model.model
import io.github.sceneview.node.ModelNode as ModelNodeImpl
import io.github.sceneview.rememberEngine
import io.github.sceneview.rememberModelLoader
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONException
import org.json.JSONObject
import java.io.File
import java.io.IOException
import java.util.UUID

private const val DEFAULT_MODEL_LOCATION = "models/human_male.glb"

private sealed interface CharacterModelState {
    data object Loading : CharacterModelState
    data class Ready(val instance: ModelInstance) : CharacterModelState
    data class Failed(val message: String) : CharacterModelState
}

private data class AnimationPreset(val label: String, val clipName: String)

private val animationPresets = listOf(
    AnimationPreset("Idle", "Idle_Loop"),
    AnimationPreset("Walk", "Walk_Loop"),
    AnimationPreset("Run", "Sprint_Loop"),
    AnimationPreset("Dance", "Dance_Loop"),
    AnimationPreset("Jump", "Jump_Loop")
)

private data class ImportedModel(val location: String, val directory: File)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { RealMotionApp() }
    }
}

@Composable
private fun RealMotionApp() {
    val context = LocalContext.current
    val engine = rememberEngine()
    val modelLoader = rememberModelLoader(engine)
    val importScope = rememberCoroutineScope()
    var modelLocation by remember { mutableStateOf(DEFAULT_MODEL_LOCATION) }
    var importedDirectory by remember { mutableStateOf<File?>(null) }
    var importError by remember { mutableStateOf<String?>(null) }
    var retryToken by remember { mutableIntStateOf(0) }
    var hasRenderedFrame by remember { mutableStateOf(false) }

    val importPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenMultipleDocuments()
    ) { selectedUris ->
        if (selectedUris.isNotEmpty()) {
            importScope.launch {
                importError = null
                try {
                    val imported = withContext(Dispatchers.IO) {
                        importModel(context, selectedUris)
                    }
                    importedDirectory = imported.directory
                    modelLocation = imported.location
                    hasRenderedFrame = false
                } catch (error: IOException) {
                    importError = error.localizedMessage ?: "The selected model files could not be read."
                } catch (error: JSONException) {
                    importError = error.localizedMessage ?: "The glTF file is not valid JSON."
                } catch (error: SecurityException) {
                    importError = error.localizedMessage ?: "Android denied access to one of the selected files."
                } catch (error: IllegalArgumentException) {
                    importError = error.localizedMessage ?: "The selected model contains an invalid resource path."
                }
            }
        }
    }

    val directory = importedDirectory
    val modelState = key(modelLocation, retryToken) {
        rememberCharacterModelState(modelLoader, modelLocation) { resourceName ->
            directory?.let { resolveImportedResource(it, resourceName) }
                ?: ModelLoader.getFolderPath(modelLocation, resourceName)
        }
    }
    val modelInstance = (modelState as? CharacterModelState.Ready)?.instance
    val nodeRef = remember(modelInstance) { arrayOfNulls<ModelNodeImpl>(1) }
    var animationNames by remember(modelInstance) { mutableStateOf(emptyList<String>()) }
    var selectedClip by remember(modelInstance) { mutableIntStateOf(0) }
    var isPlaying by remember(modelInstance) { mutableStateOf(false) }
    var pausedSeconds by remember(modelInstance) { mutableFloatStateOf(0f) }

    fun playClip(index: Int) {
        val node = nodeRef[0] ?: return
        if (index !in animationNames.indices) return
        node.playingAnimations.clear()
        node.playAnimation(index)
        node.requestRender()
        selectedClip = index
        pausedSeconds = 0f
        isPlaying = node.playingAnimations.containsKey(index)
    }

    fun moveCharacter(deltaX: Float, deltaZ: Float) {
        val node = nodeRef[0] ?: return
        val position = node.position
        node.position = Position(
            x = position.x + deltaX,
            y = position.y,
            z = position.z + deltaZ
        )
        node.requestRender()
    }

    MaterialTheme(colorScheme = darkColorScheme(
        primary = Color(0xFF8B9CFF),
        background = Color(0xFF0B1020),
        surface = Color(0xFF171E31)
    )) {
        Column(
            modifier = Modifier.fillMaxSize().background(Color(0xFF0B1020)).padding(16.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("REALMOTION", style = MaterialTheme.typography.headlineSmall, color = Color.White)
                    Text("3D HUMAN ANIMATION STUDIO", style = MaterialTheme.typography.labelMedium, color = Color(0xFF9EACCC))
                }
                OutlinedButton(onClick = { importPicker.launch(arrayOf("*/*")) }) {
                    Text("Import GLB / glTF")
                }
            }
            Spacer(Modifier.height(14.dp))

            Box(
                modifier = Modifier.weight(1f).fillMaxWidth()
                    .background(Color(0xFF121A2D), RoundedCornerShape(20.dp))
            ) {
                SceneView(
                    modifier = Modifier.fillMaxSize(),
                    engine = engine,
                    modelLoader = modelLoader,
                    onFrame = { if (!hasRenderedFrame) hasRenderedFrame = true }
                ) {
                    modelInstance?.let { instance ->
                        ModelNode(
                            modelInstance = instance,
                            scaleToUnits = 1.8f,
                            autoAnimate = false,
                            apply = {
                                if (nodeRef[0] !== this) {
                                    nodeRef[0] = this
                                    animationNames = (0 until animator.animationCount)
                                        .map { animator.getAnimationName(it).orEmpty() }
                                    val idleIndex = animationNames.indexOf("Idle_Loop")
                                        .takeIf { it >= 0 } ?: 0
                                    if (animationNames.isNotEmpty()) {
                                        selectedClip = idleIndex
                                        playAnimation(idleIndex)
                                        requestRender()
                                        isPlaying = playingAnimations.containsKey(idleIndex)
                                    }
                                }
                            }
                        )
                    }
                }
                when (val state = modelState) {
                    CharacterModelState.Loading -> {
                        Column(
                            modifier = Modifier.align(Alignment.Center).padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            CircularProgressIndicator()
                            Spacer(Modifier.height(12.dp))
                            Text("Loading 3D character...", color = Color.White)
                        }
                    }
                    is CharacterModelState.Failed -> {
                        Column(
                            modifier = Modifier.align(Alignment.Center).padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text("Could not load this 3D model.", color = Color.White)
                            Text(
                                state.message,
                                color = Color(0xFFFFA6A6),
                                maxLines = 4,
                                overflow = TextOverflow.Ellipsis
                            )
                            Button(onClick = { retryToken++ }) { Text("Retry") }
                        }
                    }
                    is CharacterModelState.Ready -> {
                        Column(
                            modifier = Modifier.align(Alignment.TopStart).padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                "MODEL READY | ${animationNames.size} CLIPS",
                                modifier = Modifier.testTag("model-ready"),
                                color = Color.White,
                                style = MaterialTheme.typography.labelMedium
                            )
                            if (hasRenderedFrame) {
                                Text(
                                    "3D renderer active",
                                    modifier = Modifier.testTag("rendered-frame"),
                                    color = Color(0xFF9EACCC),
                                    style = MaterialTheme.typography.labelSmall
                                )
                            }
                        }
                    }
                }
                if (modelState is CharacterModelState.Ready) {
                    Surface(
                        modifier = Modifier.align(Alignment.BottomCenter).padding(10.dp),
                        color = Color(0xCC202B45), shape = RoundedCornerShape(50)
                    ) {
                        Text(
                            "Drag to orbit | pinch to zoom | move below",
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                            fontSize = 11.sp
                        )
                    }
                }
                if (modelState == CharacterModelState.Loading) {
                    Column(modifier = Modifier.align(Alignment.TopEnd).padding(12.dp)) {
                        Text("OFFLINE CHARACTER", color = Color(0xFF9EACCC), fontSize = 11.sp)
                    }
                }
            }

            Spacer(Modifier.height(14.dp))
            Text("MOVE CHARACTER", color = Color(0xFF9EACCC), style = MaterialTheme.typography.labelMedium)
            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .testTag("position-controls"),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedButton(onClick = { moveCharacter(-0.15f, 0f) }, enabled = modelInstance != null) {
                    Text("Left")
                }
                OutlinedButton(onClick = { moveCharacter(0.15f, 0f) }, enabled = modelInstance != null) {
                    Text("Right")
                }
                OutlinedButton(onClick = { moveCharacter(0f, -0.15f) }, enabled = modelInstance != null) {
                    Text("Forward")
                }
                OutlinedButton(onClick = { moveCharacter(0f, 0.15f) }, enabled = modelInstance != null) {
                    Text("Back")
                }
                OutlinedButton(
                    onClick = {
                        nodeRef[0]?.position = Position(x = 0f, y = 0f, z = 0f)
                        nodeRef[0]?.requestRender()
                    },
                    enabled = modelInstance != null
                ) { Text("Reset") }
            }

            Spacer(Modifier.height(8.dp))
            Text("ANIMATIONS", color = Color(0xFF9EACCC), style = MaterialTheme.typography.labelMedium)
            Row(
                modifier = Modifier.fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .testTag("animation-presets"),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                animationPresets.forEach { preset ->
                    val presetIndex = animationNames.indexOf(preset.clipName)
                    Button(
                        modifier = Modifier.testTag("preset-${preset.label}"),
                        enabled = modelInstance != null && presetIndex >= 0,
                        onClick = { playClip(presetIndex) }
                    ) { Text(preset.label) }
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                OutlinedButton(
                    onClick = { playClip((selectedClip - 1).coerceAtLeast(0)) },
                    enabled = modelInstance != null && selectedClip > 0
                ) { Text("Prev") }
                Text(
                    "Clip ${if (animationNames.isEmpty()) 0 else selectedClip + 1} / ${animationNames.size}",
                    color = Color.White,
                    modifier = Modifier.weight(1f).testTag("playing-clip"),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                OutlinedButton(
                    onClick = { playClip((selectedClip + 1).coerceAtMost(animationNames.lastIndex)) },
                    enabled = modelInstance != null && selectedClip < animationNames.lastIndex
                ) { Text("Next") }
                Button(
                    enabled = modelInstance != null && animationNames.isNotEmpty(),
                    onClick = {
                        val node = nodeRef[0] ?: return@Button
                        if (isPlaying) {
                            val playing = node.playingAnimations[selectedClip]
                            if (playing != null) {
                                pausedSeconds =
                                    (System.nanoTime() - playing.startTime) / 1_000_000_000f
                                node.playingAnimations.clear()
                                node.animator.applyAnimation(selectedClip, pausedSeconds)
                                node.animator.updateBoneMatrices()
                                node.requestRender()
                            }
                        } else {
                            val start =
                                System.nanoTime() - (pausedSeconds * 1_000_000_000L).toLong()
                            node.playingAnimations[selectedClip] =
                                ModelNodeImpl.PlayingAnimation(startTime = start)
                            node.requestRender()
                        }
                        isPlaying = !isPlaying
                    }
                ) { Text(if (isPlaying) "Pause" else "Play") }
            }
            Text(
                "Now playing: ${animationNames.getOrNull(selectedClip) ?: "No animation"}",
                modifier = Modifier.testTag("active-clip"),
                color = Color(0xFF9EACCC),
                style = MaterialTheme.typography.bodySmall
            )
            Text(
                if (isPlaying) "Animation playing" else "Animation paused",
                modifier = Modifier.testTag("playback-state"),
                color = Color(0xFF9EACCC),
                style = MaterialTheme.typography.bodySmall
            )
            if (importError != null) {
                Text(
                    importError.orEmpty(),
                    color = Color(0xFFFFA6A6),
                    style = MaterialTheme.typography.bodySmall
                )
            }
            Text(
                "For glTF imports, select the .gltf plus any referenced .bin and texture files.",
                color = Color(0xFF9EACCC),
                style = MaterialTheme.typography.bodySmall
            )
        }
    }
}

@Composable
private fun rememberCharacterModelState(
    modelLoader: ModelLoader,
    fileLocation: String,
    resourceResolver: (String) -> String
): CharacterModelState {
    val state = produceState<CharacterModelState>(
        initialValue = CharacterModelState.Loading,
        key1 = modelLoader,
        key2 = fileLocation
    ) {
        value = CharacterModelState.Loading
        try {
            val instance = modelLoader.loadModelInstance(fileLocation, resourceResolver)
            value = if (instance != null) {
                CharacterModelState.Ready(instance)
            } else {
                CharacterModelState.Failed(
                    "SceneView could not read or parse this model. Check the file format and glTF resources."
                )
            }
        } catch (error: CancellationException) {
            throw error
        } catch (error: IOException) {
            value = CharacterModelState.Failed(
                error.localizedMessage ?: "The model file could not be read."
            )
        } catch (error: SecurityException) {
            value = CharacterModelState.Failed(
                error.localizedMessage ?: "Android denied access to the model file."
            )
        } catch (error: IllegalArgumentException) {
            value = CharacterModelState.Failed(
                error.localizedMessage ?: "The model file is invalid or incomplete."
            )
        } catch (error: Exception) {
            value = CharacterModelState.Failed(
                error.localizedMessage ?: "SceneView encountered an error while loading the model."
            )
        }
    }.value
    val instance = (state as? CharacterModelState.Ready)?.instance
    DisposableEffect(modelLoader, instance) {
        onDispose { instance?.let { modelLoader.destroyModel(it.model) } }
    }
    return state
}

private fun importModel(context: Context, selectedUris: List<Uri>): ImportedModel {
    val documents = selectedUris.map { uri -> uri to displayName(context, uri) }
    val modelDocuments = documents.filter { (_, name) ->
        name.endsWith(".glb", ignoreCase = true) || name.endsWith(".gltf", ignoreCase = true)
    }
    if (modelDocuments.size != 1) {
        throw IOException("Select exactly one .glb or .gltf model file.")
    }

    val (modelUri, modelName) = modelDocuments.single()
    val directory = File(context.cacheDir, "imported-models/${UUID.randomUUID()}")
    if (!directory.mkdirs()) {
        throw IOException("Android could not create a folder for the imported model.")
    }
    val safeModelName = File(modelName).name.takeIf { it.isNotBlank() } ?: "character.gltf"
    val modelFile = File(directory, safeModelName)
    copyDocument(context, modelUri, modelFile)

    if (safeModelName.endsWith(".gltf", ignoreCase = true)) {
        val gltf = JSONObject(modelFile.readText())
        val references = linkedSetOf<String>()
        listOf("buffers", "images").forEach { property ->
            val resources = gltf.optJSONArray(property) ?: return@forEach
            for (index in 0 until resources.length()) {
                val resourceUri = resources.getJSONObject(index).optString("uri", "")
                if (resourceUri.isNotBlank() && !resourceUri.startsWith("data:", ignoreCase = true)) {
                    references += safeRelativeResourcePath(resourceUri)
                }
            }
        }

        references.forEach { resourcePath ->
            val basename = resourcePath.substringAfterLast('/')
            val matches = documents.filter { (uri, name) ->
                uri != modelUri && File(name).name == basename
            }
            if (matches.size != 1) {
                throw IOException(
                    "Select the glTF file and each referenced buffer or texture file. Missing or ambiguous: $basename"
                )
            }
            copyDocument(context, matches.single().first, File(directory, resourcePath))
        }
    }

    return ImportedModel(modelFile.toURI().toString(), directory)
}

private fun displayName(context: Context, uri: Uri): String {
    context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
        ?.use { cursor ->
            if (cursor.moveToFirst()) {
                val column = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (column >= 0) cursor.getString(column)?.let { return it }
            }
        }
    return uri.lastPathSegment?.substringAfterLast('/') ?: "selected-file"
}

private fun copyDocument(context: Context, uri: Uri, destination: File) {
    destination.parentFile?.let { parent ->
        if (!parent.exists() && !parent.mkdirs()) {
            throw IOException("Android could not create an imported model resource folder.")
        }
    }
    val input = context.contentResolver.openInputStream(uri)
        ?: throw IOException("Android could not open ${displayName(context, uri)}.")
    input.use { source ->
        destination.outputStream().use { output -> source.copyTo(output) }
    }
}

private fun safeRelativeResourcePath(resourceUri: String): String {
    val decoded = Uri.decode(resourceUri).substringBefore('?').substringBefore('#')
    if (decoded.isBlank() || decoded.startsWith('/') || decoded.contains('\\')) {
        throw IOException("The glTF contains an unsupported resource path: $resourceUri")
    }
    val segments = decoded.split('/')
    if (segments.any { it.isBlank() || it == "." || it == ".." }) {
        throw IOException("The glTF contains an unsafe resource path: $resourceUri")
    }
    return segments.joinToString(File.separator)
}

private fun resolveImportedResource(directory: File, resourceName: String): String {
    val decodedName = Uri.decode(resourceName).substringBefore('?').substringBefore('#')
    val root = directory.canonicalFile
    val resource = File(root, decodedName).canonicalFile
    if (!resource.path.startsWith(root.path + File.separator) || !resource.isFile) {
        throw IOException("The imported model references a missing file: $resourceName")
    }
    return resource.toURI().toString()
}
