package com.postme.app.data.model

enum class PlatformType(
    val id: String,
    val displayName: String,
    val maxCharacters: Int,
    val requiresPublicMediaUrl: Boolean = false
) {
    BLUESKY("bluesky", "Bluesky", 300),
    MASTODON("mastodon", "Mastodon", 500),
    X_TWITTER("x", "X (Twitter)", 280),
    TELEGRAM("telegram", "Telegram", 4096),
    DISCORD("discord", "Discord", 2000),
    FACEBOOK_PAGE("facebook", "Facebook Page", 63206),
    INSTAGRAM("instagram", "Instagram", 2200, requiresPublicMediaUrl = true),
    DEV_TO("devto", "Dev.to", 10000),
    LINKEDIN("linkedin", "LinkedIn", 3000),
    TIKTOK("tiktok", "TikTok", 2200, requiresPublicMediaUrl = true);

    companion object {
        fun fromId(id: String): PlatformType? =
            entries.firstOrNull {
                it.id.equals(id.trim(), ignoreCase = true) ||
                    it.displayName.equals(id.trim(), ignoreCase = true)
            }
    }
}
