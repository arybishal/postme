package com.postme.app.ui

import androidx.annotation.DrawableRes
import com.postme.app.R
import com.postme.app.data.model.PlatformType

@DrawableRes
fun platformIcon(platform: PlatformType): Int = when (platform) {
    PlatformType.BLUESKY -> R.drawable.ic_platform_bluesky
    PlatformType.MASTODON -> R.drawable.ic_platform_mastodon
    PlatformType.X_TWITTER -> R.drawable.ic_platform_x
    PlatformType.TELEGRAM -> R.drawable.ic_platform_telegram
    PlatformType.DISCORD -> R.drawable.ic_platform_discord
    PlatformType.FACEBOOK_PAGE -> R.drawable.ic_platform_facebook
    PlatformType.INSTAGRAM -> R.drawable.ic_platform_instagram
    PlatformType.DEV_TO -> R.drawable.ic_platform_devto
    PlatformType.LINKEDIN -> R.drawable.ic_platform_linkedin
    PlatformType.TIKTOK -> R.drawable.ic_platform_tiktok
}
