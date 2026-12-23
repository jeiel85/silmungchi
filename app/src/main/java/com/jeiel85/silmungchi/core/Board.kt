package com.jeiel85.silmungchi.core

import kotlin.random.Random

/** Balls are numbered: each run of four belongs to one set, and a set has one colour. */
class Level(val number: Int) {
    val colours = (3 + (number - 1) / 2).coerceAtMost(8)
    val sets = colours + when { number < 4 -> 0; number % 3 == 0 -> 2; else -> 1 }.coerceAtMost(9 - colours)
    /** From level 6, every other level hides the balls that have not been on top yet. */
    val mystery = number >= 6 && number % 2 == 0
    val start: Board = generateSequence(0) { it + 1 }.map(::deal).first { b -> b.baskets.none(::isSet) && Solver.solve(b, this) != null }

    fun colour(ball: Int) = ball / SIZE % colours
    fun isSet(basket: List<Int>) = basket.size == SIZE && basket.all { colour(it) == colour(basket[0]) }

    private fun deal(attempt: Int) =
        Board((0 until sets * SIZE).shuffled(Random(number * 1000L + attempt)).chunked(SIZE) + List(2) { emptyList() }, emptyList())
}

const val SIZE = 4

/** [knitted]: the colours of the finished sets, in order. A finished basket is empty again at once. */
data class Board(val baskets: List<List<Int>>, val knitted: List<Int>) {
    val done get() = baskets.all { it.isEmpty() }

    /** How many balls would go from one basket to the other; 0 when the move is not allowed. */
    fun fits(from: Int, to: Int, level: Level): Int {
        val a = baskets[from]; val b = baskets[to]
        if (from == to || a.isEmpty() || b.size == SIZE) return 0
        val c = level.colour(a.last())
        if (b.isNotEmpty() && level.colour(b.last()) != c) return 0
        return minOf(a.takeLastWhile { level.colour(it) == c }.size, SIZE - b.size)
    }

    fun move(from: Int, to: Int, level: Level): Board {
        val n = fits(from, to, level)
        if (n == 0) return this
        val moved = baskets[from].takeLast(n).asReversed()
        val target = baskets[to] + moved
        val set = level.isSet(target)
        return Board(
            baskets.mapIndexed { i, b -> when (i) { from -> b.dropLast(n); to -> if (set) emptyList() else target; else -> b } },
            if (set) knitted + level.colour(moved[0]) else knitted,
        )
    }

    fun borrow() = copy(baskets = baskets + listOf(emptyList()))
}

object Solver {
    private const val LIMIT = 30_000

    /** Moves that finish the level, or null when none were found within the limit. */
    fun solve(start: Board, level: Level): List<Pair<Int, Int>>? {
        val seen = HashSet<List<List<Int>>>()
        val path = ArrayList<Pair<Int, Int>>()
        fun key(b: Board) = b.baskets.map { k -> k.map(level::colour) }.sortedBy { it.toString() }
        fun go(b: Board): Boolean {
            if (b.done) return true
            if (seen.size >= LIMIT || !seen.add(key(b))) return false
            for ((f, t) in options(b, level)) {
                path += f to t
                if (go(b.move(f, t, level))) return true
                path.removeAt(path.lastIndex)
            }
            return false
        }
        return if (go(start)) path else null
    }

    /** Useful moves, best first: joining like with like before opening an empty basket. */
    private fun options(b: Board, level: Level): List<Pair<Int, Int>> {
        val empty = b.baskets.indexOfFirst { it.isEmpty() }
        return buildList {
            for (f in b.baskets.indices) for (t in b.baskets.indices) {
                val n = b.fits(f, t, level)
                if (n == 0) continue
                val run = b.baskets[f].takeLastWhile { level.colour(it) == level.colour(b.baskets[f].last()) }.size
                if (b.baskets[t].isEmpty() && (t != empty || run == b.baskets[f].size)) continue
                if (n < run) continue
                add(f to t)
            }
        }.sortedBy { (f, t) -> (if (b.baskets[t].isEmpty()) 10 else 0) - b.baskets[t].size - b.fits(f, t, level) }
    }
}
