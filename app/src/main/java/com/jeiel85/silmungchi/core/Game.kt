package com.jeiel85.silmungchi.core

/** One play of a level. Its [log] ("0>3 +") is enough to bring it back after the app was closed. */
class Game(val level: Level, log: String = "") {
    val pattern = Pattern(level)
    private val history = mutableListOf(level.start)
    private val steps = mutableListOf<String>()
    private val shown = HashSet<Int>()
    val board get() = history.last()
    val log get() = steps.joinToString(" ")
    val borrowed get() = "+" in steps
    val canUndo get() = steps.isNotEmpty()

    init {
        reveal()
        for (s in log.split(' ')) if (s == "+") borrow() else {
            val m = s.split('>').mapNotNull(String::toIntOrNull)
            if (m.size == 2 && m.all { it in board.baskets.indices }) move(m[0], m[1])
        }
    }

    fun hidden(ball: Int) = level.mystery && ball !in shown
    private fun reveal() { board.baskets.forEach { b -> b.lastOrNull()?.let(shown::add) } }

    fun move(from: Int, to: Int): Boolean {
        if (board.fits(from, to, level) == 0) return false
        push(board.move(from, to, level), "$from>$to"); return true
    }

    /** One extra basket per level, for whoever is stuck. */
    fun borrow(): Boolean = if (borrowed) false else { push(board.borrow(), "+"); true }
    fun undo() { if (canUndo) { history.removeAt(history.lastIndex); steps.removeAt(steps.lastIndex) } }
    fun hint(): Pair<Int, Int>? = Solver.solve(board, level)?.firstOrNull()

    private fun push(b: Board, step: String) { history += b; steps += step; reveal() }
}
