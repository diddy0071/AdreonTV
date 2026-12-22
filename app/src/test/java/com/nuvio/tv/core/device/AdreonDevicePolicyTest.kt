package com.nuvio.tv.core.device

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AdreonDevicePolicyTest {
    private fun tier(mib: Long) = AdreonDevicePolicy.forPhysicalRam(mib * 1024L * 1024L)

    @Test fun unknownAndSmallDevicesAreConservative() {
        assertTrue(tier(0).constrained)
        assertEquals(2, tier(0).bitmapDecodeParallelism)
        assertEquals(2, tier(1536).bitmapDecodeParallelism)
        assertEquals(0.15, tier(1536).imageCacheFraction, 0.0)
    }

    @Test fun twoGigabyteDevicesRemainConstrainedEvenWithLargeHeap() {
        assertTrue(tier(2048).constrained)
        assertEquals(3, tier(2048).bitmapDecodeParallelism)
        assertTrue(tier(2560).constrained)
        assertFalse(tier(2561).constrained)
    }

    @Test fun largerDevicesKeepExistingCacheAndDecodeBudget() {
        assertEquals(4, tier(3072).bitmapDecodeParallelism)
        assertEquals(0.20, tier(3072).imageCacheFraction, 0.0)
        assertEquals(0.25, tier(8192).imageCacheFraction, 0.0)
    }
}
