package com.galerie.data.repository

import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class RenameTest {
    @Test
    fun `keeps the extension`() {
        assertEquals("Beach.jpg", renamed("IMG_1.jpg", "Beach"))
        assertEquals("Beach.jpg", renamed("IMG_1.jpg", " Beach.jpg "))
        assertEquals("Beach.png.jpg", renamed("IMG_1.jpg", "Beach.png"))
        assertEquals("Beach", renamed("IMG_1", "Beach"))
    }

    @Test
    fun `replaces characters that are not allowed`() {
        assertEquals("a_b_c.jpg", renamed("IMG_1.jpg", "a/b:c"))
    }

    @Test
    fun `refuses an empty name`() {
        assertThrows(IllegalArgumentException::class.java) { renamed("IMG_1.jpg", " .jpg") }
    }
}
