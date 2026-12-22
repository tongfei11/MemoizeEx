package net.wastu.memoize.ui

import org.junit.Assert.assertEquals
import org.junit.Test

class NoteGridLayoutTest {
    @Test fun autoColumnsScaleWithScreenWidthAndFontSize() {
        assertEquals(1, autoNoteGridColumns(240f, 1f))
        assertEquals(2, autoNoteGridColumns(360f, 1f))
        assertEquals(2, autoNoteGridColumns(384f, 1f))
        assertEquals(1, autoNoteGridColumns(384f, 2f))
        assertEquals(3, autoNoteGridColumns(600f, 1f))
        assertEquals(4, autoNoteGridColumns(720f, 1f))
        assertEquals(5, autoNoteGridColumns(900f, 1f))
        assertEquals(6, autoNoteGridColumns(1_200f, 1f))
        assertEquals(2, autoNoteGridColumns(840f, 2f))
    }
}
