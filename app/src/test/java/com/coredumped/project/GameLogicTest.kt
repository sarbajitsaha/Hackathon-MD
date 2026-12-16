package com.coredumped.project

import com.coredumped.project.features.iq.BasketSortGame
import com.coredumped.project.features.iq.Maths0Game
import com.coredumped.project.features.iq.Maths1Game
import com.coredumped.project.features.iq.MemoryMatchGame
import com.coredumped.project.features.iq.ProblemType
import com.coredumped.project.features.iq.VisualIQGame
import com.coredumped.project.features.iq.VisualIQType
import com.coredumped.project.features.learning.IndianMoneyShopGame
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class GameLogicTest {

    @Test
    fun maths0Game_generatesValidVisualProblemsAcrossAllTypes() {
        val game = Maths0Game(Random(42))
        for (type in ProblemType.entries) {
            repeat(50) {
                val p = game.generateProblem(forcedType = type)
                assertTrue(
                    "Correct answer ${p.correctAnswerValue} must exist in options ${p.options}",
                    p.options.any { it.value == p.correctAnswerValue }
                )
                assertEquals(
                    "All options must have unique values",
                    p.options.size,
                    p.options.map { it.value }.toSet().size
                )
                when (type) {
                    ProblemType.COUNTING -> {
                        val count = p.itemsToCount
                        assertNotNull(count)
                        assertTrue(count!! in 1..6)
                        assertEquals(count.toString(), p.correctAnswerValue)
                    }
                    ProblemType.GREATER_THAN -> {
                        assertEquals(2, p.options.size)
                        assertTrue(p.options.all { it.visualStarCount != null })
                        val maxVal = p.options.maxOf { it.value.toInt() }
                        assertEquals(maxVal.toString(), p.correctAnswerValue)
                    }
                    ProblemType.LESS_THAN -> {
                        assertEquals(2, p.options.size)
                        assertTrue(p.options.all { it.visualStarCount != null })
                        val minVal = p.options.minOf { it.value.toInt() }
                        assertEquals(minVal.toString(), p.correctAnswerValue)
                    }
                    ProblemType.VISUAL_ADDITION -> {
                        val left = p.addendLeft!!
                        val right = p.addendRight!!
                        assertTrue(left in 1..4 && right in 1..4)
                        assertEquals((left + right).toString(), p.correctAnswerValue)
                    }
                }
            }
        }
    }

    @Test
    fun maths1Game_neverGeneratesNegativeSubtractionOrNegativeDisplayedResults() {
        val game = Maths1Game(Random(123))
        repeat(500) {
            val p = game.generateProblem()
            assertTrue("Actual answer must never be negative: $p", p.actualAnswer >= 0)
            assertTrue("Displayed result must never be negative: $p", p.displayedResult >= 0)
            if (p.operationSymbol == "-") {
                assertTrue("Subtraction must keep num1 >= num2: $p", p.num1 >= p.num2)
                assertEquals(p.num1 - p.num2, p.actualAnswer)
            } else {
                assertEquals("+", p.operationSymbol)
                assertEquals(p.num1 + p.num2, p.actualAnswer)
            }
            if (p.isEquationCorrect) {
                assertEquals(p.actualAnswer, p.displayedResult)
                assertEquals("Correct", p.correctAnswerString)
            } else {
                assertTrue(p.actualAnswer != p.displayedResult)
                assertEquals("Incorrect", p.correctAnswerString)
            }
        }
    }

    @Test
    fun visualIQGame_generatesValidPuzzlesForAllThreeTypes() {
        val game = VisualIQGame(Random(99))
        for (type in VisualIQType.entries) {
            repeat(70) {
                val p = game.generateProblem(forcedType = type)
                assertTrue(
                    "correctOptionIndex ${p.correctOptionIndex} out of bounds for ${p.options.size}",
                    p.correctOptionIndex in p.options.indices
                )
                when (type) {
                    VisualIQType.PATTERN -> {
                        assertEquals(4, p.promptImages.size)
                        assertEquals(3, p.options.size)
                        assertEquals(p.promptImages[0], p.options[p.correctOptionIndex].imageRes)
                    }
                    VisualIQType.ODD_ONE_OUT -> {
                        assertEquals(4, p.options.size)
                        assertEquals(4, p.options.map { it.imageRes }.toSet().size)
                    }
                    VisualIQType.SAME_COUNT -> {
                        assertEquals(3, p.options.size)
                        val targetCount = p.promptImages.size
                        assertTrue(targetCount in 2..5)
                        assertEquals(targetCount, p.options[p.correctOptionIndex].count)
                        assertEquals(3, p.options.map { it.count }.toSet().size)
                        val shapeDrawables = setOf(
                            R.drawable.circle,
                            R.drawable.square,
                            R.drawable.rectangle,
                            R.drawable.triangle
                        )
                        assertFalse(
                            "SAME_COUNT must exclude abstract shapes",
                            p.promptImages.any { it in shapeDrawables } ||
                                p.options.any { it.imageRes in shapeDrawables }
                        )
                    }
                }
            }
        }
    }

    @Test
    fun indianMoneyShopGame_generatesValidPositivePrices() {
        val game = IndianMoneyShopGame(Random(7))
        val rounds = game.generateRounds()
        assertEquals(8, rounds.size)
        rounds.forEach { round ->
            assertTrue("Target rupees must be positive: ${round.targetRupees}", round.targetRupees > 0)
        }
    }

    @Test
    fun memoryMatchGame_createsSymmetricPairsWithUniqueUids() {
        val game = MemoryMatchGame(Random(11))
        for (pairCount in listOf(3, 4)) {
            val deck = game.createDeck(pairCount)
            assertEquals(pairCount * 2, deck.size)
            assertEquals(deck.size, deck.map { it.uid }.toSet().size)
            val groupedByPair = deck.groupBy { it.pairId }
            assertEquals(pairCount, groupedByPair.size)
            groupedByPair.values.forEach { pairTiles ->
                assertEquals(2, pairTiles.size)
                assertEquals(pairTiles[0].imageRes, pairTiles[1].imageRes)
            }
        }
    }

    @Test
    fun basketSortGame_generatesValidQuestionsAndDistinctBaskets() {
        val game = BasketSortGame(Random(19))
        val rounds = game.generateRounds()
        assertEquals(10, rounds.size)
        rounds.forEach { q ->
            assertTrue(q.correctCategory in q.basketChoices)
            assertEquals(q.basketChoices.size, q.basketChoices.toSet().size)
            assertTrue(q.basketChoices.size in 2..3)
        }
    }
}
