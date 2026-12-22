package com.nuvio.tv.core.device

/** Physical RAM determines resource budgets, not availability of features. */
object AdreonDevicePolicy {
    private const val MIB_BYTES = 1024L * 1024L

    data class Tier(
        val constrained: Boolean,
        val bitmapDecodeParallelism: Int,
        val imageCacheFraction: Double
    )

    fun forPhysicalRam(physicalRamBytes: Long): Tier {
        val mib = physicalRamBytes / MIB_BYTES
        return when {
            mib <= 1600L -> Tier(true, 2, 0.15)
            mib <= 2560L -> Tier(true, 3, 0.15)
            mib <= 3072L -> Tier(false, 4, 0.20)
            else -> Tier(false, 4, 0.25)
        }
    }
}
