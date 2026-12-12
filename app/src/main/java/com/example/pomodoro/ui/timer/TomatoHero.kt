package com.example.pomodoro.ui.timer

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.ClipOp
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.sp
import com.example.pomodoro.R
import com.example.pomodoro.timer.Phase
import com.example.pomodoro.timer.TimerState
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

// Çizim 380 birimlik bir karede yapılır ve ekrana ölçeklenir
private const val VIEW = 380f
private const val C = VIEW / 2f
private const val LOCULES = 8

// Bir fazın domates renkleri
@Immutable
data class TomatoPalette(
    val whole: List<Color>,
    val skin: List<Color>,
    val wall: List<Color>,
    val gel: List<Color>,
    val cavity: Color,
    val dry: Color,
)

private fun c(hex: Long) = Color(hex)

private val FocusPalette = TomatoPalette(
    whole = listOf(c(0xFFFF8A6A), c(0xFFE6361F), c(0xFFB8190D), c(0xFF7E0F07)),
    skin = listOf(c(0xFFC4200F), c(0xFF7A0C05)),
    wall = listOf(c(0xFFF8DDD1), c(0xFFF4C3B1), c(0xFFEC9A83), c(0xFFDE4B32), c(0xFFC8341F)),
    gel = listOf(c(0xFFFF6F52), c(0xFFE0331D), c(0xFFB81C0D)),
    cavity = c(0xFFA81F12),
    dry = c(0xFFF6D9CD),
)

private val ShortBreakPalette = TomatoPalette(
    whole = listOf(c(0xFFC9EE9A), c(0xFF7FBF4A), c(0xFF4F8F2A), c(0xFF2F5E17)),
    skin = listOf(c(0xFF5A9A2C), c(0xFF2F5E17)),
    wall = listOf(c(0xFFEAF3D6), c(0xFFD8EBBB), c(0xFFBCDF95), c(0xFF8CC95C), c(0xFF6FAE43)),
    gel = listOf(c(0xFFB9E57A), c(0xFF6FB532), c(0xFF4A8C1C)),
    cavity = c(0xFF356D18),
    dry = c(0xFFE6F1D3),
)

private val LongBreakPalette = TomatoPalette(
    whole = listOf(c(0xFFFFE58A), c(0xFFF6BF1F), c(0xFFD8930A), c(0xFFA86A04)),
    skin = listOf(c(0xFFE09E10), c(0xFFA86A04)),
    wall = listOf(c(0xFFFFF8E6), c(0xFFFFEFC4), c(0xFFFBD977), c(0xFFF3B52A), c(0xFFE6A015)),
    gel = listOf(c(0xFFFFD85A), c(0xFFF2A90C), c(0xFFCF8500)),
    cavity = c(0xFF9A5F03),
    dry = c(0xFFF7E9C6),
)

fun Phase.tomatoPalette(): TomatoPalette = when (this) {
    Phase.FOCUS -> FocusPalette
    Phase.SHORT_BREAK -> ShortBreakPalette
    Phase.LONG_BREAK -> LongBreakPalette
}

// Merkezden yukarı bakan açıya göre nokta, açı saat yönünde artar
private fun polar(r: Float, deg: Float): Offset {
    val t = Math.toRadians(deg.toDouble())
    return Offset((r * sin(t)).toFloat(), (-r * cos(t)).toFloat())
}

private fun Path.cubic(a: Offset, b: Offset, d: Offset) = cubicTo(a.x, a.y, b.x, b.y, d.x, d.y)
private fun Path.quad(a: Offset, b: Offset) = quadraticTo(a.x, a.y, b.x, b.y)

private class Seed(val x: Float, val y: Float, val tilt: Float, val scale: Float, val angle: Float)

private class Locule(val angle: Float, val sx: Float, val sy: Float)

// Domatesin hiç değişmeyen şekilleri bir kez hazırlanır
private class TomatoShapes {
    private var rnd = 7L
    private fun rand(): Float {
        rnd = (rnd * 16807L) % 2147483647L
        return rnd / 2147483647f
    }

    val locule = Path().apply {
        val start = polar(42f, -8f)
        moveTo(start.x, start.y)
        cubic(polar(66f, -19f), polar(98f, -21f), polar(116f, -16f))
        quad(polar(125f, 0f), polar(116f, 16f))
        cubic(polar(98f, 21f), polar(66f, 19f), polar(42f, 8f))
        quad(polar(36f, 0f), polar(42f, -8f))
        close()
    }

