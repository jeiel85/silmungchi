package com.jeiel85.silmungchi.ui

import android.content.Context
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.Undo
import androidx.compose.material.icons.automirrored.outlined.VolumeOff
import androidx.compose.material.icons.automirrored.outlined.VolumeUp
import androidx.compose.material.icons.outlined.AddBox
import androidx.compose.material.icons.outlined.Category
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.Lightbulb
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.edit
import com.jeiel85.silmungchi.core.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.ceil

class MainActivity : ComponentActivity() {
    private lateinit var sound: Sound
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(androidx.activity.SystemBarStyle.light(0, 0), androidx.activity.SystemBarStyle.light(0, 0))
        sound = Sound(this)
        val sp = getSharedPreferences("play", Context.MODE_PRIVATE)
        setContent {
            MaterialTheme(lightColorScheme(primary = Color(0xFF2E5A55), surface = Color(0xFFF7F4EA), onSurface = INK)) {
                var level by remember { mutableIntStateOf(sp.getInt("level", 1)) }
                var album by rememberSaveable { mutableStateOf(false) }
                var marks by remember { mutableStateOf(sp.getBoolean("marks", false)) }
                var on by remember { mutableStateOf(sp.getBoolean("sound", true)) }
                sound.on = on
                Box(Modifier.fillMaxSize().background(WALL)) {
                    if (album) Album(level - 1) { album = false }
                    else key(level) {
                        Play(
                            remember { Game(Level(level), sp.getString("log", "").orEmpty()) }, sound, marks, on, { marks = !marks; sp.edit { putBoolean("marks", marks) } },
                            { on = !on; sp.edit { putBoolean("sound", on) } }, { sp.edit { putString("log", it) } }, { album = true },
                        ) { sp.edit { putInt("level", level + 1); putString("log", "") }; level++ }
                    }
                }
            }
        }
    }
    override fun onDestroy() { sound.release(); super.onDestroy() }
}

private class Body(var at: Offset) { var speed = Offset.Zero; var size = 1f }
private class Knit(val index: Int, val balls: List<Int>, val basket: Int, val start: Float) { var notes = 0 }
private const val SETTLE = .38f
private const val KNIT = 1.7f

