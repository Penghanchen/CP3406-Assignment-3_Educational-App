package au.edu.jcu.weatherfolio.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

internal val CoverInk = Color(0xFF153F48)
internal val CoverPaper = Color(0xFFFBF7E9)
internal val CoverAccent = Color(0xFFFFD29B)

@Composable
internal fun FolioMark() {
    Canvas(Modifier.size(43.dp)) {
        val unit = size.minDimension / 43f
        withTransform({ scale(unit, unit, Offset.Zero) }) {
            drawRoundRect(CoverInk, size = Size(43f, 43f),
                cornerRadius = androidx.compose.ui.geometry.CornerRadius(12f))
            drawCircle(CoverAccent, 4.3f, Offset(29f, 12f))
            listOf(0f, 5f).forEach { dy ->
                val ridge = Path().apply {
                    moveTo(7f, 28f + dy)
                    quadraticTo(12f, 27f + dy, 17f, 19f + dy)
                    quadraticTo(20f, 15f + dy, 25f, 21f + dy)
                    quadraticTo(29f, 24f + dy, 36f, 19f + dy)
                }
                drawPath(ridge, CoverPaper, style = Stroke(1.6f, cap = StrokeCap.Round))
            }
        }
    }
}

/** Original vector landscape. All information needed for the lesson appears in the text. */
@Composable
internal fun FieldLandscape(modifier: Modifier = Modifier) {
    Canvas(modifier) {
        // Keep the sun circular on every aspect ratio; extend the scene at the sides.
        val u = size.height / 107f
        val horizonWidth = size.width / u
        withTransform({ scale(u, u, Offset.Zero) }) {
            val w = horizonWidth
            drawRect(Color(0xFFC7DFDA), size = Size(w, 107f))
            val sun = Offset(w * .73f, 36f)
            val fineInk = Color(0xFF456C68)
            repeat(36) { i ->
                val angle = i * (2.0 * PI / 36.0)
                val dx = cos(angle).toFloat()
                val dy = sin(angle).toFloat()
                val end = if (i % 3 == 0) 34f else 30f
                drawLine(fineInk.copy(alpha = .57f), Offset(sun.x + 21f * dx, sun.y + 21f * dy),
                    Offset(sun.x + end * dx, sun.y + end * dy), .55f)
            }
            drawCircle(Color(0xFFF3C383), 17.5f, sun)
            drawCircle(fineInk, 17.5f, sun, style = Stroke(.8f))

            // Fine atmospheric bands above the first ridge evoke a printed weather atlas.
            repeat(5) { i ->
                val b = i * 3.7f
                val wind = Path().apply {
                    moveTo(-10f, 31f + b)
                    cubicTo(w * .14f, 11f + b, w * .22f, 43f + b, w * .40f, 25f + b)
                }
                drawPath(wind, fineInk.copy(alpha = .32f), style = Stroke(.65f))
            }

            val distant = Path().apply {
                moveTo(-5f, 67f)
                lineTo(w * .13f, 54f); lineTo(w * .21f, 57f); lineTo(w * .33f, 39f)
                lineTo(w * .38f, 47f); lineTo(w * .49f, 31f); lineTo(w * .60f, 58f)
                lineTo(w * .68f, 42f); lineTo(w * .75f, 55f); lineTo(w * .89f, 39f)
                lineTo(w + 5f, 47f); lineTo(w + 5f, 110f); lineTo(-5f, 110f); close()
            }
            drawPath(distant, Color(0xFF93B9AB))
            clipPath(distant) {
                repeat((w / 6).toInt() + 30) { i ->
                    val x = i * 6f - 65f
                    drawLine(Color(0xFF527D75).copy(alpha = .44f), Offset(x, 96f),
                        Offset(x + 24f, 23f), .55f)
                }
            }
            val middle = Path().apply {
                moveTo(-5f, 68f); cubicTo(w * .11f, 54f, w * .17f, 70f, w * .26f, 65f)
                cubicTo(w * .38f, 55f, w * .46f, 92f, w * .58f, 65f)
                cubicTo(w * .72f, 37f, w * .85f, 80f, w + 5f, 48f)
                lineTo(w + 5f, 110f); lineTo(-5f, 110f); close()
            }
            drawPath(middle, Color(0xFF548981))
            clipPath(middle) {
                repeat(10) { i ->
                    val b = i * 4f
                    val contour = Path().apply {
                        moveTo(-4f, 71f + b)
                        cubicTo(w * .16f, 45f + b, w * .37f, 92f + b, w * .50f, 79f + b)
                        cubicTo(w * .71f, 40f + b, w * .81f, 83f + b, w + 4f, 55f + b)
                    }
                    drawPath(contour, Color(0xFFB9D1B9).copy(alpha = .57f), style = Stroke(.7f))
                }
            }
            val near = Path().apply {
                moveTo(-5f, 68f); cubicTo(w * .18f, 72f, w * .30f, 106f, w * .46f, 95f)
                cubicTo(w * .68f, 77f, w * .77f, 85f, w + 5f, 66f)
                lineTo(w + 5f, 110f); lineTo(-5f, 110f); close()
            }
            drawPath(near, CoverInk)
            clipPath(near) {
                repeat(5) { i ->
                    val b = 4f * i
                    val contour = Path().apply {
                        moveTo(-5f, 76f + b)
                        cubicTo(w * .19f, 78f + b, w * .30f, 112f + b, w * .49f, 100f + b)
                        cubicTo(w * .66f, 85f + b, w * .86f, 88f + b, w + 4f, 71f + b)
                    }
                    drawPath(contour, Color(0xFF73A39A).copy(alpha = .54f), style = Stroke(.7f))
                }
            }
        }
    }
}