    val seed = Path().apply {
        moveTo(0f, -6.2f)
        cubicTo(3.6f, -6.2f, 4.4f, -1f, 2.6f, 2.8f)
        cubicTo(1.6f, 5f, 0.8f, 6.4f, 0f, 6.6f)
        cubicTo(-0.8f, 6.4f, -1.6f, 5f, -2.6f, 2.8f)
        cubicTo(-4.4f, -1f, -3.6f, -6.2f, 0f, -6.2f)
        close()
    }

    val sepal = Path().apply {
        moveTo(0f, 0f)
        cubicTo(8f, -10f, 10f, -34f, 2f, -58f)
        cubicTo(-1f, -62f, -3f, -62f, -5f, -58f)
        cubicTo(-12f, -34f, -9f, -10f, 0f, 0f)
        close()
    }

    // Hafif dilimli bütün domates gövdesi
    val body = Path().apply {
        for (i in 0..120) {
            val t = i / 120.0 * Math.PI * 2
            val r = 148 + 1.6 * cos(6 * t) + 1.2 * sin(3 * t + 1)
            val x = (C + r * cos(t)).toFloat()
            val y = (C + r * sin(t)).toFloat()
            if (i == 0) moveTo(x, y) else lineTo(x, y)
        }
        close()
    }

    val ribs = (0 until 6).map { k ->
        val a = k * Math.PI / 3
        Path().apply {
            moveTo((C + 30 * cos(a)).toFloat(), (C + 30 * sin(a)).toFloat())
            quadraticTo(
                (C + 95 * cos(a + .25)).toFloat(), (C + 95 * sin(a + .25)).toFloat(),
                (C + 140 * cos(a)).toFloat(), (C + 140 * sin(a)).toFloat(),
            )
        }
    }

    val fibers: List<Pair<Offset, Offset>> = (0 until 90).map { i ->
        val a = i * 4 * Math.PI / 180
        val r1 = 36 + rand() * 20
        val r2 = 120 + rand() * 20
        Offset((C + r1 * cos(a)).toFloat(), (C + r1 * sin(a)).toFloat()) to
            Offset((C + r2 * cos(a)).toFloat(), (C + r2 * sin(a)).toFloat())
    }

    val locules = mutableListOf<Locule>()
    val seeds = mutableListOf<Seed>()

    init {
        for (k in 0 until LOCULES) {
            val a = k * 360f / LOCULES + 22.5f
            val sx = 1 + (rand() - .5f) * .14f
            val sy = 1 + (rand() - .5f) * .08f
            locules += Locule(a, sx, sy)
            // Çekirdekler odacık duvarlarına yakın iki sıra halinde dizilir
            val spots = mutableListOf<Offset>()
            listOf(50f, 61f, 72f, 83f, 94f, 104f).forEachIndexed { i, r ->
                val off = 7 + i * 1.4f
                listOf(-off, off).forEach { d -> spots += polar(r, d) }
            }
            spots += Offset(0f, -66f)
            spots += Offset(0f, -88f)
            val rad = Math.toRadians(a.toDouble())
            for (s in spots) {
                if (rand() < .15f) continue
                val jx = s.x * sx + (rand() - .5f) * 3
                val jy = s.y * sy + (rand() - .5f) * 3
                val x = (C + jx * cos(rad) - jy * sin(rad)).toFloat()
                val y = (C + jx * sin(rad) + jy * cos(rad)).toFloat()
                val tilt = a + Math.toDegrees(kotlin.math.atan2(s.x, -s.y).toDouble()).toFloat() * .6f + (rand() - .5f) * 30
                val scale = .7f + rand() * .3f
                var ang = Math.toDegrees(kotlin.math.atan2((y - C).toDouble(), (x - C).toDouble())).toFloat() + 90
                if (ang < 0) ang += 360
                seeds += Seed(x, y, tilt, scale, ang)
            }
        }
    }
}

