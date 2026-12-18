package org.oxygenrr.launcher

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

object OxygenPalette {
    val PitchBlack = Color(0xFF000000)
    val CardDark = Color(0xFF121212)
    val TileObsidian = Color(0xFF141414)
    val TileBorder = Color(0xFF282828)
    val OnePlusRed = Color(0xFFEB0028)
    val TextPrimary = Color(0xFFFFFFFF)
    val TextSecondary = Color(0xFF9A9A9A)
    val Divider = Color(0xFF1F1F1F)
}

private enum class CustomGlyph {
    PHONE,
    MESSAGES,
    CAMERA,
    SETTINGS,
    CLOCK,
    GALLERY,
    FILES,
    BROWSER,
    MUSIC,
    CALCULATOR,
    CALENDAR,
    RECORDER,
    PLAY_STORE,
    CONTACTS,
    TERMINAL,
    WHATSAPP,
    GOOGLE,
    GMAIL,
    DRIVE,
    MAPS,
    YOUTUBE,
    FACEBOOK,
    MESSENGER,
    INSTAGRAM,
    TELEGRAM,
    SPOTIFY,
    X_SOCIAL,
    SHOPPING,
}

fun hasCustomVectorGlyph(pkg: String): Boolean = matchCustomGlyph(pkg) != null

private fun matchCustomGlyph(pkg: String): CustomGlyph? {
    val p = pkg.lowercase()
    return when {
        p == "com.whatsapp" || p == "com.whatsapp.w4b" -> CustomGlyph.WHATSAPP
        p == "com.google.android.googlequicksearchbox" -> CustomGlyph.GOOGLE
        p == "com.google.android.gm" -> CustomGlyph.GMAIL
        p == "com.google.android.apps.docs" -> CustomGlyph.DRIVE
        p == "com.google.android.apps.maps" -> CustomGlyph.MAPS
        p == "com.google.android.youtube" || p.contains("revanced") -> CustomGlyph.YOUTUBE
        p == "com.facebook.katana" || p == "com.facebook.lite" -> CustomGlyph.FACEBOOK
        p == "com.facebook.orca" || p == "com.facebook.mlite" -> CustomGlyph.MESSENGER
        p == "com.instagram.android" -> CustomGlyph.INSTAGRAM
        p.contains("telegram") || p.contains("challegram") -> CustomGlyph.TELEGRAM
        p.contains("spotify") -> CustomGlyph.SPOTIFY
        p == "com.twitter.android" -> CustomGlyph.X_SOCIAL
        p.contains("hepsiburada") || p.contains("trendyol") || p.contains("amazon.mshop") -> CustomGlyph.SHOPPING
        p.contains("dialer") || p == "com.android.phone" -> CustomGlyph.PHONE
        p.contains("messaging") || p.contains("mms") || p.contains("sms") -> CustomGlyph.MESSAGES
        p.contains("aperture") || p.contains("camera") || p.contains("scan3d") || p.contains("ruler") -> CustomGlyph.CAMERA
        p == "com.android.settings" -> CustomGlyph.SETTINGS
        p.contains("deskclock") || p.endsWith(".clock") -> CustomGlyph.CLOCK
        p.contains("glimpse") || p.contains("gallery") || p.contains("photos") -> CustomGlyph.GALLERY
        p.contains("documentsui") || p.contains("files") -> CustomGlyph.FILES
        p.contains("jelly") || p.contains("chrome") || p.contains("browser") || p.contains("firefox") -> CustomGlyph.BROWSER
        p.contains("twelve") || p.contains("music") || p.contains("eleven") -> CustomGlyph.MUSIC
        p.contains("calculator") -> CustomGlyph.CALCULATOR
        p.contains("etar") || p.contains("calendar") -> CustomGlyph.CALENDAR
        p.contains("recorder") -> CustomGlyph.RECORDER
        p == "com.android.vending" -> CustomGlyph.PLAY_STORE
        p.contains("contacts") -> CustomGlyph.CONTACTS
        p.contains("termux") || p.contains("terminal") -> CustomGlyph.TERMINAL
        else -> null
    }
}