@Composable
private fun Play(game: Game, sound: Sound, marks: Boolean, soundOn: Boolean, setMarks: () -> Unit, setSound: () -> Unit, save: (String) -> Unit, album: () -> Unit, next: () -> Unit) {
    val level = game.level
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    var version by remember { mutableIntStateOf(0) }
    var picked by remember { mutableIntStateOf(-1) }
    var hint by remember { mutableStateOf<Pair<Int, Int>?>(null) }
    var time by remember { mutableFloatStateOf(0f) }
    var finished by remember { mutableStateOf(game.board.done) }
    val bodies = remember { HashMap<Int, Body>() }
    val knits = remember { mutableStateListOf<Knit>() }
    val order = remember { game.pattern }

    fun change(act: () -> Unit) { act(); version++; picked = -1; hint = null; save(game.log) }
    fun tap(i: Int) {
        val b = game.board
        if (finished) return
        if (picked < 0) { if (b.baskets[i].isNotEmpty()) { picked = i; hint = null; sound.play(1, .3f) }; return }
        val from = picked
        val n = b.fits(from, i, level)
        if (n == 0) { picked = if (i != from && b.baskets[i].isNotEmpty()) i else -1; sound.play(0, .25f); return }
        val moved = b.baskets[from].takeLast(n).asReversed(); val whole = b.baskets[i] + moved
        change { game.move(from, i) }
        sound.play(1 + whole.size, .45f); haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        if (game.board.knitted.size > b.knitted.size) { knits += Knit(b.knitted.size, whole, i, time); haptic.performHapticFeedback(HapticFeedbackType.LongPress) }
    }

    BoxWithConstraints(Modifier.fillMaxSize().safeDrawingPadding()) {
        val px = LocalDensity.current.density
        val w = constraints.maxWidth.toFloat(); val h = constraints.maxHeight.toFloat()
        val wide = w > h; val bar = 60 * px; val gap = 16 * px
        val side = if (wide) minOf(h - bar - 5 * gap, w * .42f) else minOf(w - 5 * gap, (h - bar * 2) * .43f)
        val art = if (wide) Offset((w * .46f - side) / 2 + gap, bar + (h - bar - side) / 2 + gap) else Offset((w - side) / 2, bar + 2.6f * gap)
        val count = game.board.baskets.size
        val area = if (wide) Rect(w * .5f, bar + gap, w - gap, h - bar - gap) else Rect(gap, art.y + side + 1.8f * gap, w - gap, h - bar - gap)
        val rows = if (count > 5) 2 else 1; val per = ceil(count / rows.toFloat()).toInt()
        val d = minOf(area.width / per / 1.36f, area.height / rows / 4.75f, 62 * px)
        fun slot(i: Int): Rect {
            val row = i / per; val n = if (row == rows - 1) count - per * (rows - 1) else per
            val x = area.left + area.width / 2 + (i % per - (n - 1) / 2f) * minOf(area.width / per, d * 1.6f)
            val y = area.top + area.height * (row + .5f) / rows
            return Rect(x - d * .6f, y - d * 2.15f, x + d * .6f, y + d * 2.2f)
        }
        fun place(i: Int, k: Int) = slot(i).let { Offset(it.center.x, it.bottom - d * (.62f + k * .98f)) }

        LaunchedEffect(w, h, count) {
            var last = 0L
            while (true) withFrameNanos { t ->
                val dt = if (last == 0L) 0f else ((t - last) / 1e9f).coerceAtMost(.04f); last = t; time += dt
                fun pull(ball: Int, to: Offset, size: Float) {
                    val b = bodies.getOrPut(ball) { Body(to - Offset(0f, h * .3f)) }
                    // Two half steps keep the spring steady on slow frames.
                    repeat(2) { b.speed += ((to - b.at) * 210f - b.speed * 21f) * (dt / 2); b.at += b.speed * (dt / 2) }
                    b.size += (size - b.size) * (dt * 14f).coerceAtMost(1f)
                }
                game.board.baskets.forEachIndexed { i, list ->
                    val c = list.lastOrNull()?.let(level::colour); var top = true
                    for (k in list.indices.reversed()) { if (level.colour(list[k]) != c || game.hidden(list[k])) top = false; pull(list[k], place(i, k) - if (i == picked && top) Offset(0f, d * .42f) else Offset.Zero, 1f) }
                }
                for (n in knits) {
                    val f = (time - n.start - SETTLE) / KNIT
                    n.balls.forEachIndexed { k, ball -> pull(ball, place(n.basket.coerceAtMost(count - 1), k), (4 * (1 - f) - k).coerceIn(0f, 1f)) }
                    val due = (f * 5).toInt().coerceIn(0, 5)
                    if (due > n.notes) { sound.play(3 + n.notes + n.index % 4, .4f); n.notes = due }
                }
                if (knits.removeAll { time > it.start + SETTLE + KNIT + .1f } && game.board.done && knits.isEmpty()) { finished = true; listOf(2, 4, 7, 9).forEach { sound.play(it, .45f) } }
            }
        }

        Canvas(Modifier.fillMaxSize()) {
            time; version
            val fold = gap * .9f
            drawRoundRect(Color.Black.copy(alpha = .08f), art - Offset(fold, fold - 5 * px), Size(side + 2 * fold, side + 2 * fold), androidx.compose.ui.geometry.CornerRadius(gap))
            drawRoundRect(Color(0xFFF7F4EA), art - Offset(fold, fold), Size(side + 2 * fold, side + 2 * fold), androidx.compose.ui.geometry.CornerRadius(gap))
            val shown = FloatArray(Pattern.W * Pattern.W); var needle: Offset? = null; var from: Pair<Offset, Color>? = null
            val c = side / Pattern.W
            game.board.knitted.indices.forEach { i ->
                val run = knits.firstOrNull { it.index == i }; val st = order.stitches(game.board.knitted, i)
                val at = if (run == null) Float.MAX_VALUE else (time - run.start - SETTLE) / KNIT * st.size
                st.forEachIndexed { k, s -> shown[s] = ((at - k) / 3).coerceIn(0f, 1f) }
                if (run != null && at > 0 && at < st.size) {
                    val s = st[at.toInt()]; needle = art + Offset((s % Pattern.W + .5f) * c, (s / Pattern.W + .5f) * c)
                    from = run.balls.lastOrNull { (bodies[it]?.size ?: 0f) > .05f }?.let { bodies.getValue(it).at to YARN[level.colour(it)] }
                }
            }
            knit(order, art, side, YARN) { shown[it] }
            cat(art + Offset(side * .82f, -fold), minOf(side * .17f, 46 * px), time, if (needle != null) 1f else 0f, needle ?: Offset.Zero)
            for (i in 0 until count) basket(slot(i), if (i == picked) 1f else 0f, hint?.let { it.first == i || it.second == i } == true)
            fun draw(ball: Int) { bodies[ball]?.let { b -> val col = level.colour(ball); ball(b.at, d * .49f * b.size, if (game.hidden(ball)) null else YARN[col], ball * 1.7f + b.at.x / d * .5f, col.takeIf { marks }) } }
            for (n in knits) n.balls.forEach(::draw)
            game.board.baskets.forEach { it.forEach(::draw) }
            for (i in 0 until count) weave(slot(i))
            val a = from; val z = needle
            if (a != null && z != null) {
                val mid = Offset((a.first.x + z.x) / 2 + d * kotlin.math.sin(time * 5), maxOf(a.first.y, z.y) + d * .3f)
                drawPath(Path().apply { moveTo(a.first.x, a.first.y); quadraticTo(mid.x, mid.y, z.x, z.y) }, a.second, style = Stroke(c * .3f, cap = StrokeCap.Round))
            }
        }
        // The touch targets double as what a screen reader sees.
        for (i in 0 until count) key(i) {
            val r = slot(i); version
            val names = game.board.baskets[i].map { if (game.hidden(it)) "모르는 색" else NAMES[level.colour(it)] }
            Box(Modifier.offset((r.left / px).dp, (r.top / px).dp).size((r.width / px).dp, (r.height / px).dp)
                .semantics { contentDescription = "바구니 ${i + 1}, " + if (names.isEmpty()) "비어 있음" else "아래부터 " + names.joinToString() }
                .clickable(remember { MutableInteractionSource() }, null) { tap(i) })
        }
        Row(Modifier.fillMaxWidth().height(60.dp).padding(start = 20.dp, end = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("${level.number}번째 조각", Modifier.weight(1f), fontSize = 20.sp, fontWeight = FontWeight.Bold, color = INK)
            Tool(Icons.Outlined.Category, if (marks) "무늬 끄기" else "무늬로 색 구분하기", true, setMarks)
            Tool(if (soundOn) Icons.AutoMirrored.Outlined.VolumeUp else Icons.AutoMirrored.Outlined.VolumeOff, if (soundOn) "소리 끄기" else "소리 켜기", true, setSound)
            Tool(Icons.Outlined.GridView, "담요 보기", true, album)
        }
        if (!finished) Row(Modifier.align(if (wide) Alignment.BottomEnd else Alignment.BottomCenter).height(60.dp).padding(horizontal = 16.dp), Arrangement.spacedBy(10.dp), Alignment.CenterVertically) {
            version
            Tool(Icons.Outlined.Refresh, "처음부터", game.canUndo && knits.isEmpty()) { change { while (game.canUndo) game.undo() } }
            Tool(Icons.AutoMirrored.Outlined.Undo, "되돌리기", game.canUndo && knits.isEmpty()) { change { game.undo() } }
            Tool(Icons.Outlined.AddBox, "빈 바구니 빌리기", !game.borrowed) { change { game.borrow() } }
            Tool(Icons.Outlined.Lightbulb, "도움말", knits.isEmpty()) { scope.launch { val m = withContext(Dispatchers.Default) { game.hint() }; hint = m; if (m == null) sound.play(0) } }
        }
        AnimatedVisibility(finished, Modifier.align(if (wide) Alignment.BottomEnd else Alignment.BottomCenter), enter = slideInVertically { it } + fadeIn()) {
            Column(Modifier.padding(16.dp).widthIn(max = 420.dp).fillMaxWidth().clip(RoundedCornerShape(28.dp)).background(Color(0xFF2E5A55)).padding(24.dp)) {
                Text("‘${game.pattern.name}’ 조각을\n다 떴어요", color = Color(0xFFF7F4EA), fontSize = 26.sp, lineHeight = 35.sp, fontWeight = FontWeight.Bold)
                Text("담요에 이어 붙였어요.", Modifier.padding(top = 6.dp, bottom = 16.dp), color = Color(0xFFCFE0D8))
                Button(next, Modifier.fillMaxWidth().height(54.dp), colors = ButtonDefaults.buttonColors(Color(0xFFE5A83B), INK)) { Text("다음 조각 뜨기", fontSize = 17.sp, fontWeight = FontWeight.Bold) }
            }
        }
    }
}

private val NAMES = listOf("크림", "산호", "남색", "겨자", "초록", "보라", "하늘", "분홍")

@Composable
private fun Tool(icon: ImageVector, name: String, enabled: Boolean, onClick: () -> Unit) = IconButton(onClick, enabled = enabled) { Icon(icon, name, tint = INK.copy(alpha = if (enabled) 1f else .3f)) }

@Composable
private fun Album(done: Int, back: () -> Unit) {
    BackHandler(onBack = back)
    LazyVerticalGrid(GridCells.Adaptive(104.dp), Modifier.fillMaxSize(), contentPadding = WindowInsets.safeDrawing.add(WindowInsets(16.dp, 0.dp, 16.dp, 24.dp)).asPaddingValues()) {
        item(span = { GridItemSpan(maxLineSpan) }) {
            Column(Modifier.padding(bottom = 16.dp)) {
                IconButton(back) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "뒤로", tint = INK) }
                Text(if (done == 0) "아직 빈 담요예요" else "조각 ${done}개를\n이어 붙인 담요", fontSize = 28.sp, lineHeight = 37.sp, fontWeight = FontWeight.Bold, color = INK)
                if (done == 0) Text("조각을 하나 뜨면 여기에 붙어요.", Modifier.padding(top = 8.dp), color = INK)
            }
        }
        items(done) { i ->
            val p by produceState<Pattern?>(null, i) { value = withContext(Dispatchers.Default) { Pattern(Level(i + 1)) } }
            Canvas(Modifier.aspectRatio(1f).semantics { contentDescription = "${i + 1}번째 조각 ${p?.name.orEmpty()}" }) { p?.let { knit(it, Offset.Zero, size.width, YARN) { 1f } } }
        }
    }
}
