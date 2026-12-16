package com.coredumped.project.features.learning.flashcards

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.ui.graphics.Color
import com.coredumped.project.R

enum class FlashCardDeckType {
    ALPHABETS,
    NATIVE_ALPHABETS,
    FRUITS,
    ANIMALS,
    STATIONERY,
    VEHICLES,
    DAYS,
    NUMBERS,
    SHAPES
}

data class FlashCardItem(
    @StringRes val labelRes: Int? = null,
    val directText: String? = null,
    val subText: String? = null,
    @StringRes val subTextRes: Int? = null,
    @StringRes val speakRes: Int? = null,
    @DrawableRes val imageResId: Int? = null,
    val audioAssetPath: String? = null,
    val numberQuantity: Int? = null,
    val dayIndex: Int? = null
)

object FlashCardDeckData {

    val cardBackgroundColors = listOf(
        Color(0xFFFFF3E0),
        Color(0xFFE3F2FD),
        Color(0xFFE8F5E9),
        Color(0xFFFCE4EC),
        Color(0xFFF9FBE7),
        Color(0xFFEDE7F6)
    )

    val vibrantAccentColors = listOf(
        Color(0xFFE53935),
        Color(0xFFD81B60),
        Color(0xFF8E24AA),
        Color(0xFF5E35B1),
        Color(0xFF3949AB),
        Color(0xFF1E88E5),
        Color(0xFF00897B),
        Color(0xFF43A047),
        Color(0xFFEF6C00),
        Color(0xFF0288D1)
    )

    val numberWordResources = listOf(
        R.string.number_word_1,
        R.string.number_word_2,
        R.string.number_word_3,
        R.string.number_word_4,
        R.string.number_word_5,
        R.string.number_word_6,
        R.string.number_word_7,
        R.string.number_word_8,
        R.string.number_word_9,
        R.string.number_word_10
    )

