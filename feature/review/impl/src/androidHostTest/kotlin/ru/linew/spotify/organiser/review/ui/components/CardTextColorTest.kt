package ru.linew.spotify.organiser.review.ui.components

import androidx.compose.ui.graphics.Color
import kotlin.test.Test
import kotlin.test.assertEquals

class CardTextColorTest {
    @Test
    fun textTurnsBlackAtPerceptualLightnessEighty() {
        assertEquals(Color.White, cardTextColor(Color(0xFFC6C6C6)))
        assertEquals(Color.Black, cardTextColor(Color(0xFFC7C7C7)))
        assertEquals(Color.White, cardTextColor(Color.Blue))
        assertEquals(Color.Black, cardTextColor(Color.Yellow))
    }
}
