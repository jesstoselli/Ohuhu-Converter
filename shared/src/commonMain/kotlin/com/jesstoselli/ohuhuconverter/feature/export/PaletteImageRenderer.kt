package com.jesstoselli.ohuhuconverter.feature.export

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.sp
import ohuhuconverter.shared.generated.resources.Res
import ohuhuconverter.shared.generated.resources.bricolage_grotesque
import ohuhuconverter.shared.generated.resources.jetbrains_mono
import ohuhuconverter.shared.generated.resources.ohuhu_logo
import ohuhuconverter.shared.generated.resources.source_sans_3
import org.jetbrains.compose.resources.Font
import org.jetbrains.compose.resources.imageResource

private val WarmIvory = Color(0xFFFFFBF3)
private val SoftBeige = Color(0xFFF1E8D8)
private val Graphite = Color(0xFF292622)
private val MutedInk = Color(0xFF6C655B)
private val OhuhuGreen = Color(0xFF00AE8C)

fun interface PaletteBitmapRenderer {
    fun render(content: PaletteExportContent): PaletteRenderedImage
}

interface PaletteRenderedImage {
    val width: Int
    val height: Int
}

internal class ComposePaletteRenderedImage(val bitmap: ImageBitmap) : PaletteRenderedImage {
    override val width: Int = bitmap.width
    override val height: Int = bitmap.height
}

internal fun PaletteRenderedImage.requireImageBitmap(): ImageBitmap =
    (this as? ComposePaletteRenderedImage)?.bitmap
        ?: error("Unsupported palette image implementation")

internal enum class PaletteTextRole { Title, Code, Body, Disclaimer }

internal fun interface PaletteTextPainter {
    fun draw(
        scope: DrawScope,
        text: String,
        role: PaletteTextRole,
        topLeft: Offset,
        maximumWidth: Float,
    )
}

internal class PaletteImageRenderer(
    private val logo: ImageBitmap,
    private val textPainter: PaletteTextPainter,
) : PaletteBitmapRenderer {
    override fun render(content: PaletteExportContent): PaletteRenderedImage {
        val bitmap = ImageBitmap(PaletteImageLayout.width, PaletteImageLayout.height)
        CanvasDrawScope().draw(
            density = Density(1f),
            layoutDirection = LayoutDirection.Ltr,
            canvas = Canvas(bitmap),
            size = Size(PaletteImageLayout.width.toFloat(), PaletteImageLayout.height.toFloat()),
        ) {
            drawRect(WarmIvory)
            drawImage(logo, dstOffset = IntOffset(72, 64), dstSize = IntSize(112, 112))
            textPainter.draw(this, content.title, PaletteTextRole.Title, Offset(220f, 76f), 760f)
            drawRect(OhuhuGreen, Offset(220f, 158f), Size(200f, 8f))
            drawColorStrip(content.colors)
            drawMarkerGrid(content.colors)
            textPainter.draw(
                this,
                content.disclaimer,
                PaletteTextRole.Disclaimer,
                Offset(72f, 1250f),
                936f,
            )
        }
        return ComposePaletteRenderedImage(bitmap)
    }

    private fun DrawScope.drawColorStrip(colors: List<PaletteExportColor>) {
        colors.forEachIndexed { index, color ->
            val bounds = PaletteImageLayout.stripBounds(colors.size, index)
            drawRect(
                color = parseHex(color.hex),
                topLeft = bounds.topLeft,
                size = bounds.size,
            )
        }
    }

    private fun DrawScope.drawMarkerGrid(colors: List<PaletteExportColor>) {
        colors.forEachIndexed { index, color ->
            val (left, top) = PaletteImageLayout.markerTopLeft(index)
            drawRoundRect(
                color = SoftBeige,
                topLeft = Offset(left, top),
                size = Size(450f, 124f),
                cornerRadius = CornerRadius(24f),
            )
            drawRoundRect(
                color = parseHex(color.hex),
                topLeft = Offset(left + 18f, top + 20f),
                size = Size(42f, 84f),
                cornerRadius = CornerRadius(8f),
            )
            textPainter.draw(
                this,
                color.code,
                PaletteTextRole.Code,
                Offset(left + 80f, top + 18f),
                340f,
            )
            textPainter.draw(
                this,
                color.name,
                PaletteTextRole.Body,
                Offset(left + 80f, top + 67f),
                340f,
            )
        }
    }

    private fun parseHex(value: String): Color {
        val clean = value.removePrefix("#")
        require(clean.length == 6)
        return Color(
            red = clean.substring(0, 2).toInt(16),
            green = clean.substring(2, 4).toInt(16),
            blue = clean.substring(4, 6).toInt(16),
        )
    }
}

@Composable
fun rememberPaletteImageRenderer(): PaletteBitmapRenderer {
    val logo = imageResource(Res.drawable.ohuhu_logo)
    val textMeasurer = rememberTextMeasurer(cacheSize = 32)
    val display = FontFamily(Font(Res.font.bricolage_grotesque))
    val body = FontFamily(Font(Res.font.source_sans_3))
    val code = FontFamily(Font(Res.font.jetbrains_mono))
    val painter = remember(textMeasurer, display, body, code) {
        PaletteTextPainter { scope, text, role, topLeft, maximumWidth ->
            val style = when (role) {
                PaletteTextRole.Title -> TextStyle(Graphite, 58.sp, fontFamily = display)
                PaletteTextRole.Code -> TextStyle(Graphite, 36.sp, fontFamily = code)
                PaletteTextRole.Body -> TextStyle(MutedInk, 28.sp, fontFamily = body)
                PaletteTextRole.Disclaimer -> TextStyle(MutedInk, 28.sp, fontFamily = body)
            }
            scope.drawText(
                textMeasurer = textMeasurer,
                text = text,
                topLeft = topLeft,
                style = style,
                overflow = TextOverflow.Ellipsis,
                softWrap = false,
                maxLines = 1,
                size = Size(maximumWidth, 80f),
            )
        }
    }
    return remember(logo, painter) { PaletteImageRenderer(logo, painter) }
}
