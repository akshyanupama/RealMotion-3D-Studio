package com.realmotion.studio

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import io.github.sceneview.SceneView
import io.github.sceneview.rememberEngine
import io.github.sceneview.rememberModelInstance
import io.github.sceneview.rememberModelLoader
import io.github.sceneview.node.ModelNode as ModelNodeImpl

// Put a rigged, animated .glb human character at this URL, or replace it
// with an asset path such as "models/human.glb" after adding the file to assets.
private const val HUMAN_MODEL_URL = "https://YOUR-HOST/human-character.glb"

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { RealMotionApp() }
    }
}

@Composable
private fun RealMotionApp() {
    val engine = rememberEngine()
    val modelLoader = rememberModelLoader(engine)
    val model = rememberModelInstance(modelLoader, HUMAN_MODEL_URL)
    val nodeRef = remember(model) { arrayOfNulls<ModelNodeImpl>(1) }

    var selectedClip by remember(model) { mutableIntStateOf(0) }
    var isPlaying by remember(model) { mutableStateOf(true) }
    var pausedSeconds by remember(model) { mutableFloatStateOf(0f) }
    var clipCount by remember(model) { mutableIntStateOf(1) }

    MaterialTheme(colorScheme = darkColorScheme(
        primary = Color(0xFF8B9CFF),
        background = Color(0xFF0B1020),
        surface = Color(0xFF171E31)
    )) {
        Column(
            modifier = Modifier.fillMaxSize().background(Color(0xFF0B1020)).padding(16.dp)
        ) {
            Text("REALMOTION", style = MaterialTheme.typography.headlineSmall, color = Color.White)
            Text("3D HUMAN ANIMATION STUDIO", style = MaterialTheme.typography.labelMedium, color = Color(0xFF9EACCC))
            Spacer(Modifier.height(14.dp))

            Box(
                modifier = Modifier.weight(1f).fillMaxWidth()
                    .background(Color(0xFF121A2D), RoundedCornerShape(20.dp))
            ) {
                SceneView(
                    modifier = Modifier.fillMaxSize(),
                    engine = engine,
                    modelLoader = modelLoader
                ) {
                    model?.let { instance ->
                        ModelNode(
                            modelInstance = instance,
                            scaleToUnits = 1.7f,
                            autoAnimate = false,
                            apply = {
                                nodeRef[0] = this
                                clipCount = animator.animationCount.coerceAtLeast(1)
                                playAnimation(selectedClip.coerceIn(0, clipCount - 1))
                            }
                        )
                    }
                }
                if (model == null) {
                    Column(
                        modifier = Modifier.align(Alignment.Center).padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        CircularProgressIndicator()
                        Spacer(Modifier.height(12.dp))
                        Text("Add your animated human GLB model", color = Color.White)
                        Text("Set HUMAN_MODEL_URL in MainActivity.kt", color = Color(0xFF9EACCC))
                    }
                }
                Surface(
                    modifier = Modifier.align(Alignment.TopEnd).padding(12.dp),
                    color = Color(0xCC202B45), shape = RoundedCornerShape(50)
                ) {
                    Text("LIVE 3D VIEW", color = Color.White, modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp))
                }
            }

            Spacer(Modifier.height(14.dp))
            Text("ANIMATION CLIP", color = Color(0xFF9EACCC), style = MaterialTheme.typography.labelMedium)
            Spacer(Modifier.height(8.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                OutlinedButton(
                    onClick = {
                        selectedClip = (selectedClip - 1).coerceAtLeast(0)
                        nodeRef[0]?.let { node ->
                            node.playingAnimations.clear()
                            node.playAnimation(selectedClip)
                            isPlaying = true
                        }
                    },
                    enabled = model != null && selectedClip > 0
                ) { Text("Prev") }
                Text("  Clip ${selectedClip + 1} / $clipCount  ", color = Color.White)
                OutlinedButton(
                    onClick = {
                        selectedClip = (selectedClip + 1).coerceAtMost(clipCount - 1)
                        nodeRef[0]?.let { node ->
                            node.playingAnimations.clear()
                            node.playAnimation(selectedClip)
                            isPlaying = true
                        }
                    },
                    enabled = model != null && selectedClip < clipCount - 1
                ) { Text("Next") }
                Spacer(Modifier.weight(1f))
                Button(
                    enabled = model != null,
                    onClick = {
                        val node = nodeRef[0] ?: return@Button
                        if (isPlaying) {
                            val playing = node.playingAnimations[selectedClip]
                            if (playing != null) {
                                pausedSeconds = (System.nanoTime() - playing.startTime) / 1_000_000_000f
                                node.playingAnimations.clear()
                                node.animator.applyAnimation(selectedClip, pausedSeconds)
                                node.animator.updateBoneMatrices()
                                node.requestRender()
                            }
                        } else {
                            val start = System.nanoTime() - (pausedSeconds * 1_000_000_000L).toLong()
                            node.playingAnimations[selectedClip] = ModelNodeImpl.PlayingAnimation(startTime = start)
                            node.requestRender()
                        }
                        isPlaying = !isPlaying
                    }
                ) { Text(if (isPlaying) "Pause" else "Play") }
            }

            Spacer(Modifier.height(12.dp))
            Text(
                "Model requirement: a rigged GLB with embedded animation clips. This starter previews and plays clips; video rendering/export is a later module.",
                color = Color(0xFF9EACCC),
                style = MaterialTheme.typography.bodySmall
            )
        }
    }
}
