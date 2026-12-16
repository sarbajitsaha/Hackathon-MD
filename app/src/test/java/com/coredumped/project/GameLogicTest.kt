package com.coredumped.project

import com.coredumped.project.features.calm.PaintHistory
import com.coredumped.project.features.calm.shouldCommitStroke
import com.coredumped.project.common.components.isNaturalWordBreak
import com.coredumped.project.common.components.preferredAudioLanguageCodesFor
import com.coredumped.project.common.utils.StudentIdCard
import com.coredumped.project.features.iq.BasketSortGame
import com.coredumped.project.features.iq.Maths0Game
import com.coredumped.project.features.iq.Maths1Game
import com.coredumped.project.features.iq.MemoryMatchGame
import com.coredumped.project.features.iq.ProblemType
import com.coredumped.project.features.iq.VisualIQGame
import com.coredumped.project.features.iq.VisualIQType
import com.coredumped.project.features.learning.IndianMoneyShopGame
import com.coredumped.project.features.learning.ShopQuestionType
import com.coredumped.project.features.learning.TRAFFIC_ROUNDS
import com.coredumped.project.features.learning.TrafficCrossingPhase
import com.coredumped.project.features.learning.TrafficSafetyGame
import com.coredumped.project.features.learning.TrafficSignalState
import com.coredumped.project.features.learning.TrafficSignalType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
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
    fun indianMoneyShopGame_includesEasyChangeAndTwoItemRoundsWithExactMath() {
        val validNotes = setOf(10, 20, 50, 100)
        for (seed in listOf(1, 7, 42, 99)) {
            val rounds = IndianMoneyShopGame(Random(seed)).generateRounds()
            assertEquals(8, rounds.size)
            assertEquals(ShopQuestionType.PAY_SINGLE, rounds.first().type)
            assertTrue(rounds.any { it.type == ShopQuestionType.PAY_SINGLE })
            assertTrue(rounds.any { it.type == ShopQuestionType.GET_CHANGE })
            assertTrue(rounds.any { it.type == ShopQuestionType.BUY_TWO })

            rounds.forEach { round ->
                assertTrue(round.targetRupees > 0)
                when (round.type) {
                    ShopQuestionType.PAY_SINGLE -> {
                        assertEquals(round.priceRupees, round.targetRupees)
                    }
                    ShopQuestionType.GET_CHANGE -> {
                        assertTrue("Note must be a real Indian note: ${round.givenRupees}", round.givenRupees in validNotes)
                        assertNotNull(round.givenNoteImageRes)
                        assertTrue(round.priceRupees > 0 && round.priceRupees % 5 == 0)
                        assertTrue(round.givenRupees > round.priceRupees)
                        assertEquals(round.givenRupees - round.priceRupees, round.targetRupees)
                        assertEquals(0, round.targetRupees % 5)
                    }
                    ShopQuestionType.BUY_TWO -> {
                        assertTrue(round.priceRupees > 0 && round.priceRupees % 5 == 0)
                        assertTrue(round.secondPriceRupees > 0 && round.secondPriceRupees % 5 == 0)
                        assertNotNull(round.secondItemNameRes)
                        assertNotNull(round.secondItemImageRes)
                        assertEquals(round.priceRupees + round.secondPriceRupees, round.targetRupees)
                    }
                }
            }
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

    @Test
    fun trafficSafetyGame_enforcesIndianCarAndPedestrianSignalRules() {
        // Indian Car Signal (no pedestrian signal): RED stops cars -> cross; YELLOW/GREEN -> wait
        assertTrue(TrafficSignalState.CAR_RED.carsStopped)
        assertTrue(TrafficSignalState.CAR_RED.safeToCross)
        assertFalse(TrafficSignalState.CAR_YELLOW.carsStopped)
        assertFalse(TrafficSignalState.CAR_YELLOW.safeToCross)
        assertFalse(TrafficSignalState.CAR_GREEN.carsStopped)
        assertFalse(TrafficSignalState.CAR_GREEN.safeToCross)

        // Indian Pedestrian Human Signal: 2 states only (no yellow); RED standing -> wait; GREEN walking -> cross
        assertFalse(TrafficSignalState.HUMAN_RED.carsStopped)
        assertFalse(TrafficSignalState.HUMAN_RED.safeToCross)
        assertTrue(TrafficSignalState.HUMAN_GREEN.carsStopped)
        assertTrue(TrafficSignalState.HUMAN_GREEN.safeToCross)

        assertEquals(3, TrafficSignalState.statesFor(TrafficSignalType.CAR_SIGNAL).size)
        assertEquals(2, TrafficSignalState.statesFor(TrafficSignalType.HUMAN_SIGNAL).size)

        val rounds = TrafficSafetyGame(Random(42)).generateQuizRounds()
        assertEquals(TRAFFIC_ROUNDS, rounds.size)
        assertTrue(rounds.any { it.signalType == TrafficSignalType.CAR_SIGNAL })
        assertTrue(rounds.any { it.signalType == TrafficSignalType.HUMAN_SIGNAL })
        assertTrue(rounds.any { it.safeToCross })
        assertTrue(rounds.any { !it.safeToCross })

        // Indian Yellow light: cars speed up faster than normal green and pedestrian must NEVER cross
        assertTrue(TrafficSignalState.CAR_YELLOW.carSpeedMultiplier > TrafficSignalState.CAR_GREEN.carSpeedMultiplier)
        assertTrue(TrafficSignalState.CAR_GREEN.carSpeedMultiplier > 0f)
        assertTrue(TrafficSignalState.HUMAN_RED.carSpeedMultiplier > 0f)
        assertEquals(0f, TrafficSignalState.CAR_RED.carSpeedMultiplier, 0.0001f)
        assertEquals(0f, TrafficSignalState.HUMAN_GREEN.carSpeedMultiplier, 0.0001f)

        // Every signal state has its own specific wrong-answer feedback resource
        val feedbackIds = TrafficSignalState.entries.map { it.wrongAnswerFeedbackRes }.toSet()
        assertEquals(TrafficSignalState.entries.size, feedbackIds.size)
    }

    @Test
    fun trafficSafetyCrossingPhase_neverCrossesOnUnsafeAndLooksBeforeCrossing() {
        val unsafeStates = listOf(
            TrafficSignalState.CAR_YELLOW,
            TrafficSignalState.CAR_GREEN,
            TrafficSignalState.HUMAN_RED
        )
        unsafeStates.forEach { unsafe ->
            assertFalse(unsafe.safeToCross)
            assertEquals(
                TrafficCrossingPhase.WAITING_DO_NOT_CROSS,
                unsafe.initialCrossingPhase(shouldCross = true)
            )
            assertEquals(
                TrafficCrossingPhase.WAITING_DO_NOT_CROSS,
                unsafe.initialCrossingPhase(shouldCross = false)
            )
        }

        val safeStates = listOf(
            TrafficSignalState.CAR_RED,
            TrafficSignalState.HUMAN_GREEN
        )
        safeStates.forEach { safe ->
            assertTrue(safe.safeToCross)
            assertEquals(
                TrafficCrossingPhase.LOOK_LEFT,
                safe.initialCrossingPhase(shouldCross = true)
            )
            assertEquals(
                TrafficCrossingPhase.WAITING_DO_NOT_CROSS,
                safe.initialCrossingPhase(shouldCross = false)
            )
        }

        // Child must stay strictly at 0f (behind curb) during WAITING_DO_NOT_CROSS, LOOK_LEFT, and LOOK_RIGHT
        assertEquals(0f, TrafficCrossingPhase.WAITING_DO_NOT_CROSS.effectiveWalkProgress(1f), 0.0001f)
        assertEquals(0f, TrafficCrossingPhase.LOOK_LEFT.effectiveWalkProgress(1f), 0.0001f)
        assertEquals(0f, TrafficCrossingPhase.LOOK_RIGHT.effectiveWalkProgress(1f), 0.0001f)
        assertEquals(0.45f, TrafficCrossingPhase.CROSSING.effectiveWalkProgress(0.45f), 0.0001f)
        assertEquals(1f, TrafficCrossingPhase.ARRIVED.effectiveWalkProgress(0f), 0.0001f)
    }

    @Test
    fun studentIdCard_handlesEmptyDefaultsDialSanitizationAndSpokenSummary() {
        val empty = StudentIdCard()
        assertFalse(empty.hasAnyDetails())
        assertEquals("", empty.sanitizedPhoneForDial())
        assertEquals("", empty.buildSpokenDetails())

        val filled = StudentIdCard(
            studentName = "  Aarav Sen  ",
            guardianName = "  Rina Sen ",
            phone = "+91 98765-43210",
            address = "Salt Lake, Kolkata",
            photoPath = "/data/id_photo.webp",
            nameAudioPath = "/data/id_name.m4a"
        )
        assertTrue(filled.hasAnyDetails())
        assertEquals("+919876543210", filled.sanitizedPhoneForDial())
        assertEquals(
            "Aarav Sen. Rina Sen. +91 98765-43210. Salt Lake, Kolkata",
            filled.buildSpokenDetails(includeStudentName = true)
        )
        assertEquals(
            "Rina Sen. +91 98765-43210. Salt Lake, Kolkata",
            filled.buildSpokenDetails(includeStudentName = false)
        )
    }

    @Test
    fun paintHistory_supportsUndoReversibleClearDoubleClearAndCap() {
        val history = PaintHistory<Int>(maxUndoStrokes = 5)
        assertFalse(history.canUndo)
        assertFalse(history.canClear)

        history.addStroke(1)
        history.addStroke(2)
        history.addStroke(3)
        assertTrue(history.canUndo)
        assertTrue(history.canClear)

        // Normal LIFO undo
        assertTrue(history.undo())
        assertEquals(listOf(1, 2), history.strokes)

        // Clear saves snapshot and keeps Undo available
        assertTrue(history.clear())
        assertTrue(history.strokes.isEmpty())
        assertFalse(history.canClear)
        assertTrue(history.canUndo)
        assertTrue(history.isRestoringClearOnNextUndo)

        // Accidental second Clear must NOT clobber the snapshot
        assertFalse(history.clear())
        assertTrue(history.canUndo)
        assertTrue(history.isRestoringClearOnNextUndo)

        // Undo immediately restores pre-clear strokes
        assertTrue(history.undo())
        assertEquals(listOf(1, 2), history.strokes)
        assertFalse(history.isRestoringClearOnNextUndo)

        // Starting a new stroke after Clear discards the old snapshot
        assertTrue(history.clear())
        history.addStroke(99)
        assertEquals(listOf(99), history.strokes)
        assertTrue(history.undo())
        assertTrue(history.strokes.isEmpty())
        assertFalse(history.canUndo)

        // Bounded history evicts oldest strokes to protect RAM on cheap phones
        val evicted = mutableListOf<Int>()
        for (i in 1..8) {
            history.addStroke(i) { evicted.add(it) }
        }
        assertEquals(5, history.strokes.size)
        assertEquals(listOf(4, 5, 6, 7, 8), history.strokes)
        assertEquals(listOf(1, 2, 3), evicted)
    }

    @Test
    fun paintHistory_eraserSkipsBlankCanvasPreservesClearUndoAndUndoesEraseStrokes() {
        val history = PaintHistory<String>(maxUndoStrokes = 5)

        // Zero-point strokes are never committed
        assertFalse(shouldCommitStroke(pointCount = 0, isEraser = false, hasCanvasContent = false))
        assertFalse(shouldCommitStroke(pointCount = 0, isEraser = true, hasCanvasContent = true))

        // Rubber on a blank canvas is ignored so Undo/Clear stay disabled
        assertFalse(shouldCommitStroke(pointCount = 5, isEraser = true, hasCanvasContent = history.canClear))
        assertTrue(shouldCommitStroke(pointCount = 5, isEraser = false, hasCanvasContent = history.canClear))

        // Paint stroke, then erase stroke -> Undo removes the erase stroke first
        history.addStroke("paint_red")
        assertTrue(shouldCommitStroke(pointCount = 5, isEraser = true, hasCanvasContent = history.canClear))
        history.addStroke("eraser_1")
        assertEquals(listOf("paint_red", "eraser_1"), history.strokes)
        assertTrue(history.undo())
        assertEquals(listOf("paint_red"), history.strokes)

        // Clear saves snapshot; accidental rubber drag on cleared canvas must NOT clobber Undo-Clear
        assertTrue(history.clear())
        assertTrue(history.isRestoringClearOnNextUndo)
        assertFalse(history.canClear)
        assertFalse(shouldCommitStroke(pointCount = 5, isEraser = true, hasCanvasContent = history.canClear))
        assertTrue(history.isRestoringClearOnNextUndo)
        assertTrue(history.undo())
        assertEquals(listOf("paint_red"), history.strokes)

        // Clear succeeds when only external overflow bitmap content exists and Undo remains available
        assertTrue(history.undo())
        assertTrue(history.strokes.isEmpty())
        assertFalse(history.clear())
        assertTrue(history.clear(hasExternalContent = true))
        assertTrue(history.isRestoringClearOnNextUndo)
        assertTrue(history.undo())
        assertFalse(history.isRestoringClearOnNextUndo)
    }

    @Test
    fun autoFitWordBreak_acceptsSpacesAndHyphensAndRejectsMidWordBengaliSplits() {
        val daily = "রোজকার কাজকর্ম"
        val dailySpace = daily.indexOf(' ')
        assertTrue(isNaturalWordBreak(daily, dailySpace))
        assertTrue(isNaturalWordBreak(daily, dailySpace + 1))
        assertFalse(isNaturalWordBreak(daily, dailySpace - 2))
        assertFalse(isNaturalWordBreak(daily, dailySpace + 3))

        val idCard = "আমার আইডি কার্ড"
        val firstSpace = idCard.indexOf(' ')
        val secondSpace = idCard.lastIndexOf(' ')
        assertTrue(isNaturalWordBreak(idCard, firstSpace + 1))
        assertTrue(isNaturalWordBreak(idCard, secondSpace + 1))
        assertFalse(isNaturalWordBreak(idCard, secondSpace + 3))

        val hyphenated = "ফল-সবজি"
        val hyphenIdx = hyphenated.indexOf('-')
        assertTrue(isNaturalWordBreak(hyphenated, hyphenIdx + 1))
        assertFalse(isNaturalWordBreak(hyphenated, hyphenIdx))

        val timer = "ভিজ্যুয়াল টাইমার"
        assertFalse(isNaturalWordBreak(timer, 4))
        assertTrue(isNaturalWordBreak(timer, timer.indexOf(' ') + 1))
    }

    @Test
    fun videoAudioLanguageSelection_prioritizesSelectedRegionalTrackWithEnglishFallback() {
        assertEquals(listOf("en", "eng"), preferredAudioLanguageCodesFor("en"))
        assertEquals(listOf("bn", "ben", "en", "eng"), preferredAudioLanguageCodesFor("bn"))
        assertEquals(listOf("hi", "hin", "en", "eng"), preferredAudioLanguageCodesFor("hi"))
        assertEquals(listOf("en", "eng"), preferredAudioLanguageCodesFor("unknown"))
    }

    @Test
    fun voiceAssets_haveCompleteParityAcrossEnglishBengaliAndHindi() {
        val voicesRoot = listOf(
            File("src/main/assets/media/voices"),
            File("app/src/main/assets/media/voices")
        ).firstOrNull { it.isDirectory }
        assertNotNull("Expected voices assets directory to exist", voicesRoot)
        val root = voicesRoot!!

        fun listMp3s(lang: String): Map<String, Long> {
            val dir = File(root, lang)
            assertTrue("Missing voice directory for $lang", dir.isDirectory)
            return dir.listFiles { f -> f.isFile && f.name.endsWith(".mp3") }
                .orEmpty()
                .associate { it.name to it.length() }
        }

        val en = listMp3s("en")
        val bn = listMp3s("bn")
        val hi = listMp3s("hi")

        assertTrue("Expected at least 217 voice clips per language, got ${en.size}", en.size >= 217)
        assertEquals("English and Bengali voice packs must have exact 1-to-1 parity", en.keys, bn.keys)
        assertEquals("English and Hindi voice packs must have exact 1-to-1 parity", en.keys, hi.keys)

        listOf("en" to en, "bn" to bn, "hi" to hi).forEach { (lang, files) ->
            files.forEach { (name, size) ->
                assertTrue("Voice file $lang/$name must be non-empty (>500 bytes), was $size", size > 500L)
            }
        }

        val requiredKeys = buildList {
            // Traffic Safety (10)
            addAll(
                listOf(
                    "traffic_car_red_speak", "traffic_car_yellow_speak", "traffic_car_green_speak",
                    "traffic_human_red_speak", "traffic_human_green_speak",
                    "traffic_wrong_car_red", "traffic_wrong_car_yellow", "traffic_wrong_car_green",
                    "traffic_wrong_human_red", "traffic_wrong_human_green"
                )
            )
            // Indian Money Shop Game (28 catalog + 7 change celebrations)
            addAll(IndianMoneyShopGame().allCatalogQuestions().map { it.voiceKey })
            addAll(listOf(5, 10, 20, 25, 30, 40, 50).map { "money_change_great_$it" })
            // Analog Clock Learning (9)
            addAll((0..8).map { "clock_moment_$it" })
            // Time Detective (7)
            addAll(
                listOf(
                    "time_detective_wake_up", "time_detective_brush_teeth", "time_detective_wear_id",
                    "time_detective_go_to_school", "time_detective_eat_lunch",
                    "time_detective_play", "time_detective_sleep"
                )
            )
            // Finger Paint (15)
            addAll(
                listOf(
                    "paint_color_red", "paint_color_orange", "paint_color_yellow",
                    "paint_color_green", "paint_color_blue", "paint_color_purple",
                    "paint_color_pink", "paint_color_brown", "paint_color_rainbow",
                    "paint_guide_none", "paint_guide_star", "paint_guide_flower",
                    "paint_guide_fish", "paint_guide_sun", "paint_guide_smiley"
                )
            )
            // Shared Retry & Empty ID Hint (2)
            add("try_again_gentle")
            add("id_not_set_hint")
        }

        requiredKeys.forEach { key ->
            val file = "$key.mp3"
            assertTrue("Missing voices/en/$file", file in en)
            assertTrue("Missing voices/bn/$file", file in bn)
            assertTrue("Missing voices/hi/$file", file in hi)
        }
    }
}
