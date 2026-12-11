package io.github.roggzuay.ondalune

import io.github.roggzuay.ondalune.audio.SourceRingBuffer
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class SourceRingBufferTest {

    /** Stereo frames whose left sample is the song frame and right is its negative. */
    private fun frames(first: Long, count: Int): FloatArray {
        val out = FloatArray(count * 2)
        for (i in 0 until count) {
            out[i * 2] = (first + i).toFloat()
            out[i * 2 + 1] = -(first + i).toFloat()
        }
        return out
    }

    @Test
    fun readsBackWhatWasWritten() {
        val ring = SourceRingBuffer(capacityFrames = 16)
        ring.write(frames(100, 8), 8, 100)

        val dest = FloatArray(8 * 2)
        val copied = ring.read(100, dest, 8)

        assertEquals(8, copied)
        assertArrayEquals(frames(100, 8), dest, 0f)
        assertEquals(100L, ring.oldestSongFrame())
        assertEquals(108L, ring.newestSongFrameExclusive())
    }

    @Test
    fun evictedRangeReturnsZero() {
        val ring = SourceRingBuffer(capacityFrames = 8)
        ring.write(frames(0, 8), 8, 0)
        ring.write(frames(8, 4), 4, 8)

        // Frames 0..3 were overwritten; oldest retained is 4.
        assertEquals(4L, ring.oldestSongFrame())
        assertEquals(12L, ring.newestSongFrameExclusive())
        val dest = FloatArray(4 * 2)
        assertEquals(0, ring.read(0, dest, 4))
        assertEquals(0, ring.read(3, dest, 4))
        assertEquals(4, ring.read(4, dest, 4))
        assertArrayEquals(frames(4, 4), dest, 0f)
    }

    @Test
    fun readAcrossWrapIsContiguous() {
        val ring = SourceRingBuffer(capacityFrames = 8)
        ring.write(frames(0, 6), 6, 0)
        // This write wraps the physical end of the buffer.
        ring.write(frames(6, 5), 5, 6)

        assertEquals(3L, ring.oldestSongFrame())
        val dest = FloatArray(8 * 2)
        val copied = ring.read(3, dest, 8)

        assertEquals(8, copied)
        assertArrayEquals(frames(3, 8), dest, 0f)
    }

    @Test
    fun nonContiguousWriteClears() {
        val ring = SourceRingBuffer(capacityFrames = 16)
        ring.write(frames(0, 8), 8, 0)
        // A seek: the next block does not continue at frame 8.
        ring.write(frames(1000, 4), 4, 1000)

        assertEquals(1000L, ring.oldestSongFrame())
        assertEquals(1004L, ring.newestSongFrameExclusive())
        val dest = FloatArray(8 * 2)
        assertEquals(0, ring.read(0, dest, 8))
        assertEquals(4, ring.read(1000, dest, 8))
        assertArrayEquals(frames(1000, 4), dest.copyOf(4 * 2), 0f)
    }

    @Test
    fun clearForgetsEverything() {
        val ring = SourceRingBuffer(capacityFrames = 16)
        assertNull(ring.oldestSongFrame())
        assertNull(ring.newestSongFrameExclusive())

        ring.write(frames(0, 8), 8, 0)
        ring.clear()

        assertNull(ring.oldestSongFrame())
        assertNull(ring.newestSongFrameExclusive())
        assertEquals(0, ring.read(0, FloatArray(16), 8))

        // Usable again after clearing, at any position.
        ring.write(frames(50, 2), 2, 50)
        assertEquals(50L, ring.oldestSongFrame())
        assertEquals(52L, ring.newestSongFrameExclusive())
    }

    @Test
    fun partialReadAtNewestEdgeReturnsAvailableFrames() {
        val ring = SourceRingBuffer(capacityFrames = 16)
        ring.write(frames(0, 6), 6, 0)

        val dest = FloatArray(10 * 2)
        val copied = ring.read(4, dest, 10)

        assertEquals(2, copied)
        assertArrayEquals(frames(4, 2), dest.copyOf(2 * 2), 0f)
        // At or past the newest edge there is nothing to read.
        assertEquals(0, ring.read(6, dest, 10))
        assertEquals(0, ring.read(99, dest, 10))
    }

    @Test
    fun oversizedWriteKeepsOnlyTheLastCapacityFrames() {
        val ring = SourceRingBuffer(capacityFrames = 4)
        ring.write(frames(10, 10), 10, 10)

        assertEquals(16L, ring.oldestSongFrame())
        assertEquals(20L, ring.newestSongFrameExclusive())
        val dest = FloatArray(4 * 2)
        assertEquals(4, ring.read(16, dest, 4))
        assertArrayEquals(frames(16, 4), dest, 0f)
    }

    @Test
    fun readsIntoTheMiddleOfDest() {
        val ring = SourceRingBuffer(capacityFrames = 8)
        ring.write(frames(10, 6), 6, 10)
        ring.write(frames(16, 6), 6, 16) // wraps

        val dest = FloatArray(10 * 2) { 7f }
        // Kept: song frames 14 until 22; 15 until 21 crosses the wrap.
        assertEquals(6, ring.read(15, dest, 6, destOffsetFrames = 3))

        val expected = FloatArray(10 * 2) { 7f }
        frames(15, 6).copyInto(expected, destinationOffset = 3 * 2)
        assertArrayEquals(expected, dest, 0f)
    }

    @Test(expected = IllegalArgumentException::class)
    fun readThatDoesNotFitDestIsRefused() {
        val ring = SourceRingBuffer(capacityFrames = 8)
        ring.write(frames(0, 8), 8, 0)
        ring.read(0, FloatArray(4 * 2), 4, destOffsetFrames = 1)
    }

    @Test(expected = IllegalArgumentException::class)
    fun negativeCapacityIsRefusedAsAnArgument() {
        SourceRingBuffer(capacityFrames = -1)
    }

    @Test(expected = IllegalArgumentException::class)
    fun zeroCapacityIsRefusedAsAnArgument() {
        SourceRingBuffer(capacityFrames = 0)
    }

    @Test
    fun primitiveAccessorsMatchTheBoxedOnes() {
        val ring = SourceRingBuffer(capacityFrames = 4)
        assertEquals(-1L, ring.oldestSongFrameOr(-1L))
        assertEquals(-1L, ring.newestSongFrameExclusiveOr(-1L))
        ring.write(frames(50, 6), 6, 50)
        assertEquals(ring.oldestSongFrame(), ring.oldestSongFrameOr(-1L))
        assertEquals(ring.newestSongFrameExclusive(), ring.newestSongFrameExclusiveOr(-1L))
        assertEquals(52L, ring.oldestSongFrameOr(-1L))
    }
}
