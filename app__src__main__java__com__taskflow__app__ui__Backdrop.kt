package com.taskflow.app.ui

import android.graphics.BitmapFactory
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.taskflow.app.data.AppSettings
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

/** Full-screen background behind every screen. */
@Composable
fun AppBackdrop(settings: AppSettings, pictureVersion: Int) {
    when (settings.background) {
        "image" -> PictureBackdrop(pictureVersion)
        "espada" -> NightScene(settings.rank, settings.showRank)
        else -> Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background))
    }
}

@Composable
private fun PictureBackdrop(version: Int) {
    val context = LocalContext.current
    val picture by produceState<ImageBitmap?>(null, version) {
        value = withContext(Dispatchers.IO) {
            val file = File(context.filesDir, "background.jpg")
            if (file.exists()) BitmapFactory.decodeFile(file.path)?.asImageBitmap() else null
        }
    }
    Box(Modifier.fillMaxSize().background(Color(0xFF0B0F14))) {
        picture?.let {
            Image(it, contentDescription = null, modifier = Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
        }
        // Dark layer so text stays readable on bright pictures.
        Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.55f)))
    }
}

/**
 * Original artwork drawn with code (no image files): a pale moon, a pair of bat-style wings,
 * a spiked tail and a big faint rank number. Everything is a simple vector path.
 */
@Composable
private fun NightScene(rank: Int, showRank: Boolean) {
    Box(Modifier.fillMaxSize()) {
        Canvas(Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height

            drawRect(Brush.verticalGradient(listOf(Color(0xFF05080B), Color(0xFF0D141A), Color(0xFF0A1014))))

            // Moon glow + disc
            val moon = Offset(w * 0.5f, h * 0.2f)
            drawCircle(
                brush = Brush.radialGradient(listOf(Color(0x3358E6A8), Color.Transparent), center = moon, radius = w * 0.8f),
                radius = w * 0.8f,
                center = moon
            )
            drawCircle(Color(0xFFE9F5EE).copy(alpha = 0.10f), radius = w * 0.17f, center = moon)

            // Wings (right and mirrored left)
            val wingSize = w * 0.62f
            val wingTop = h * 0.24f
            for (dir in listOf(1f, -1f)) {
                val wing = Path()
                buildWing(wing, w * 0.5f, wingTop, wingSize, dir)
                drawPath(wing, Color(0xFFDDEFE6).copy(alpha = 0.07f))
                drawPath(wing, Color(0xFF6EE7B7).copy(alpha = 0.22f), style = Stroke(width = 1.5.dp.toPx()))
            }

            // Tail: long curve from the bottom-left with a spade tip
            val tail = Path().apply {
                moveTo(-0.05f * w, 0.93f * h)
                cubicTo(0.30f * w, 1.00f * h, 0.55f * w, 0.74f * h, 0.80f * w, 0.82f * h)
                cubicTo(0.88f * w, 0.85f * h, 0.94f * w, 0.78f * h, 0.95f * w, 0.71f * h)
            }
            drawPath(
                tail,
                Color(0xFF6EE7B7).copy(alpha = 0.22f),
                style = Stroke(width = 6.dp.toPx(), cap = StrokeCap.Round)
            )
            val tip = Path().apply {
                moveTo(0.95f * w, 0.71f * h - 0.045f * w)
                lineTo(0.95f * w - 0.025f * w, 0.71f * h + 0.005f * w)
                lineTo(0.95f * w + 0.025f * w, 0.71f * h + 0.005f * w)
                close()
            }
            drawPath(tip, Color(0xFF6EE7B7).copy(alpha = 0.30f))
        }

        if (showRank) {
            Text(
                rank.toString(),
                fontSize = 300.sp,
                fontWeight = FontWeight.Black,
                color = Color(0xFF6EE7B7).copy(alpha = 0.07f),
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(end = 16.dp, bottom = 56.dp)
            )
        }
    }
}

/** One bat-style wing. [dir] = 1 for the right wing, -1 for the left (mirrored). */
private fun buildWing(path: Path, originX: Float, originY: Float, s: Float, dir: Float) {
    fun x(v: Float) = originX + dir * v * s
    fun y(v: Float) = originY + v * s
    path.moveTo(x(0f), y(0f))
    path.cubicTo(x(0.3f), y(-0.55f), x(0.8f), y(-0.75f), x(1.0f), y(-0.45f))
    path.cubicTo(x(0.95f), y(-0.15f), x(0.85f), y(0.0f), x(0.8f), y(0.05f))
    path.quadraticBezierTo(x(0.7f), y(-0.05f), x(0.6f), y(0.22f))
    path.quadraticBezierTo(x(0.5f), y(0.05f), x(0.4f), y(0.30f))
    path.quadraticBezierTo(x(0.3f), y(0.12f), x(0.18f), y(0.34f))
    path.quadraticBezierTo(x(0.12f), y(0.2f), x(0f), y(0.25f))
    path.close()
}