@Composable
fun OxygenAppIcon(
    app: AppEntry,
    obsidianMode: Boolean,
    size: Dp = 56.dp,
    modifier: Modifier = Modifier,
) {
    val shape = RoundedCornerShape(13.dp)
    val glyph = remember(app.packageName) { matchCustomGlyph(app.packageName) }

    if (obsidianMode && glyph != null) {
        Box(
            modifier = modifier
                .size(size)
                .clip(shape)
                .background(OxygenPalette.TileObsidian)
                .border(1.dp, OxygenPalette.TileBorder, shape),
            contentAlignment = Alignment.Center,
        ) {
            Canvas(modifier = Modifier.fillMaxSize().padding(11.dp)) {
                drawOxygenGlyph(glyph)
            }
        }
    } else if (obsidianMode) {
        // Automatic OxygenRR monochrome silhouette engine for EVERY other app
        Box(
            modifier = modifier
                .size(size)
                .clip(shape)
                .background(OxygenPalette.TileObsidian)
                .border(1.dp, OxygenPalette.TileBorder, shape),
            contentAlignment = Alignment.Center,
        ) {
            when {
                app.monochromeIcon != null -> {
                    // Android 13-17 native monochrome vector layer -> razor-sharp pure white on obsidian!
                    Image(
                        bitmap = app.monochromeIcon,
                        contentDescription = app.label,
                        colorFilter = ColorFilter.tint(Color(0xFFF2F2F2)),
                        modifier = Modifier.fillMaxSize().padding(11.dp),
                    )
                }
                app.foregroundIcon != null -> {
                    // Stripped adaptive foreground layer (no loud background plate) -> sleek monochrome
                    val fgFilter = remember {
                        val matrix = ColorMatrix().apply { setToSaturation(0.0f) }
                        ColorFilter.colorMatrix(matrix)
                    }
                    Image(
                        bitmap = app.foregroundIcon,
                        contentDescription = app.label,
                        colorFilter = fgFilter,
                        modifier = Modifier.fillMaxSize().padding(10.dp),
                    )
                }
                app.icon != null -> {
                    val monoFilter = remember {
                        val matrix = ColorMatrix().apply { setToSaturation(0.08f) }
                        ColorFilter.colorMatrix(matrix)
                    }
                    Image(
                        bitmap = app.icon,
                        contentDescription = app.label,
                        colorFilter = monoFilter,
                        modifier = Modifier.fillMaxSize().padding(9.dp).clip(RoundedCornerShape(8.dp)),
                    )
                }
            }
        }
    } else {
        Box(
            modifier = modifier
                .size(size)
                .clip(shape),
            contentAlignment = Alignment.Center,
        ) {
            if (app.icon != null) {
                Image(
                    bitmap = app.icon,
                    contentDescription = app.label,
                    modifier = Modifier.fillMaxSize(),
                )
            }
        }
    }
}

