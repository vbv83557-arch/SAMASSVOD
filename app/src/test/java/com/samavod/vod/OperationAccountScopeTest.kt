package com.samavod.vod

import org.junit.Assert.assertEquals
import org.junit.Test

class OperationAccountScopeTest {
    @Test
    fun extractsExplicitSingleAccountFromLegacyPayload() {
        assertEquals(
            setOf("https://a.example"),
            OperationAccountScope.fromResumePayload("""{"kind":"download","account":"https://a.example"}""")
        )
    }

    @Test
    fun extractsBothSidesOfCrossAccountTransfer() {
        assertEquals(
            setOf("https://a.example", "https://b.example"),
            OperationAccountScope.fromResumePayload(
                """{"kind":"cloud_transfer","sourceUrl":"https://a.example","targetUrl":"https://b.example","account":"https://a.example"}"""
            )
        )
    }

    @Test
    fun malformedOrMissingMetadataRemainsUnattributed() {
        assertEquals(emptySet<String>(), OperationAccountScope.fromResumePayload(""))
        assertEquals(emptySet<String>(), OperationAccountScope.fromResumePayload("not-json"))
        assertEquals(emptySet<String>(), OperationAccountScope.fromResumePayload("""{"kind":"rename"}"""))
        assertEquals(emptySet<String>(), OperationAccountScope.fromResumePayload("""{"account":null}"""))
    }
}