// Kesilmemiş domates ya da kesik yüzü ilerleme halkası ve yüzde ile birlikte çizer
@Composable
fun TomatoHero(
    state: TimerState,
    modifier: Modifier = Modifier,
    cut: Boolean = state.inSession,
    cutAnim: () -> Float = { 1f },
) {
    val shapes = remember { TomatoShapes() }
    val measurer = rememberTextMeasurer()
    val palette = state.phase.tomatoPalette()
    val ring = state.phase.color()
    val percent = (state.progress * 100).roundToInt().coerceIn(0, 100)
    val percentText = stringResource(R.string.percent_format, percent)
    val description = stringResource(R.string.tomato_progress, percent)

    Canvas(modifier.semantics { contentDescription = description }) {
        val s = size.minDimension / VIEW
        val left = (size.width - VIEW * s) / 2
        val top = (size.height - VIEW * s) / 2
        withTransform({
            translate(left, top)
            scale(s, s, pivot = Offset.Zero)
        }) {
            val anim = cutAnim()
            when {
                cut && anim < 1f -> drawCutAnimation(shapes, palette, anim)
                cut -> {
                    drawCutFace(shapes, palette, state.progress)
                    drawProgressRing(state.progress, ring)
                }
                else -> {
                    drawOval(Color.Black.copy(alpha = .12f), topLeft = Offset(C - 120, C + 140), size = Size(240f, 34f))
                    drawWhole(shapes, palette)
                }
            }
        }
        if (cut && cutAnim() >= 1f) {
            val layout = measurer.measure(
                percentText,
                TextStyle(color = Color.White, fontSize = (30 * s / (density * fontScale)).sp, fontWeight = FontWeight.ExtraBold),
            )
            val pill = Size(layout.size.width + 28 * s, layout.size.height + 10 * s)
            val pillTopLeft = Offset(center.x - pill.width / 2, center.y - pill.height / 2)
            drawRoundRect(ring.copy(alpha = .92f), pillTopLeft, pill, androidx.compose.ui.geometry.CornerRadius(pill.height / 2))
            drawText(layout, topLeft = Offset(center.x - layout.size.width / 2f, center.y - layout.size.height / 2f))
        }
    }
}

private fun DrawScope.drawWhole(shapes: TomatoShapes, p: TomatoPalette) {
    drawPath(
        shapes.body,
        Brush.radialGradient(
            0f to p.whole[0], .55f to p.whole[1], .9f to p.whole[2], 1f to p.whole[3],
            center = Offset(C - 48, C - 61), radius = 200f,
        ),
    )
    shapes.ribs.forEach { drawPath(it, p.skin[1].copy(alpha = .14f), style = Stroke(10f, cap = StrokeCap.Round)) }
    // Kabuktaki parlama
    rotate(-35f, pivot = Offset(132f, 124f)) {
        drawOval(Color.White.copy(alpha = .28f), topLeft = Offset(132f - 56, 124f - 30), size = Size(112f, 60f))
    }
    rotate(-38f, pivot = Offset(118f, 116f)) {
        drawOval(Color.White.copy(alpha = .7f), topLeft = Offset(118f - 15, 116f - 7), size = Size(30f, 14f))
    }
    drawCircle(Color(0xFF3A1A0A).copy(alpha = .14f), radius = 30f, center = Offset(C, C))
    val sepalBrush = Brush.radialGradient(listOf(Color(0xFF7FB24A), Color(0xFF2F6B1E)), center = Offset.Zero, radius = 60f)
    for (k in 0 until 6) {
        withTransform({
            translate(C, C)
            rotate(k * 60f + 15f, pivot = Offset.Zero)
            scale(1.05f, .9f + (k % 3) * .08f, pivot = Offset.Zero)
        }) { drawPath(shapes.sepal, sepalBrush) }
    }
    drawCircle(Color(0xFF4F7D2A), radius = 9f, center = Offset(C, C))
    drawCircle(Color(0xFF8CC05A), radius = 4f, center = Offset(C - 2, C - 2))
}

