package com.theveloper.pixelplay.presentation.components.subcomps

import android.graphics.Bitmap
import android.graphics.Paint
import android.graphics.Typeface
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import android.util.TypedValue
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceModifier
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.LocalContext
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.size
import androidx.glance.text.FontWeight
import androidx.glance.text.TextAlign
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider

/**
 * Un Composable de Glance que ajusta automáticamente el tamaño de la fuente del texto
 * para llenar las dimensiones especificadas.
 *
 * NOTA: A diferencia de Jetpack Compose, Glance requiere que se especifiquen explícitamente
 * el ancho y el alto (`width` y `height`) para que el cálculo funcione.
 *
 * @param text El texto a mostrar.
 * @param modifier El GlanceModifier a aplicar al contenedor.
 * @param style El estilo base del texto. El tamaño de la fuente se sobrescribirá, pero se respetarán
 * propiedades como fontWeight.
 * @param color El color del texto.
 * @param width El ancho exacto del área disponible para el texto.
 * @param height La altura exacta del área disponible para el texto.
 * @param textAlign La alineación del texto.
 * @param minFontSize El tamaño de fuente más pequeño permitido.
 * @param maxFontSize El tamaño de fuente más grande permitido.
 */
@Composable
fun AutoSizingTextGlance(
    text: String,
    modifier: GlanceModifier = GlanceModifier,
    style: TextStyle,
    color: ColorProvider,
    width: Dp,
    height: Dp,
    textAlign: TextAlign = TextAlign.Start,
    minFontSize: TextUnit = 8.sp,
    maxFontSize: TextUnit = 100.sp
) {
    val context = LocalContext.current
    val textColor = color.getColor(context).toArgb()
    val displayMetrics = context.resources.displayMetrics
    val density = displayMetrics.density
    val fontScale = context.resources.configuration.fontScale

    // Convert Dp dimensions to Pixels
    val widthPx = (width.value * density).toInt()
    val heightPx = (height.value * density).toInt()
    val safeWidthPx = widthPx.coerceAtLeast(1)
    val safeHeightPx = heightPx.coerceAtLeast(1)

    // Cache rendered bitmap across recompositions and honor fontScale for sp sizing.
    val bitmap = remember(
        text,
        textColor,
        style.fontWeight,
        safeWidthPx,
        safeHeightPx,
        textAlign,
        minFontSize,
        maxFontSize,
        density,
        fontScale
    ) {
        val result = Bitmap.createBitmap(safeWidthPx, safeHeightPx, Bitmap.Config.ARGB_8888)
        val canvas = android.graphics.Canvas(result)

        val textPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            this.color = textColor
            this.typeface = when (style.fontWeight) {
                FontWeight.Bold -> Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                FontWeight.Medium -> Typeface.create("sans-serif-medium", Typeface.NORMAL)
                else -> Typeface.DEFAULT
            }
        }

        val alignment = when (textAlign) {
            TextAlign.Center -> Layout.Alignment.ALIGN_CENTER
            TextAlign.End -> Layout.Alignment.ALIGN_OPPOSITE
            else -> Layout.Alignment.ALIGN_NORMAL
        }

        var lowerBound = minFontSize.value
        var upperBound = maxFontSize.value
        var bestSize = lowerBound

        if (widthPx > 0 && heightPx > 0) {
            while (lowerBound <= upperBound) {
                val mid = (lowerBound + upperBound) / 2
                if (mid <= 0) break

                textPaint.textSize = TypedValue.applyDimension(
                    TypedValue.COMPLEX_UNIT_SP,
                    mid,
                    displayMetrics
                )

                val staticLayout = StaticLayout.Builder.obtain(text, 0, text.length, textPaint, safeWidthPx)
                    .setAlignment(alignment)
                    .setLineSpacing(0f, 1f)
                    .setIncludePad(false)
                    .build()

                if (staticLayout.height <= safeHeightPx) {
                    bestSize = mid
                    lowerBound = mid + 0.1f
                } else {
                    upperBound = mid - 0.1f
                }
            }
        }

        textPaint.textSize = TypedValue.applyDimension(
            TypedValue.COMPLEX_UNIT_SP,
            bestSize,
            displayMetrics
        )
        val finalLayout = StaticLayout.Builder.obtain(text, 0, text.length, textPaint, safeWidthPx)
            .setAlignment(alignment)
            .setLineSpacing(0f, 1f)
            .setIncludePad(false)
            .build()

        finalLayout.draw(canvas)
        result
    }

    // Mostrar el bitmap renderizado en un Composable Image
    Box(
        modifier = modifier.size(width, height),
        contentAlignment = Alignment.CenterStart
    ) {
        Image(
            provider = ImageProvider(bitmap),
            contentDescription = text, // Usar el texto como descripción de contenido
            modifier = GlanceModifier
                .fillMaxSize()
                //.size(width, height)
        )
    }
}