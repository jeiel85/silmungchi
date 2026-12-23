package com.jeiel85.silmungchi

import com.jeiel85.silmungchi.core.*
import org.junit.Assert.*
import org.junit.Test

class CoreTest {
    @Test fun first120LevelsCanBeFinishedAndKnitTheWholePicture() {
        for (n in 1..120) {
            val level = Level(n); val game = Game(level)
            for ((f, t) in Solver.solve(level.start, level)!!) assertTrue("level $n", game.move(f, t))
            assertTrue(game.board.done)
            val all = game.board.knitted.indices.flatMap { game.pattern.stitches(game.board.knitted, it) }
            assertEquals("level $n", (0 until Pattern.W * Pattern.W).toList(), all.sorted())
            assertTrue("level $n", game.board.knitted.indices.all { game.pattern.stitches(game.board.knitted, it).isNotEmpty() })
        }
    }

    @Test fun motifsAreSquare() = Pattern.MOTIFS.forEach { (name, art) -> assertEquals(name, List(12) { 12 }, art.map { it.length }) }

    @Test fun rules() {
        val l = Level(1)
        val b = Board(listOf(listOf(4, 0, 1), listOf(2, 3), listOf(5), emptyList()), emptyList())
        assertEquals(2, b.fits(0, 1, l)); assertEquals(0, b.fits(0, 2, l)); assertEquals(2, b.fits(0, 3, l)); assertEquals(0, b.fits(3, 0, l)); assertEquals(0, b.fits(0, 0, l))
        val m = b.move(0, 1, l)
        assertEquals(listOf(listOf(4), emptyList(), listOf(5), emptyList()), m.baskets); assertEquals(listOf(0), m.knitted)
        assertSame(b, b.move(0, 2, l))
    }

    @Test fun comesBackFromItsLogAndIgnoresDamage() {
        val l = Level(6); val g = Game(l); g.borrow()
        Solver.solve(g.board, l)!!.take(5).forEach { (f, t) -> g.move(f, t) }
        val back = Game(l, g.log)
        assertEquals(g.board, back.board); assertTrue(back.borrowed); assertFalse(back.borrow())
        assertEquals(g.board.baskets.flatten().map(g::hidden), back.board.baskets.flatten().map(back::hidden))
        assertEquals(l.start, Game(l, "99>1 x >>").board)
        repeat(20) { g.undo() }; assertEquals(l.start, g.board)
    }
}
