package com.example.pomodoro.ui.timer

import com.example.pomodoro.timer.PomodoroTimer
import com.example.pomodoro.timer.TimerStatus
import androidx.compose.foundation.Canvas
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.runtime.withFrameNanos
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.getValue
import androidx.compose.runtime.LaunchedEffect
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

// dx ve spin çekirdek düşerken ne kadar yana kayacağını ve döneceğini belirler
private class Seed(val x: Float, val y: Float, val tilt: Float, val scale: Float, val angle: Float, val dx: Float, val spin: Float)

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
                seeds += Seed(x, y, tilt, scale, ang, (rand() - .5f) * 45f, (rand() - .5f) * 360f)
            }
        }
    }
}

// Kapağın sayaca uçacağı yer: domatesin ortasından sayacın ortasına piksel cinsinden uzaklık
val LocalCapTarget = compositionLocalOf<() -> Offset?> { { null } }

// Kesim saati saniye cinsinden: önce bıçak, sonra kapak düşer, meyve suyu biraz daha akar
const val KNIFE_SECONDS = .517f
const val DROP_SECONDS = .48f
const val JUICE_SECONDS = 3.4f
private const val CUT_DONE = KNIFE_SECONDS + DROP_SECONDS

// Kesilmemiş domates ya da kesik yüzü ilerleme halkası ve yüzde ile birlikte çizer
@Composable
fun TomatoHero(
    state: TimerState,
    modifier: Modifier = Modifier,
    cut: Boolean = state.inSession,
    cutClock: () -> Float = { 99f },
) {
    val shapes = remember { TomatoShapes() }
    val juice = remember { juiceDrops() }
    val measurer = rememberTextMeasurer()
    val palette = state.phase.tomatoPalette()
    val ring = state.phase.color()
    val percent = (state.progress * 100).roundToInt().coerceIn(0, 100)
    val percentText = stringResource(R.string.percent_format, percent)
    val description = stringResource(R.string.tomato_progress, percent)
    val capTarget = LocalCapTarget.current
    // Süre bir çekirdeği geçince çekirdek sallanıp düşer, bunun için kesik yüz açıkken her kare çizilir
    val fall = remember(state.phase) { SeedFall(shapes.seeds.size) }
    var frameNanos by remember { mutableLongStateOf(0L) }
    val smooth = remember { SmoothProgress() }
    // Sadece sayaç çalışırken her kare çizilir, durunca düşmekte olan çekirdekler bitene kadar sürer sonra çizim durur
    val running = state.status == TimerStatus.RUNNING
    LaunchedEffect(cut, running) {
        if (!cut) return@LaunchedEffect
        if (running) {
            while (true) withFrameNanos { frameNanos = it }
        } else {
            val stopAt = withFrameNanos { frameNanos = it; it } + SeedFall.FALL_NANOS
            while (frameNanos < stopAt) withFrameNanos { frameNanos = it }
        }
    }

    Canvas(modifier.semantics { contentDescription = description }) {
        val s = size.minDimension / VIEW
        val left = (size.width - VIEW * s) / 2
        val top = (size.height - VIEW * s) / 2
        val clock = cutClock()
        // Sayacın yeri bilinmiyorsa kapak domatesin biraz altına iner
        val target = capTarget()?.let { Offset(it.x / s, it.y / s) } ?: Offset(0f, 250f)
        val view: DrawScope.(DrawScope.() -> Unit) -> Unit = { block ->
            withTransform({
                translate(left, top)
                scale(s, s, pivot = Offset.Zero)
            }) { block() }
        }
        view {
            when {
                !cut -> {
                    drawOval(Color.Black.copy(alpha = .12f), topLeft = Offset(C - 120, C + 140), size = Size(240f, 34f))
                    drawWhole(shapes, palette)
                }
                clock < KNIFE_SECONDS -> drawKnifeCut(shapes, palette, clock / .55f * 1000f)
                else -> {
                    val progress = if (clock < CUT_DONE) 0f else smooth.at(state, frameNanos)
                    fall.update(shapes.seeds, 360f * progress, frameNanos)
                    drawCutFace(shapes, palette, progress) { fall.fraction(it, frameNanos) }
                    if (clock >= CUT_DONE) drawProgressRing(progress, ring)
                    if (clock < KNIFE_SECONDS + JUICE_SECONDS) drawJuice(juice, palette, clock - KNIFE_SECONDS)
                }
            }
        }
        if (cut && clock >= CUT_DONE) {
            val layout = measurer.measure(
                percentText,
                TextStyle(color = Color.White, fontSize = (30 * s / (density * fontScale)).sp, fontWeight = FontWeight.ExtraBold),
            )
            val pill = Size(layout.size.width + 28 * s, layout.size.height + 10 * s)
            val pillTopLeft = Offset(center.x - pill.width / 2, center.y - pill.height / 2)
            drawRoundRect(ring.copy(alpha = .92f), pillTopLeft, pill, androidx.compose.ui.geometry.CornerRadius(pill.height / 2))
            drawText(layout, topLeft = Offset(center.x - layout.size.width / 2f, center.y - layout.size.height / 2f))
        }
        // Kapak en üstte uçar ve sayacın arkasında saydam durur
        if (cut && clock >= KNIFE_SECONDS) view {
            drawCap(shapes, palette, capFrame(((clock - KNIFE_SECONDS) / DROP_SECONDS).coerceIn(0f, 1f), target))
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

private fun DrawScope.drawCutFace(shapes: TomatoShapes, p: TomatoPalette, progress: Float, seedFall: (Int) -> Float = { -1f }) {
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

    // Geçen dilimdeki çekirdekler önce sallanır, sonra dönerek aşağı düşüp kaybolur
    val seedBrush = Brush.radialGradient(
        0f to Color(0xFFFFF1C2), .6f to Color(0xFFEBC457), 1f to Color(0xFFA5741B),
        center = Offset(-.9f, -1.7f), radius = 7f,
    )
    shapes.seeds.forEachIndexed { i, seed ->
        val t = seedFall(i)
        if (t >= 1f) return@forEachIndexed
        val m = seedMotion(seed, t)
        withLayerAlpha(m.alpha) {
            withTransform({
                translate(seed.x + m.x, seed.y + m.y)
                rotate(seed.tilt + m.rot, pivot = Offset.Zero)
                scale(seed.scale, seed.scale, pivot = Offset.Zero)
            }) {
                drawOval(Color.White.copy(alpha = .14f), topLeft = Offset(-7.4f, -9.8f), size = Size(14.8f, 19.6f))
                drawPath(shapes.seed, seedBrush)
                drawPath(shapes.seed, Color(0xFF6E4A10), style = Stroke(.9f))
                drawPath(seedShine, Color.White.copy(alpha = .8f), style = Stroke(.8f))
            }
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
    val spineShine = Path().apply {
        moveTo(30f, 41f)
        cubicTo(80f, 37f, 140f, 35f, 350f, 35.5f)
    }
    val flat = Path().apply {
        moveTo(120f, 40f)
        lineTo(345f, 40f)
        lineTo(345f, 74f)
        cubicTo(260f, 76f, 180f, 70f, 120f, 62f)
        close()
    }
    val handle = Path().apply {
        moveTo(363f, 36f)
        cubicTo(400f, 31f, 470f, 31f, 506f, 38f)
        cubicTo(517f, 44f, 517f, 70f, 506f, 77f)
        cubicTo(470f, 83f, 400f, 83f, 363f, 80f)
        close()
    }
    val handleShine = Path().apply {
        moveTo(370f, 40f)
        cubicTo(410f, 36f, 465f, 36f, 500f, 42f)
    }
}

private val knifeShapes = KnifeShapes()
private val steel = Brush.verticalGradient(listOf(Color(0xFFF6F8FA), Color(0xFFC5CCD2), Color(0xFF7F8890)), startY = 33f, endY = 86f)
private val wood = Brush.verticalGradient(listOf(Color(0xFF6A4329), Color(0xFF4A2C19), Color(0xFF26160C)), startY = 31f, endY = 83f)

private fun DrawScope.drawKnife() {
    val k = knifeShapes
    drawOval(Color(0xFF3A1408).copy(alpha = .16f), topLeft = Offset(20f, 92f), size = Size(480f, 20f))
    drawPath(k.blade, steel)
    drawPath(k.blade, Color(0xFF6F7880), style = Stroke(1f))
    drawPath(k.edgeShine, Color.White.copy(alpha = .75f), style = Stroke(1.6f))
    drawPath(k.spineShine, Color.White.copy(alpha = .5f), style = Stroke(1f))
    drawPath(k.flat, Color.White.copy(alpha = .08f))
    drawRoundRect(Color(0xFF8E979E), topLeft = Offset(350f, 30f), size = Size(15f, 58f), cornerRadius = androidx.compose.ui.geometry.CornerRadius(4f))
    drawRoundRect(Color(0xFF6F7880), topLeft = Offset(350f, 30f), size = Size(15f, 58f), cornerRadius = androidx.compose.ui.geometry.CornerRadius(4f), style = Stroke(.8f))
    drawPath(k.handle, wood)
    drawPath(k.handleShine, Color.White.copy(alpha = .18f), style = Stroke(2f))
    listOf(398f, 438f, 478f).forEach { drawCircle(Color(0xFFD9D4CC), radius = 3.6f, center = Offset(it, 58f)) }
}

private fun smooth(x: Float) = x * x * (3 - 2 * x)

// Bıçağın ilerleyişi: hızlı yaklaşma, kabukta takılma, yavaş kesme ve çıkışta hızlanma
private val KNIFE_PATH = listOf(0f to -150f, 130f to -64f, 190f to -58f, 280f to -50f, 400f to 24f, 540f to 108f, 670f to 196f, 760f to 256f, 860f to 330f)

private fun knifeY(ms: Float): Float {
    for (i in 1 until KNIFE_PATH.size) {
        val (t1, b) = KNIFE_PATH[i]
        if (ms <= t1) {
            val (t0, a) = KNIFE_PATH[i - 1]
            return a + (b - a) * smooth(((ms - t0) / (t1 - t0)).coerceIn(0f, 1f))
        }
    }
    return KNIFE_PATH.last().second
}

private const val KNIFE_ANGLE = 45f
private const val BLADE_MID = (6f + 352f) / 2f
private const val EDGE = 82f
private const val RIM = 149f

// Kesme: bıçak sağ üstten çapraz girer ve ağzıyla keser, domatesin içindeki kısmı görünmez
private fun DrawScope.drawKnifeCut(shapes: TomatoShapes, p: TomatoPalette, ms: Float) {
    // Bu çizimin merkezi tasarımdakinden 20 birim aşağıda, bıçak yolu da o kadar kayar
    val ty = knifeY(ms) + (C - 170f)
    val saw = if (ms > 170 && ms < 780) 26f * sin((ms - 170) / 60) else 0f
    val tx = C - BLADE_MID + saw
    val edgeY = ty + EDGE
    val inside = ((edgeY - (C - RIM)) / (RIM * 2)).coerceIn(0f, 1f)

    drawOval(Color.Black.copy(alpha = .12f), topLeft = Offset(C - 120, C + 140), size = Size(240f, 34f))
    // Kapak bıçağın gittiği yöne biraz sürüklenir
    withTransform({
        translate(-4.2f * inside, 4.2f * inside)
        rotate(-1.2f * inside, pivot = Offset(C, C))
    }) { drawWhole(shapes, p) }

    val knifeAlpha = when {
        ms < 70 -> ms / 70
        ms > 865 -> (1 - (ms - 865) / 75).coerceAtLeast(0f)
        else -> 1f
    }
    val tomato = Path().apply { addOval(Rect(Offset(C, C), RIM)) }
    clipPath(tomato, clipOp = ClipOp.Difference) {
        withLayerAlpha(knifeAlpha) {
            withTransform({
                rotate(KNIFE_ANGLE, pivot = Offset(C, C))
                translate(tx, ty)
            }) { drawKnife() }
        }
    }
    // Bıçak ağzının geçtiği yere kadar kabukta ince bir kesik çizgisi kalır
    if (edgeY > C - RIM && ms < 850) {
        rotate(KNIFE_ANGLE, pivot = Offset(C, C)) {
            clipRect(-VIEW, -VIEW, VIEW * 2, edgeY) {
                drawCircle(Color(0xFF5A0803).copy(alpha = .8f), radius = RIM, center = Offset(C, C), style = Stroke(2.2f))
            }
        }
    }
}

// Verilen saydamlıkla ayrı bir katmanda çizer
private inline fun DrawScope.withLayerAlpha(alpha: Float, block: DrawScope.() -> Unit) {
    if (alpha >= .999f) return block()
    if (alpha <= 0f) return
    drawIntoCanvas { canvas ->
        canvas.saveLayer(Rect(-VIEW * 3, -VIEW * 3, VIEW * 4, VIEW * 4), Paint().apply { this.alpha = alpha })
        block()
        canvas.restore()
    }
}

// Kapağın bir andaki yeri, dönüşü, ölçeği ve saydamlığı
private class CapFrame(val x: Float, val y: Float, val rot: Float, val sx: Float, val sy: Float, val alpha: Float)

private val EaseOut = CubicBezierEasing(0f, 0f, .58f, 1f)
private val EaseIn = CubicBezierEasing(.42f, 0f, 1f, 1f)

// Kapak kalkar, havada takla atıp alt yüzünü gösterir, sayaca iner, hafifçe zıplar ve saydam oturur
private fun capFrame(u: Float, target: Offset): CapFrame {
    val dx = target.x
    val dy = target.y
    // anahtar kareler: an, x, y, dönüş, en, boy, saydamlık ve sonraki kareye geçişin yumuşaması
    val keys = listOf(
        floatArrayOf(0f, -4.2f, 4.2f, -1.2f, 1f, 1f, 1f) to EaseOut,
        floatArrayOf(.14f, -16f, -22f, -3f, 1.03f, 1.03f, 1f) to EaseIn,
        floatArrayOf(.26f, -26f + dx * .08f, -8f + dy * .08f, -6f, 1.02f, .45f, 1f) to LinearEasing,
        floatArrayOf(.33f, dx * .25f, dy * .25f, -9f, 1f, 0f, 1f) to LinearEasing,
        floatArrayOf(.45f, dx * .5f, dy * .5f, -12f, 1f, -1f, 1f) to LinearEasing,
        floatArrayOf(.57f, dx * .75f, dy * .75f, -12f, 1f, 0f, 1f) to EaseIn,
        floatArrayOf(.72f, dx, dy, -10f, 1f, 1f, .9f) to EaseOut,
        floatArrayOf(.82f, dx, dy - 14f, -8f, 1f, 1f, .6f) to EaseIn,
        floatArrayOf(.9f, dx, dy, -9f, 1f, 1f, .32f) to LinearEasing,
        floatArrayOf(1f, dx, dy, -9f, 1f, 1f, .32f) to LinearEasing,
    )
    var i = 1
    while (i < keys.size - 1 && u > keys[i].first[0]) i++
    val (a, easing) = keys[i - 1]
    val b = keys[i].first
    val f = easing.transform(((u - a[0]) / (b[0] - a[0])).coerceIn(0f, 1f))
    val v = { k: Int -> a[k] + (b[k] - a[k]) * f }
    return CapFrame(v(1), v(2), v(3), v(4), v(5), v(6))
}

private fun DrawScope.drawCap(shapes: TomatoShapes, p: TomatoPalette, f: CapFrame) {
    if (kotlin.math.abs(f.sy) < .01f) return
    withLayerAlpha(f.alpha) {
        withTransform({
            translate(f.x, f.y)
            rotate(f.rot, pivot = Offset(C, C))
            scale(f.sx, f.sy, pivot = Offset(C, C))
        }) {
            // Ters döndüğünde kapağın kesik alt yüzü görünür
            if (f.sy > 0) drawWhole(shapes, p) else drawCapUnderside(p)
        }
    }
}

// Kapağın alt yüzü: et, ortada göbek, odacık başlangıçları ve birkaç çekirdek
private fun DrawScope.drawCapUnderside(p: TomatoPalette) {
    val center = Offset(C, C)
    drawCircle(Brush.radialGradient(.9f to p.skin[0], 1f to p.skin[1], center = center, radius = RIM), RIM, center)
    drawCircle(
        Brush.radialGradient(0f to p.wall[0], .2f to p.wall[1], .55f to p.wall[2], .82f to p.wall[3], 1f to p.wall[4], center = center, radius = 143f),
        143f, center,
    )
    scale(1.22f, pivot = center) {
        for (k in 0 until 8) {
            val a = k * 45f + 22.5f
            val r = Math.toRadians(a.toDouble())
            val x = (C + 70 * kotlin.math.cos(r)).toFloat()
            val y = (C + 70 * kotlin.math.sin(r)).toFloat()
            rotate(a, pivot = Offset(x, y)) {
                drawOval(p.gel[1].copy(alpha = .9f), topLeft = Offset(x - 24, y - 12), size = Size(48f, 24f))
                listOf(-6f, 6f).forEach { o ->
                    drawOval(Color(0xFFE8BE55), topLeft = Offset(x - 3.6f, y + o - 2.6f), size = Size(7.2f, 5.2f))
                }
            }
        }
        drawCircle(Brush.radialGradient(listOf(Color(0xFFFFF3EA).copy(alpha = .8f), Color.Transparent), center = center, radius = 34f), 34f, center)
    }
    drawCircle(
        Brush.radialGradient(0f to Color.White.copy(alpha = .55f), .45f to Color.White.copy(alpha = .12f), 1f to Color.Transparent, center = Offset(C - 40, C - 60), radius = 200f),
        143f, center,
    )
}

// Kesik yüzün kenarından süzülen meyve suyu damlası
private class JuiceDrop(val x: Float, val y: Float, val scale: Float, val jx: Float, val jy: Float, val duration: Float, val delay: Float)

private val dropShape = Path().apply {
    moveTo(0f, 0f)
    cubicTo(2.6f, 3f, 3.2f, 6.5f, 0f, 8.6f)
    cubicTo(-3.2f, 6.5f, -2.6f, 3f, 0f, 0f)
    close()
}

private fun juiceDrops(): List<JuiceDrop> {
    val rnd = java.util.Random()
    return (0 until 7).map { i ->
        val a = Math.toRadians(20.0 + i * 23 + (rnd.nextFloat() - .5) * 12)
        val rr = 104 + rnd.nextFloat() * 30
        JuiceDrop(
            x = (C + rr * kotlin.math.cos(a)).toFloat(),
            y = (C + rr * kotlin.math.sin(a)).toFloat(),
            scale = 1 + rnd.nextFloat() * .6f,
            jx = (kotlin.math.cos(a) * 3).toFloat(),
            jy = 8 + rnd.nextFloat() * 10,
            duration = 1.4f + rnd.nextFloat(),
            delay = rnd.nextFloat() * .9f,
        )
    }
}

private val JuiceEasing = CubicBezierEasing(.55f, 0f, .9f, .6f)

private fun DrawScope.drawJuice(drops: List<JuiceDrop>, p: TomatoPalette, seconds: Float) {
    drops.forEach { d ->
        val t = (seconds - d.delay) / d.duration
        if (t <= 0f || t >= 1f) return@forEach
        val e = JuiceEasing.transform(t)
        // ilk anda belirir, sonra aşağı süzülürken uzar ve kaybolur
        val (alpha, sx, sy, mx, my) = if (e < .15f) {
            val k = e / .15f
            listOf(.95f * k, .4f + .6f * k, .4f + .7f * k, 0f, 0f)
        } else {
            val k = (e - .15f) / .85f
            listOf(.95f * (1 - k), 1f - .2f * k, 1.1f + .4f * k, d.jx * k, d.jy * k)
        }
        withTransform({
            translate(d.x + mx, d.y + my)
            scale(d.scale * sx, d.scale * sy, pivot = Offset.Zero)
        }) { drawPath(dropShape, p.gel[1].copy(alpha = alpha.coerceIn(0f, 1f))) }
    }
}

// Çekirdeğin üstündeki küçük parlama
private val seedShine = Path().apply {
    moveTo(-1.6f, -4f)
    cubicTo(-.5f, -5f, .9f, -4.8f, 1.4f, -3.6f)
}

// Sayaç kalan süreyi 0,2 saniyede bir verir, halka ve dilim aradaki karelerde de ilerlesin diye süre tahmin edilir
private class SmoothProgress {
    private var lastRemaining = -1L
    private var receivedAt = 0L

    fun at(state: TimerState, now: Long): Float {
        if (state.remainingMillis != lastRemaining) {
            lastRemaining = state.remainingMillis
            receivedAt = now
        }
        if (state.status != TimerStatus.RUNNING || state.totalMillis <= 0 || now <= 0) return state.progress
        val passed = ((now - receivedAt) / 1_000_000L).coerceIn(0L, PomodoroTimer.TICK_MILLIS)
        val shown = (state.remainingMillis - passed).coerceAtLeast(0L)
        return (1f - shown.toFloat() / state.totalMillis).coerceIn(0f, 1f)
    }
}

// Hangi çekirdeğin ne zaman düşmeye başladığını tutar
private class SeedFall(count: Int) {
    private val start = LongArray(count) { NOT_GONE }
    private var primed = false
    private var lastSweep = 0f

    // Ekran açıldığında zaten geçilmiş çekirdekler animasyonsuz gitmiş sayılır, süre sıfırlanınca hepsi geri gelir
    fun update(seeds: List<Seed>, sweep: Float, now: Long) {
        if (sweep < lastSweep - 1f) start.fill(NOT_GONE)
        seeds.forEachIndexed { i, s ->
            if (s.angle < sweep && start[i] == NOT_GONE) start[i] = if (primed && now > 0) now else LONG_AGO
        }
        primed = true
        lastSweep = sweep
    }

    // -1 düşmedi, 0 ile 1 arası düşüyor, 1 ve üstü gitti
    fun fraction(i: Int, now: Long): Float = when (val s = start[i]) {
        NOT_GONE -> -1f
        LONG_AGO -> 1f
        else -> ((now - s) / FALL_NANOS.toFloat()).coerceAtLeast(0f)
    }

    companion object {
        const val NOT_GONE = -1L
        const val LONG_AGO = -2L
        const val FALL_NANOS = 1_150_000_000L
    }
}

private class SeedMotion(val x: Float, val y: Float, val rot: Float, val alpha: Float)

private val SeedEasing = CubicBezierEasing(.5f, 0f, .85f, .55f)

// HTML ile aynı: önce sola sonra sağa sallanır, biraz kalkar, sonra yana kayıp dönerek düşer ve silinir
private fun seedMotion(seed: Seed, t: Float): SeedMotion {
    if (t < 0f) return SeedMotion(0f, 0f, 0f, 1f)
    val seg = { a: Float, b: Float -> SeedEasing.transform(((t - a) / (b - a)).coerceIn(0f, 1f)) }
    return when {
        t < .14f -> SeedMotion(0f, 0f, -18f * seg(0f, .14f), 1f)
        t < .28f -> seg(.14f, .28f).let { k -> SeedMotion(0f, -3.4f * k, -18f + 32f * k, 1f) }
        else -> seg(.28f, 1f).let { k -> SeedMotion(seed.dx * k, -3.4f + 193.4f * k, 14f + (seed.spin - 14f) * k, 1f - k) }
    }
}