private fun DrawScope.drawCutFace(shapes: TomatoShapes, p: TomatoPalette, progress: Float) {
    val center = Offset(C, C)
    drawCircle(Color(0xFF3A0A02).copy(alpha = .25f), radius = 152f, center = center + Offset(0f, 3f))
    drawCircle(Brush.radialGradient(.9f to p.skin[0], 1f to p.skin[1], center = center, radius = 150f), 150f, center)
    drawCircle(
        Brush.radialGradient(
            0f to p.wall[0], .2f to p.wall[1], .55f to p.wall[2], .82f to p.wall[3], 1f to p.wall[4],
            center = center, radius = 144f,
        ),
        144f, center,
    )
    shapes.fibers.forEach { (a, b) -> drawLine(Color.White.copy(alpha = .12f), a, b, strokeWidth = 1.2f) }

    val gelBrush = Brush.radialGradient(
        0f to p.gel[0], .7f to p.gel[1], 1f to p.gel[2],
        center = Offset(0f, -58f), radius = 67f,
    )
    shapes.locules.forEach { l ->
        inLocule(l) {
            drawPath(shapes.locule, p.cavity)
            drawPath(shapes.locule, gelBrush, alpha = .95f)
        }
    }
    // Odacıkları ayıran açık renkli ince duvarlar
    for (k in 0 until LOCULES) {
        val a = polar(38f, k * 360f / LOCULES)
        val b = polar(128f, k * 360f / LOCULES)
        drawLine(lerpWall(p), center + a, center + b, strokeWidth = 3f, cap = StrokeCap.Round)
    }

    // Geçen sürenin dilimi kurumuş gibi soluk görünür
    val sweep = 360f * progress.coerceIn(0f, 1f)
    if (sweep > 0f) {
        val wedge = Path().apply {
            if (sweep >= 359.9f) {
                addRect(Rect(0f, 0f, VIEW, VIEW))
            } else {
                moveTo(C, C)
                lineTo(C, C - 175)
                arcTo(Rect(center, 175f), -90f, sweep, false)
                close()
            }
        }
        clipPath(wedge) {
            shapes.locules.forEach { l -> inLocule(l) { drawPath(shapes.locule, p.dry) } }
        }
    }

    // Islak parlama
    drawArc(
        Color.White.copy(alpha = .4f), startAngle = 200f, sweepAngle = 52f, useCenter = false,
        topLeft = Offset(C - 122, C - 122), size = Size(244f, 244f), style = Stroke(5f, cap = StrokeCap.Round),
    )

    // Geçen dilimdeki çekirdekler düşmüş sayılır ve çizilmez
    val seedBrush = Brush.radialGradient(
        0f to Color(0xFFFFF1C4), .55f to Color(0xFFE8BE55), 1f to Color(0xFFB8862A),
        center = Offset(-1f, -2f), radius = 8f,
    )
    shapes.seeds.forEach { seed ->
        if (seed.angle < sweep) return@forEach
        withTransform({
            translate(seed.x, seed.y)
            rotate(seed.tilt, pivot = Offset.Zero)
            scale(seed.scale, seed.scale, pivot = Offset.Zero)
        }) {
            drawPath(shapes.seed, seedBrush)
            drawPath(shapes.seed, Color(0xFF7A5512), style = Stroke(.9f))
        }
    }

    // İlerlemenin geldiği yeri gösteren ince çizgi
    if (sweep in 0.1f..359.9f) {
        drawLine(Color.White.copy(alpha = .6f), center, center + polar(146f, sweep), strokeWidth = 2.5f, cap = StrokeCap.Round)
    }
    drawCircle(Color(0xFF7A0C05).copy(alpha = .45f), radius = 148f, center = center, style = Stroke(2f))
}

// Odacığın kendi dönüşü ve ölçeği içinde çizer
private inline fun DrawScope.inLocule(l: Locule, crossinline block: DrawScope.() -> Unit) {
    withTransform({
        translate(C, C)
        rotate(l.angle, pivot = Offset.Zero)
        scale(l.sx, l.sy, pivot = Offset.Zero)
    }) { block() }
}

private fun lerpWall(p: TomatoPalette): Color = p.wall[1].copy(alpha = .55f)

// Kesik yüzün etrafında faz renginde dolan kalın halka ve ucundaki nokta
private fun DrawScope.drawProgressRing(progress: Float, color: Color) {
    val r = 172f
    val topLeft = Offset(C - r, C - r)
    val box = Size(r * 2, r * 2)
    drawArc(color.copy(alpha = .18f), 0f, 360f, false, topLeft, box, style = Stroke(10f))
    val sweep = 360f * progress.coerceIn(0f, 1f)
    if (sweep <= 0f) return
    drawArc(color, -90f, sweep, false, topLeft, box, style = Stroke(10f, cap = StrokeCap.Round))
    val end = Offset(C, C) + polar(r, sweep)
    drawCircle(Color.White, radius = 8f, center = end)
    drawCircle(color, radius = 8f, center = end, style = Stroke(3.5f))
}

