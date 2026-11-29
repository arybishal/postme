package com.postme.app.social

import com.postme.app.data.model.PlatformType
import com.postme.app.data.vault.CredentialVault
import com.postme.app.social.providers.BlueskyProvider
import com.postme.app.social.providers.DevToProvider
import com.postme.app.social.providers.DiscordProvider
import com.postme.app.social.providers.FacebookPageProvider
import com.postme.app.social.providers.InstagramProvider
import com.postme.app.social.providers.LinkedInProvider
import com.postme.app.social.providers.MastodonProvider
import com.postme.app.social.providers.TelegramProvider
import com.postme.app.social.providers.TikTokProvider
import com.postme.app.social.providers.XProvider
import okhttp3.OkHttpClient

class ProviderRegistry(
    client: OkHttpClient,
    val vault: CredentialVault
) {
    val mediaHostUploader = MediaHostUploader(client)

    private val providers: Map<PlatformType, SocialProvider> = listOf(
        BlueskyProvider(client),
        MastodonProvider(client),
        XProvider(client),
        TelegramProvider(client),
        DiscordProvider(client),
        FacebookPageProvider(client),
        InstagramProvider(client),
        DevToProvider(client),
        LinkedInProvider(client),
        TikTokProvider(client)
    ).associateBy { it.platform }

    fun get(platform: PlatformType): SocialProvider =
        providers[platform] ?: error("Unsupported platform: $platform")

    fun all(): List<SocialProvider> = PlatformType.entries.map { get(it) }
}
