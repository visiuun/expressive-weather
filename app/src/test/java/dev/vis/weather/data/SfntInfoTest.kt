package dev.vis.weather.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.nio.ByteBuffer

class SfntInfoTest {
    /** A font file with only the table that lists the axes: name, lowest and highest value. */
    private fun font(vararg axes: Triple<String, Int, Int>): ByteBuffer {
        val b = ByteBuffer.allocate(12 + 16 + 16 + axes.size * 20)
        b.putInt(0x00010000).putShort(1).putShort(0).putShort(0).putShort(0)
        b.put("fvar".toByteArray()).putInt(0).putInt(28).putInt(16 + axes.size * 20)
        b.putShort(1).putShort(0).putShort(16).putShort(2).putShort(axes.size.toShort()).putShort(20).putShort(0).putShort(0)
        axes.forEach { (tag, min, max) ->
            b.put(tag.toByteArray()).putInt(min shl 16).putInt(min shl 16).putInt(max shl 16).putShort(0).putShort(0)
        }
        b.flip()
        return b
    }

    @Test fun `reads the weights of a variable font`() {
        assertEquals(100..900, SfntInfo.weights(font(Triple("wdth", 75, 125), Triple("wght", 100, 900))))
    }

    @Test fun `other fonts have one weight`() {
        assertNull(SfntInfo.weights(font(Triple("wdth", 75, 125))))
        assertNull(SfntInfo.weights(ByteBuffer.wrap(ByteArray(40))))
        assertNull(SfntInfo.weights(ByteBuffer.wrap(ByteArray(3))))
    }

    @Test fun `tells fonts from other files`() {
        assertTrue(SfntInfo.isFont(font().array()))
        assertTrue(SfntInfo.isFont("OTTO".toByteArray() + ByteArray(20)))
        assertFalse(SfntInfo.isFont("wOF2".toByteArray() + ByteArray(20)))
        assertFalse(SfntInfo.isFont("ttcf".toByteArray() + ByteArray(20)))
        assertFalse(SfntInfo.isFont("PK".toByteArray()))
    }
}
