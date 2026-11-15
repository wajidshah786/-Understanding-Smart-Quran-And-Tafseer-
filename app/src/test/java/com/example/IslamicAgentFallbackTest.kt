package com.example

import com.example.data.remote.IslamicAgentService
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class IslamicAgentFallbackTest {

    private val service = IslamicAgentService()

    @Test
    fun noInternetAndAppCheck_areNotRetriedOnOtherModels() {
        assertTrue(service.isNonRetryableAiError(java.net.UnknownHostException("firebasevertexai.googleapis.com")))
        assertTrue(service.isNonRetryableAiError(RuntimeException("wrap", IllegalStateException("App Check token is invalid"))))
        assertFalse(service.isNonRetryableAiError(RuntimeException("503 model overloaded")))
        assertFalse(service.isNonRetryableAiError(null))
    }

    @Test
    fun failureReason_isHonestUrdu() {
        assertEquals("انٹرنیٹ دستیاب نہیں", service.describeAiFailure(java.net.UnknownHostException("x")))
        assertEquals("AI سے خالی جواب آیا", service.describeAiFailure(null))
    }
}