// Şef bıçağı: düz sırt, sivri uç, uca doğru kıvrılan keskin ağız ve perçinli tahta sap
private class KnifeShapes {
    val blade = Path().apply {
        moveTo(6f, 44f)
        cubicTo(40f, 38f, 100f, 34f, 160f, 33f)
        lineTo(352f, 33f)
        lineTo(352f, 86f)
        lineTo(330f, 86f)
        cubicTo(250f, 86f, 150f, 82f, 90f, 72f)
        cubicTo(50f, 64f, 22f, 54f, 6f, 44f)
        close()
    }
    val edgeShine = Path().apply {
        moveTo(14f, 47f)
        cubicTo(60f, 62f, 160f, 78f, 340f, 80f)
    }
    val handle = Path().apply {
        moveTo(363f, 36f)
        cubicTo(400f, 31f, 470f, 31f, 506f, 38f)
        cubicTo(517f, 44f, 517f, 70f, 506f, 77f)
        cubicTo(470f, 83f, 400f, 83f, 363f, 80f)
        close()
    }
}

private val knifeShapes = KnifeShapes()
private val steel = Brush.verticalGradient(listOf(Color(0xFFF6F8FA), Color(0xFFC5CCD2), Color(0xFF7F8890)), startY = 33f, endY = 86f)
private val wood = Brush.verticalGradient(listOf(Color(0xFF6A4329), Color(0xFF4A2C19), Color(0xFF26160C)), startY = 31f, endY = 83f)

private fun DrawScope.drawKnife() {
    val k = knifeShapes
    drawPath(k.blade, steel)
    drawPath(k.blade, Color(0xFF6F7880), style = Stroke(1f))
    drawPath(k.edgeShine, Color.White.copy(alpha = .75f), style = Stroke(1.6f))
    drawRoundRect(Color(0xFF8E979E), topLeft = Offset(350f, 30f), size = Size(15f, 58f), cornerRadius = androidx.compose.ui.geometry.CornerRadius(4f))
    drawPath(k.handle, wood)
    listOf(398f, 438f, 478f).forEach { drawCircle(Color(0xFFD9D4CC), radius = 3.6f, center = Offset(it, 58f)) }
}

// Kesme animasyonu: ilk yarıda bıçak domatesi boydan boya keser, ikinci yarıda saplı kapak düşer
private fun DrawScope.drawCutAnimation(shapes: TomatoShapes, p: TomatoPalette, t: Float) {
    val ease = { x: Float -> x * x * (3 - 2 * x) }
    if (t < .5f) {
        val u = ease(t / .5f)
        drawOval(Color.Black.copy(alpha = .12f), topLeft = Offset(C - 120, C + 140), size = Size(240f, 34f))
        drawWhole(shapes, p)
        // Bıçak testere gibi ileri geri giderek yukarıdan aşağı iner
        val y = C - 190 + u * 380
        val saw = 14f * sin(u * Math.PI.toFloat() * 6)
        // Bıçağın domatesin içine giren kısmı görünmez, yerinde ince bir kesik çizgisi kalır
        val tomato = Path().apply { addOval(Rect(Offset(C, C), 149f)) }
        clipPath(tomato) {
            withTransform({
                translate(C, y)
                rotate(-14f, pivot = Offset.Zero)
            }) { drawLine(Color(0xFF5A0803).copy(alpha = .7f), Offset(-200f, 20f), Offset(200f, 20f), strokeWidth = 2.5f) }
        }
        clipPath(tomato, clipOp = ClipOp.Difference) {
            withTransform({
                translate(C + saw, y)
                rotate(-14f, pivot = Offset.Zero)
                translate(-180f, -60f)
            }) { drawKnife() }
        }
        return
    }
    val u = ease((t - .5f) / .5f)
    drawCutFace(shapes, p, 0f)
    // Kapak kalkar, döner, küçülür ve sürenin arkasına doğru kaybolur
    drawIntoCanvas { canvas ->
        canvas.saveLayer(Rect(-VIEW, -VIEW, VIEW * 2, VIEW * 3), Paint().apply { alpha = 1f - u })
        withTransform({
            translate(u * 40f, -70f * sin(u * Math.PI.toFloat()) + u * 300f)
            rotate(u * 50f, pivot = Offset(C, C))
            scale(1f - .6f * u, 1f - .6f * u, pivot = Offset(C, C))
        }) { drawWhole(shapes, p) }
        canvas.restore()
    }
}