    fun getCards(type: FlashCardDeckType): List<FlashCardItem> = when (type) {
        FlashCardDeckType.ALPHABETS -> listOf(
            FlashCardItem(directText = "A", subText = "A  a", imageResId = R.drawable.a, audioAssetPath = "a.mp3"),
            FlashCardItem(directText = "B", subText = "B  b", imageResId = R.drawable.b, audioAssetPath = "b.mp3"),
            FlashCardItem(directText = "C", subText = "C  c", imageResId = R.drawable.c, audioAssetPath = "c.mp3"),
            FlashCardItem(directText = "D", subText = "D  d", imageResId = R.drawable.d, audioAssetPath = "d.mp3"),
            FlashCardItem(directText = "E", subText = "E  e", imageResId = R.drawable.e, audioAssetPath = "e.mp3"),
            FlashCardItem(directText = "F", subText = "F  f", imageResId = R.drawable.f, audioAssetPath = "f.mp3"),
            FlashCardItem(directText = "G", subText = "G  g", imageResId = R.drawable.g, audioAssetPath = "g.mp3"),
            FlashCardItem(directText = "H", subText = "H  h", imageResId = R.drawable.h, audioAssetPath = "h.mp3"),
            FlashCardItem(directText = "I", subText = "I  i", imageResId = R.drawable.i, audioAssetPath = "i.mp3"),
            FlashCardItem(directText = "J", subText = "J  j", imageResId = R.drawable.j, audioAssetPath = "j.mp3"),
            FlashCardItem(directText = "K", subText = "K  k", imageResId = R.drawable.k, audioAssetPath = "k.mp3"),
            FlashCardItem(directText = "L", subText = "L  l", imageResId = R.drawable.l, audioAssetPath = "l.mp3"),
            FlashCardItem(directText = "M", subText = "M  m", imageResId = R.drawable.m, audioAssetPath = "m.mp3"),
            FlashCardItem(directText = "N", subText = "N  n", imageResId = R.drawable.n, audioAssetPath = "n.mp3"),
            FlashCardItem(directText = "O", subText = "O  o", imageResId = R.drawable.o, audioAssetPath = "o.mp3"),
            FlashCardItem(directText = "P", subText = "P  p", imageResId = R.drawable.p, audioAssetPath = "p.mp3"),
            FlashCardItem(directText = "Q", subText = "Q  q", imageResId = R.drawable.q, audioAssetPath = "q.mp3"),
            FlashCardItem(directText = "R", subText = "R  r", imageResId = R.drawable.r, audioAssetPath = "r.mp3"),
            FlashCardItem(directText = "S", subText = "S  s", imageResId = R.drawable.s, audioAssetPath = "s.mp3"),
            FlashCardItem(directText = "T", subText = "T  t", imageResId = R.drawable.t, audioAssetPath = "t.mp3"),
            FlashCardItem(directText = "U", subText = "U  u", imageResId = R.drawable.u, audioAssetPath = "u.mp3"),
            FlashCardItem(directText = "V", subText = "V  v", imageResId = R.drawable.v, audioAssetPath = "v.mp3"),
            FlashCardItem(directText = "W", subText = "W  w", imageResId = R.drawable.w, audioAssetPath = "w.mp3"),
            FlashCardItem(directText = "X", subText = "X  x", imageResId = R.drawable.x, audioAssetPath = "x.mp3"),
            FlashCardItem(directText = "Y", subText = "Y  y", imageResId = R.drawable.y, audioAssetPath = "y.mp3"),
            FlashCardItem(directText = "Z", subText = "Z  z", imageResId = R.drawable.z, audioAssetPath = "z.mp3")
        )

        FlashCardDeckType.NATIVE_ALPHABETS -> listOf(
            FlashCardItem(labelRes = R.string.native_char_01, subTextRes = R.string.native_word_01, speakRes = R.string.native_speak_01),
            FlashCardItem(labelRes = R.string.native_char_02, subTextRes = R.string.native_word_02, speakRes = R.string.native_speak_02),
            FlashCardItem(labelRes = R.string.native_char_03, subTextRes = R.string.native_word_03, speakRes = R.string.native_speak_03),
            FlashCardItem(labelRes = R.string.native_char_04, subTextRes = R.string.native_word_04, speakRes = R.string.native_speak_04),
            FlashCardItem(labelRes = R.string.native_char_05, subTextRes = R.string.native_word_05, speakRes = R.string.native_speak_05),
            FlashCardItem(labelRes = R.string.native_char_06, subTextRes = R.string.native_word_06, speakRes = R.string.native_speak_06),
            FlashCardItem(labelRes = R.string.native_char_07, subTextRes = R.string.native_word_07, speakRes = R.string.native_speak_07),
            FlashCardItem(labelRes = R.string.native_char_08, subTextRes = R.string.native_word_08, speakRes = R.string.native_speak_08),
            FlashCardItem(labelRes = R.string.native_char_09, subTextRes = R.string.native_word_09, speakRes = R.string.native_speak_09),
            FlashCardItem(labelRes = R.string.native_char_10, subTextRes = R.string.native_word_10, speakRes = R.string.native_speak_10),
            FlashCardItem(labelRes = R.string.native_char_11, subTextRes = R.string.native_word_11, speakRes = R.string.native_speak_11),
            FlashCardItem(labelRes = R.string.native_char_12, subTextRes = R.string.native_word_12, speakRes = R.string.native_speak_12),
            FlashCardItem(labelRes = R.string.native_char_13, subTextRes = R.string.native_word_13, speakRes = R.string.native_speak_13),
            FlashCardItem(labelRes = R.string.native_char_14, subTextRes = R.string.native_word_14, speakRes = R.string.native_speak_14),
            FlashCardItem(labelRes = R.string.native_char_15, subTextRes = R.string.native_word_15, speakRes = R.string.native_speak_15),
            FlashCardItem(labelRes = R.string.native_char_16, subTextRes = R.string.native_word_16, speakRes = R.string.native_speak_16),
            FlashCardItem(labelRes = R.string.native_char_17, subTextRes = R.string.native_word_17, speakRes = R.string.native_speak_17),
            FlashCardItem(labelRes = R.string.native_char_18, subTextRes = R.string.native_word_18, speakRes = R.string.native_speak_18),
            FlashCardItem(labelRes = R.string.native_char_19, subTextRes = R.string.native_word_19, speakRes = R.string.native_speak_19),
            FlashCardItem(labelRes = R.string.native_char_20, subTextRes = R.string.native_word_20, speakRes = R.string.native_speak_20),
            FlashCardItem(labelRes = R.string.native_char_21, subTextRes = R.string.native_word_21, speakRes = R.string.native_speak_21),
            FlashCardItem(labelRes = R.string.native_char_22, subTextRes = R.string.native_word_22, speakRes = R.string.native_speak_22),
            FlashCardItem(labelRes = R.string.native_char_23, subTextRes = R.string.native_word_23, speakRes = R.string.native_speak_23),
            FlashCardItem(labelRes = R.string.native_char_24, subTextRes = R.string.native_word_24, speakRes = R.string.native_speak_24)
        )

        FlashCardDeckType.FRUITS -> listOf(
            FlashCardItem(labelRes = R.string.flashcards_apple, imageResId = R.drawable.apple, audioAssetPath = "apple_en_us_2.mp3"),
            FlashCardItem(labelRes = R.string.flashcards_banana, imageResId = R.drawable.banana, audioAssetPath = "banana_en_us_2.mp3"),
            FlashCardItem(labelRes = R.string.flashcards_mango, imageResId = R.drawable.mango, audioAssetPath = "mango_en_us_2.mp3"),
            FlashCardItem(labelRes = R.string.flashcards_orange, imageResId = R.drawable.orange, audioAssetPath = "orange_en_us_2.mp3"),
            FlashCardItem(labelRes = R.string.flashcards_potato, imageResId = R.drawable.potato, audioAssetPath = "potato_en_us_1.mp3"),
            FlashCardItem(labelRes = R.string.flashcards_carrot, imageResId = R.drawable.carrot, audioAssetPath = "carrot_en_us_2.mp3")
        )

        FlashCardDeckType.ANIMALS -> listOf(
            FlashCardItem(labelRes = R.string.flashcards_lion, imageResId = R.drawable.lion, audioAssetPath = "lion_en_us_1.mp3"),
            FlashCardItem(labelRes = R.string.flashcards_tiger, imageResId = R.drawable.tiger, audioAssetPath = "tiger_en_us_1.mp3"),
            FlashCardItem(labelRes = R.string.flashcards_elephant, imageResId = R.drawable.elephant, audioAssetPath = "elephant_en_us_1.mp3"),
            FlashCardItem(labelRes = R.string.flashcards_dog, imageResId = R.drawable.dog, audioAssetPath = "dog_en_us_1.mp3"),
            FlashCardItem(labelRes = R.string.flashcards_cat, imageResId = R.drawable.cat, audioAssetPath = "cat00001.mp3"),
            FlashCardItem(labelRes = R.string.flashcards_parrot, imageResId = R.drawable.parrot, audioAssetPath = "parrot_en_us_2.mp3")
        )

        FlashCardDeckType.STATIONERY -> listOf(
            FlashCardItem(labelRes = R.string.flashcards_pencil, imageResId = R.drawable.pencil, audioAssetPath = "pencil_en_us_1.mp3"),
            FlashCardItem(labelRes = R.string.flashcards_eraser, imageResId = R.drawable.eraser, audioAssetPath = "eraser_en_us_1.mp3"),
            FlashCardItem(labelRes = R.string.flashcards_sharpener, imageResId = R.drawable.sharpener, audioAssetPath = "sharpener_en_us_1.mp3"),
            FlashCardItem(labelRes = R.string.flashcards_notebook, imageResId = R.drawable.notebook, audioAssetPath = "notebook_en_us_1.mp3"),
            FlashCardItem(labelRes = R.string.flashcards_scale, imageResId = R.drawable.scale, audioAssetPath = "scale_en_us_1.mp3"),
            FlashCardItem(labelRes = R.string.flashcards_scissors, imageResId = R.drawable.scissors, audioAssetPath = "scissors_en_us_1.mp3")
        )

        FlashCardDeckType.VEHICLES -> listOf(
            FlashCardItem(labelRes = R.string.flashcards_car, imageResId = R.drawable.car, audioAssetPath = "car00001.mp3"),
            FlashCardItem(labelRes = R.string.flashcards_bus, imageResId = R.drawable.bus, audioAssetPath = "bus_en_us_1.mp3"),
            FlashCardItem(labelRes = R.string.flashcards_bicycle, imageResId = R.drawable.cycle, audioAssetPath = "cycle_en_us_1.mp3"),
            FlashCardItem(labelRes = R.string.flashcards_bike, imageResId = R.drawable.bike, audioAssetPath = "bike_en_us_1.mp3"),
            FlashCardItem(labelRes = R.string.flashcards_train, imageResId = R.drawable.train, audioAssetPath = "train_en_us_1.mp3"),
            FlashCardItem(labelRes = R.string.flashcards_auto, imageResId = R.drawable.auto, audioAssetPath = "auto_en_us_2.mp3")
        )

        FlashCardDeckType.DAYS -> listOf(
            FlashCardItem(labelRes = R.string.flashcards_sunday, audioAssetPath = "sunday_en_us_1.mp3", dayIndex = 0),
            FlashCardItem(labelRes = R.string.flashcards_monday, audioAssetPath = "monday_en_us_1.mp3", dayIndex = 1),
            FlashCardItem(labelRes = R.string.flashcards_tuesday, audioAssetPath = "tuesday_en_in_1.mp3", dayIndex = 2),
            FlashCardItem(labelRes = R.string.flashcards_wednesday, audioAssetPath = "wednesday_en_in_1.mp3", dayIndex = 3),
            FlashCardItem(labelRes = R.string.flashcards_thursday, audioAssetPath = "thursday_en_in_1.mp3", dayIndex = 4),
            FlashCardItem(labelRes = R.string.flashcards_friday, audioAssetPath = "friday_en_in_1.mp3", dayIndex = 5),
            FlashCardItem(labelRes = R.string.flashcards_saturday, audioAssetPath = "saturday_en_in_1.mp3", dayIndex = 6)
        )

        FlashCardDeckType.NUMBERS -> listOf(
            FlashCardItem(labelRes = R.string.number_word_1, directText = "1", audioAssetPath = "one.mp3", numberQuantity = 1),
            FlashCardItem(labelRes = R.string.number_word_2, directText = "2", audioAssetPath = "two.mp3", numberQuantity = 2),
            FlashCardItem(labelRes = R.string.number_word_3, directText = "3", audioAssetPath = "three.mp3", numberQuantity = 3),
            FlashCardItem(labelRes = R.string.number_word_4, directText = "4", audioAssetPath = "four.mp3", numberQuantity = 4),
            FlashCardItem(labelRes = R.string.number_word_5, directText = "5", audioAssetPath = "five.mp3", numberQuantity = 5),
            FlashCardItem(labelRes = R.string.number_word_6, directText = "6", audioAssetPath = "six.mp3", numberQuantity = 6),
            FlashCardItem(labelRes = R.string.number_word_7, directText = "7", audioAssetPath = "seven.mp3", numberQuantity = 7),
            FlashCardItem(labelRes = R.string.number_word_8, directText = "8", audioAssetPath = "eight.mp3", numberQuantity = 8),
            FlashCardItem(labelRes = R.string.number_word_9, directText = "9", audioAssetPath = "nine.mp3", numberQuantity = 9),
            FlashCardItem(labelRes = R.string.number_word_10, directText = "10", audioAssetPath = "ten.mp3", numberQuantity = 10)
        )

        FlashCardDeckType.SHAPES -> listOf(
            FlashCardItem(labelRes = R.string.flashcards_circle, imageResId = R.drawable.circle, audioAssetPath = "circle.mp3"),
            FlashCardItem(labelRes = R.string.flashcards_square, imageResId = R.drawable.square, audioAssetPath = "square.mp3"),
            FlashCardItem(labelRes = R.string.flashcards_rectangle, imageResId = R.drawable.rectangle, audioAssetPath = "rectangle.mp3"),
            FlashCardItem(labelRes = R.string.flashcards_triangle, imageResId = R.drawable.triangle, audioAssetPath = "triangle.mp3")
        )
    }
}
