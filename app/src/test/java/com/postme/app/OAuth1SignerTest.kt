package com.postme.app

import com.postme.app.social.OAuth1Signer
import org.junit.Assert.assertTrue
import org.junit.Test

class OAuth1SignerTest {

    @Test
    fun `builds deterministic OAuth1 header with HMAC-SHA1 signature`() {
        val header = OAuth1Signer.buildAuthHeader(
            method = "POST",
            url = "https://api.twitter.com/2/tweets",
            consumerKey = "ck",
            consumerSecret = "cs",
            accessToken = "at",
            accessSecret = "as",
            timestampSeconds = 1700000000L,
            nonce = "fixednonce"
        )
        assertTrue(header.startsWith("OAuth "))
        assertTrue(header.contains("""oauth_consumer_key="ck""""))
        assertTrue(header.contains("""oauth_token="at""""))
        assertTrue(header.contains("""oauth_signature_method="HMAC-SHA1""""))
        assertTrue(header.contains("""oauth_signature=""""))
    }
}
