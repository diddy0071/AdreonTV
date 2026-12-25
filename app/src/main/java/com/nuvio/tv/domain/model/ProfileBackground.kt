package com.nuvio.tv.domain.model

sealed interface ProfileBackgroundSelection {
    data class Catalog(val id: String) : ProfileBackgroundSelection
    data class Custom(val url: String) : ProfileBackgroundSelection
}

fun resolveProfileBackgroundSelection(
    profile: UserProfile?,
    entitlements: CosmeticEntitlements,
    localBackgroundUrl: String? = null
): ProfileBackgroundSelection? {
    if (profile == null) return null
    // Only device-local imported files bypass the remote catalog entitlement.
    localBackgroundUrl?.takeIf { it.startsWith("file://") }?.let {
        return ProfileBackgroundSelection.Custom(it)
    }
    if (!entitlements.includes(CosmeticEntitlement.PROFILE_BACKGROUNDS)) {
        return null
    }
    profile.profileBackgroundUrl?.trim()?.takeIf { it.isNotEmpty() }?.let {
        return ProfileBackgroundSelection.Custom(it)
    }
    return profile.profileBackgroundId?.let { ProfileBackgroundSelection.Catalog(it) }
}