private fun DrawScope.drawOxygenGlyph(glyph: CustomGlyph) {
    val w = size.width
    val h = size.height
    val sw = w * 0.072f
    val whiteStroke = Stroke(width = sw, cap = StrokeCap.Round, join = StrokeJoin.Round)
    val redStroke = Stroke(width = sw, cap = StrokeCap.Round, join = StrokeJoin.Round)
    val white = Color.White
    val red = OxygenPalette.OnePlusRed

    when (glyph) {
        CustomGlyph.PHONE -> {
            val path = Path().apply {
                moveTo(w * 0.24f, h * 0.18f)
                lineTo(w * 0.36f, h * 0.18f)
                lineTo(w * 0.42f, h * 0.36f)
                lineTo(w * 0.33f, h * 0.45f)
                quadraticTo(w * 0.42f, h * 0.62f, w * 0.56f, h * 0.68f)
                lineTo(w * 0.65f, h * 0.59f)
                lineTo(w * 0.82f, h * 0.65f)
                lineTo(w * 0.82f, h * 0.78f)
                quadraticTo(w * 0.82f, h * 0.86f, w * 0.72f, h * 0.86f)
                quadraticTo(w * 0.20f, h * 0.80f, w * 0.16f, h * 0.28f)
                quadraticTo(w * 0.16f, h * 0.18f, w * 0.24f, h * 0.18f)
                close()
            }
            drawPath(path, white, style = whiteStroke)
            drawCircle(red, radius = w * 0.085f, center = Offset(w * 0.77f, h * 0.22f))
        }

        CustomGlyph.MESSAGES -> {
            val path = Path().apply {
                moveTo(w * 0.22f, h * 0.22f)
                lineTo(w * 0.78f, h * 0.22f)
                quadraticTo(w * 0.88f, h * 0.22f, w * 0.88f, h * 0.34f)
                lineTo(w * 0.88f, h * 0.62f)
                quadraticTo(w * 0.88f, h * 0.74f, w * 0.76f, h * 0.74f)
                lineTo(w * 0.40f, h * 0.74f)
                lineTo(w * 0.20f, h * 0.86f)
                lineTo(w * 0.24f, h * 0.72f)
                quadraticTo(w * 0.12f, h * 0.70f, w * 0.12f, h * 0.60f)
                lineTo(w * 0.12f, h * 0.34f)
                quadraticTo(w * 0.12f, h * 0.22f, w * 0.22f, h * 0.22f)
                close()
            }
            drawPath(path, white, style = whiteStroke)
            drawCircle(red, radius = w * 0.055f, center = Offset(w * 0.41f, h * 0.48f))
            drawCircle(red, radius = w * 0.055f, center = Offset(w * 0.59f, h * 0.48f))
        }

        CustomGlyph.CAMERA -> {
            val body = Path().apply {
                moveTo(w * 0.14f, h * 0.32f)
                lineTo(w * 0.32f, h * 0.32f)
                lineTo(w * 0.39f, h * 0.20f)
                lineTo(w * 0.61f, h * 0.20f)
                lineTo(w * 0.68f, h * 0.32f)
                lineTo(w * 0.86f, h * 0.32f)
                quadraticTo(w * 0.90f, h * 0.32f, w * 0.90f, h * 0.38f)
                lineTo(w * 0.90f, h * 0.78f)
                quadraticTo(w * 0.90f, h * 0.84f, w * 0.84f, h * 0.84f)
                lineTo(w * 0.16f, h * 0.84f)
                quadraticTo(w * 0.10f, h * 0.84f, w * 0.10f, h * 0.78f)
                lineTo(w * 0.10f, h * 0.38f)
                quadraticTo(w * 0.10f, h * 0.32f, w * 0.14f, h * 0.32f)
                close()
            }
            drawPath(body, white, style = whiteStroke)
            drawCircle(white, radius = w * 0.17f, center = Offset(w * 0.50f, h * 0.58f), style = whiteStroke)
            drawCircle(red, radius = w * 0.06f, center = Offset(w * 0.78f, h * 0.22f))
        }

        CustomGlyph.SETTINGS -> {
            // Three horizontal OxygenRR sliders with OnePlus Red knobs
            val ys = listOf(h * 0.25f, h * 0.50f, h * 0.75f)
            val kx = listOf(w * 0.66f, w * 0.34f, w * 0.62f)
            for (i in 0..2) {
                drawLine(white, Offset(w * 0.14f, ys[i]), Offset(w * 0.86f, ys[i]), strokeWidth = sw, cap = StrokeCap.Round)
                drawCircle(
                    color = if (i == 0 || i == 1) red else white,
                    radius = w * 0.085f,
                    center = Offset(kx[i], ys[i]),
                )
            }
        }

        CustomGlyph.CLOCK -> {
            drawCircle(white.copy(alpha = 0.28f), radius = w * 0.38f, center = Offset(w * 0.50f, h * 0.50f), style = Stroke(sw * 0.7f))
            // Cardinal ticks
            drawLine(white, Offset(w * 0.50f, h * 0.12f), Offset(w * 0.50f, h * 0.22f), sw, StrokeCap.Round)
            drawLine(white, Offset(w * 0.50f, h * 0.78f), Offset(w * 0.50f, h * 0.88f), sw, StrokeCap.Round)
            drawLine(white, Offset(w * 0.12f, h * 0.50f), Offset(w * 0.22f, h * 0.50f), sw, StrokeCap.Round)
            drawLine(white, Offset(w * 0.78f, h * 0.50f), Offset(w * 0.88f, h * 0.50f), sw, StrokeCap.Round)
            // Hour & Red minute hand
            drawLine(white, Offset(w * 0.50f, h * 0.50f), Offset(w * 0.34f, h * 0.36f), sw, StrokeCap.Round)
            drawLine(red, Offset(w * 0.50f, h * 0.50f), Offset(w * 0.72f, h * 0.30f), sw, StrokeCap.Round)
            drawCircle(red, radius = w * 0.055f, center = Offset(w * 0.50f, h * 0.50f))
        }

        CustomGlyph.GALLERY -> {
            drawRoundRect(
                color = white,
                topLeft = Offset(w * 0.14f, h * 0.18f),
                size = Size(w * 0.72f, h * 0.64f),
                cornerRadius = CornerRadius(w * 0.10f),
                style = whiteStroke,
            )
            val mtn = Path().apply {
                moveTo(w * 0.18f, h * 0.78f)
                lineTo(w * 0.42f, h * 0.48f)
                lineTo(w * 0.58f, h * 0.65f)
                lineTo(w * 0.68f, h * 0.55f)
                lineTo(w * 0.82f, h * 0.78f)
            }
            drawPath(mtn, white, style = whiteStroke)
            drawCircle(red, radius = w * 0.075f, center = Offset(w * 0.67f, h * 0.35f))
        }

        CustomGlyph.FILES -> {
            val folder = Path().apply {
                moveTo(w * 0.14f, h * 0.26f)
                lineTo(w * 0.42f, h * 0.26f)
                lineTo(w * 0.50f, h * 0.36f)
                lineTo(w * 0.86f, h * 0.36f)
                lineTo(w * 0.86f, h * 0.80f)
                lineTo(w * 0.14f, h * 0.80f)
                close()
            }
            drawPath(folder, white, style = whiteStroke)
            drawLine(red, Offset(w * 0.18f, h * 0.48f), Offset(w * 0.82f, h * 0.48f), sw, StrokeCap.Round)
        }

        CustomGlyph.BROWSER -> {
            drawCircle(white, radius = w * 0.37f, center = Offset(w * 0.50f, h * 0.50f), style = whiteStroke)
            val needle = Path().apply {
                moveTo(w * 0.66f, h * 0.34f)
                lineTo(w * 0.56f, h * 0.56f)
                lineTo(w * 0.34f, h * 0.66f)
                lineTo(w * 0.44f, h * 0.44f)
                close()
            }
            drawPath(needle, red)
            drawCircle(white, radius = w * 0.045f, center = Offset(w * 0.50f, h * 0.50f))
        }

        CustomGlyph.MUSIC -> {
            val stem = Path().apply {
                moveTo(w * 0.36f, h * 0.72f)
                lineTo(w * 0.36f, h * 0.24f)
                lineTo(w * 0.78f, h * 0.18f)
                lineTo(w * 0.78f, h * 0.66f)
            }
            drawPath(stem, white, style = whiteStroke)
            drawCircle(white, radius = w * 0.10f, center = Offset(w * 0.27f, h * 0.74f), style = whiteStroke)
            drawCircle(red, radius = w * 0.10f, center = Offset(w * 0.69f, h * 0.68f), style = redStroke)
        }

        CustomGlyph.CALCULATOR -> {
            drawRoundRect(
                color = white,
                topLeft = Offset(w * 0.16f, h * 0.14f),
                size = Size(w * 0.68f, h * 0.72f),
                cornerRadius = CornerRadius(w * 0.10f),
                style = whiteStroke,
            )
            // + top-left
            drawLine(white, Offset(w * 0.30f, h * 0.36f), Offset(w * 0.44f, h * 0.36f), sw * 0.85f, StrokeCap.Round)
            drawLine(white, Offset(w * 0.37f, h * 0.29f), Offset(w * 0.37f, h * 0.43f), sw * 0.85f, StrokeCap.Round)
            // - top-right
            drawLine(white, Offset(w * 0.56f, h * 0.36f), Offset(w * 0.70f, h * 0.36f), sw * 0.85f, StrokeCap.Round)
            // = bottom-right in OnePlus Red
            drawLine(red, Offset(w * 0.56f, h * 0.62f), Offset(w * 0.70f, h * 0.62f), sw * 0.9f, StrokeCap.Round)
            drawLine(red, Offset(w * 0.56f, h * 0.71f), Offset(w * 0.70f, h * 0.71f), sw * 0.9f, StrokeCap.Round)
        }

        CustomGlyph.CALENDAR -> {
            drawRoundRect(
                color = white,
                topLeft = Offset(w * 0.14f, h * 0.20f),
                size = Size(w * 0.72f, h * 0.64f),
                cornerRadius = CornerRadius(w * 0.10f),
                style = whiteStroke,
            )
            drawLine(red, Offset(w * 0.18f, h * 0.38f), Offset(w * 0.82f, h * 0.38f), sw, StrokeCap.Round)
            drawLine(white, Offset(w * 0.34f, h * 0.12f), Offset(w * 0.34f, h * 0.25f), sw, StrokeCap.Round)
            drawLine(white, Offset(w * 0.66f, h * 0.12f), Offset(w * 0.66f, h * 0.25f), sw, StrokeCap.Round)
            drawCircle(red, radius = w * 0.065f, center = Offset(w * 0.50f, h * 0.60f))
        }

        CustomGlyph.RECORDER -> {
            drawRoundRect(
                color = white,
                topLeft = Offset(w * 0.36f, h * 0.16f),
                size = Size(w * 0.28f, h * 0.42f),
                cornerRadius = CornerRadius(w * 0.14f),
                style = whiteStroke,
            )
            val arc = Path().apply {
                moveTo(w * 0.24f, h * 0.48f)
                quadraticTo(w * 0.24f, h * 0.72f, w * 0.50f, h * 0.72f)
                quadraticTo(w * 0.76f, h * 0.72f, w * 0.76f, h * 0.48f)
            }
            drawPath(arc, white, style = whiteStroke)
            drawLine(white, Offset(w * 0.50f, h * 0.72f), Offset(w * 0.50f, h * 0.86f), sw, StrokeCap.Round)
            drawCircle(red, radius = w * 0.06f, center = Offset(w * 0.50f, h * 0.34f))
        }

        CustomGlyph.PLAY_STORE -> {
            val tri = Path().apply {
                moveTo(w * 0.22f, h * 0.16f)
                lineTo(w * 0.84f, h * 0.50f)
                lineTo(w * 0.22f, h * 0.84f)
                close()
            }
            drawPath(tri, white, style = whiteStroke)
            drawLine(red, Offset(w * 0.28f, h * 0.24f), Offset(w * 0.60f, h * 0.62f), sw * 0.9f, StrokeCap.Round)
        }

        CustomGlyph.CONTACTS -> {
            drawCircle(white, radius = w * 0.16f, center = Offset(w * 0.50f, h * 0.34f), style = whiteStroke)
            val shoulders = Path().apply {
                moveTo(w * 0.20f, h * 0.82f)
                quadraticTo(w * 0.22f, h * 0.58f, w * 0.50f, h * 0.58f)
                quadraticTo(w * 0.78f, h * 0.58f, w * 0.80f, h * 0.82f)
            }
            drawPath(shoulders, white, style = whiteStroke)
            drawCircle(red, radius = w * 0.06f, center = Offset(w * 0.76f, h * 0.24f))
        }

        CustomGlyph.TERMINAL -> {
            drawRoundRect(
                color = white,
                topLeft = Offset(w * 0.12f, h * 0.20f),
                size = Size(w * 0.76f, h * 0.60f),
                cornerRadius = CornerRadius(w * 0.10f),
                style = whiteStroke,
            )
            val prompt = Path().apply {
                moveTo(w * 0.28f, h * 0.38f)
                lineTo(w * 0.44f, h * 0.50f)
                lineTo(w * 0.28f, h * 0.62f)
            }
            drawPath(prompt, white, style = whiteStroke)
            drawLine(red, Offset(w * 0.52f, h * 0.62f), Offset(w * 0.72f, h * 0.62f), sw, StrokeCap.Round)
        }

        CustomGlyph.WHATSAPP -> {
            // Minimalist geometric speech ring + tail + crisp OnePlus Red indicator
            val bubble = Path().apply {
                moveTo(w * 0.24f, h * 0.74f)
                lineTo(w * 0.16f, h * 0.86f)
                lineTo(w * 0.32f, h * 0.80f)
            }
            drawCircle(
                color = white,
                radius = w * 0.34f,
                center = Offset(w * 0.52f, h * 0.48f),
                style = whiteStroke,
            )
            drawPath(bubble, white, style = whiteStroke)
            // Minimalist handset arc inside bubble
            val handset = Path().apply {
                moveTo(w * 0.40f, h * 0.37f)
                quadraticTo(w * 0.42f, h * 0.58f, w * 0.63f, h * 0.60f)
            }
            drawPath(handset, white, style = whiteStroke)
            drawCircle(red, radius = w * 0.065f, center = Offset(w * 0.76f, h * 0.24f))
        }

        CustomGlyph.GOOGLE -> {
            drawArc(
                color = white,
                startAngle = 35f,
                sweepAngle = 290f,
                useCenter = false,
                topLeft = Offset(w * 0.16f, h * 0.16f),
                size = Size(w * 0.68f, h * 0.68f),
                style = whiteStroke,
            )
            drawLine(red, Offset(w * 0.52f, h * 0.50f), Offset(w * 0.84f, h * 0.50f), sw * 1.05f, StrokeCap.Round)
            drawLine(white, Offset(w * 0.84f, h * 0.50f), Offset(w * 0.84f, h * 0.64f), sw, StrokeCap.Round)
        }

        CustomGlyph.GMAIL -> {
            drawRoundRect(
                color = white,
                topLeft = Offset(w * 0.12f, h * 0.22f),
                size = Size(w * 0.76f, h * 0.56f),
                cornerRadius = CornerRadius(w * 0.10f),
                style = whiteStroke,
            )
            val flap = Path().apply {
                moveTo(w * 0.16f, h * 0.28f)
                lineTo(w * 0.50f, h * 0.55f)
                lineTo(w * 0.84f, h * 0.28f)
            }
            drawPath(flap, red, style = redStroke)
        }

        CustomGlyph.DRIVE -> {
            val leftLeg = Path().apply {
                moveTo(w * 0.50f, h * 0.16f)
                lineTo(w * 0.16f, h * 0.78f)
            }
            val rightLeg = Path().apply {
                moveTo(w * 0.50f, h * 0.16f)
                lineTo(w * 0.84f, h * 0.78f)
            }
            drawPath(leftLeg, white, style = whiteStroke)
            drawPath(rightLeg, white, style = whiteStroke)
            drawLine(white, Offset(w * 0.34f, h * 0.46f), Offset(w * 0.66f, h * 0.46f), sw * 0.9f, StrokeCap.Round)
            drawLine(red, Offset(w * 0.18f, h * 0.78f), Offset(w * 0.82f, h * 0.78f), sw * 1.05f, StrokeCap.Round)
        }

        CustomGlyph.MAPS -> {
            val pin = Path().apply {
                moveTo(w * 0.50f, h * 0.86f)
                quadraticTo(w * 0.18f, h * 0.56f, w * 0.20f, h * 0.38f)
                quadraticTo(w * 0.22f, h * 0.14f, w * 0.50f, h * 0.14f)
                quadraticTo(w * 0.78f, h * 0.14f, w * 0.80f, h * 0.38f)
                quadraticTo(w * 0.82f, h * 0.56f, w * 0.50f, h * 0.86f)
                close()
            }
            drawPath(pin, white, style = whiteStroke)
            drawCircle(red, radius = w * 0.11f, center = Offset(w * 0.50f, h * 0.38f))
        }

        CustomGlyph.YOUTUBE -> {
            drawRoundRect(
                color = white,
                topLeft = Offset(w * 0.10f, h * 0.22f),
                size = Size(w * 0.80f, h * 0.56f),
                cornerRadius = CornerRadius(w * 0.16f),
                style = whiteStroke,
            )
            val play = Path().apply {
                moveTo(w * 0.42f, h * 0.37f)
                lineTo(w * 0.65f, h * 0.50f)
                lineTo(w * 0.42f, h * 0.63f)
                close()
            }
            drawPath(play, red)
        }

        CustomGlyph.FACEBOOK -> {
            val stem = Path().apply {
                moveTo(w * 0.52f, h * 0.84f)
                lineTo(w * 0.52f, h * 0.34f)
                quadraticTo(w * 0.52f, h * 0.18f, w * 0.68f, h * 0.18f)
            }
            drawPath(stem, white, style = whiteStroke)
            drawLine(white, Offset(w * 0.38f, h * 0.48f), Offset(w * 0.68f, h * 0.48f), sw, StrokeCap.Round)
            drawCircle(red, radius = w * 0.06f, center = Offset(w * 0.76f, h * 0.24f))
        }

        CustomGlyph.MESSENGER -> {
            drawCircle(white, radius = w * 0.34f, center = Offset(w * 0.50f, h * 0.47f), style = whiteStroke)
            val tail = Path().apply {
                moveTo(w * 0.28f, h * 0.72f)
                lineTo(w * 0.22f, h * 0.86f)
                lineTo(w * 0.38f, h * 0.78f)
            }
            drawPath(tail, white, style = whiteStroke)
            val bolt = Path().apply {
                moveTo(w * 0.34f, h * 0.54f)
                lineTo(w * 0.47f, h * 0.41f)
                lineTo(w * 0.54f, h * 0.50f)
                lineTo(w * 0.67f, h * 0.38f)
            }
            drawPath(bolt, red, style = redStroke)
        }

        CustomGlyph.INSTAGRAM -> {
            drawRoundRect(
                color = white,
                topLeft = Offset(w * 0.16f, h * 0.16f),
                size = Size(w * 0.68f, h * 0.68f),
                cornerRadius = CornerRadius(w * 0.20f),
                style = whiteStroke,
            )
            drawCircle(white, radius = w * 0.16f, center = Offset(w * 0.50f, h * 0.50f), style = whiteStroke)
            drawCircle(red, radius = w * 0.06f, center = Offset(w * 0.70f, h * 0.30f))
        }

        CustomGlyph.TELEGRAM -> {
            val plane = Path().apply {
                moveTo(w * 0.14f, h * 0.48f)
                lineTo(w * 0.84f, h * 0.20f)
                lineTo(w * 0.68f, h * 0.82f)
                lineTo(w * 0.46f, h * 0.60f)
                close()
            }
            drawPath(plane, white, style = whiteStroke)
            drawLine(red, Offset(w * 0.46f, h * 0.60f), Offset(w * 0.82f, h * 0.22f), sw * 0.9f, StrokeCap.Round)
        }

        CustomGlyph.SPOTIFY -> {
            drawCircle(white, radius = w * 0.36f, center = Offset(w * 0.50f, h * 0.50f), style = whiteStroke)
            val w1 = Path().apply {
                moveTo(w * 0.30f, h * 0.40f)
                quadraticTo(w * 0.50f, h * 0.32f, w * 0.70f, h * 0.42f)
            }
            val w2 = Path().apply {
                moveTo(w * 0.34f, h * 0.52f)
                quadraticTo(w * 0.50f, h * 0.46f, w * 0.66f, h * 0.54f)
            }
            val w3 = Path().apply {
                moveTo(w * 0.38f, h * 0.64f)
                quadraticTo(w * 0.50f, h * 0.59f, w * 0.62f, h * 0.65f)
            }
            drawPath(w1, red, style = redStroke)
            drawPath(w2, white, style = whiteStroke)
            drawPath(w3, white, style = whiteStroke)
        }

        CustomGlyph.X_SOCIAL -> {
            drawLine(white, Offset(w * 0.22f, h * 0.20f), Offset(w * 0.78f, h * 0.80f), sw * 1.1f, StrokeCap.Round)
            drawLine(red, Offset(w * 0.78f, h * 0.20f), Offset(w * 0.22f, h * 0.80f), sw * 1.1f, StrokeCap.Round)
        }

        CustomGlyph.SHOPPING -> {
            drawRoundRect(
                color = white,
                topLeft = Offset(w * 0.20f, h * 0.34f),
                size = Size(w * 0.60f, h * 0.50f),
                cornerRadius = CornerRadius(w * 0.08f),
                style = whiteStroke,
            )
            val handle = Path().apply {
                moveTo(w * 0.36f, h * 0.34f)
                quadraticTo(w * 0.36f, h * 0.16f, w * 0.50f, h * 0.16f)
                quadraticTo(w * 0.64f, h * 0.16f, w * 0.64f, h * 0.34f)
            }
            drawPath(handle, red, style = redStroke)
        }
    }
}
