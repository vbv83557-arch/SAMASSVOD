package com.samavod.vod

import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * Item 15 gap 9 (named extension, not from the task-262 map): JSON string
 * escapes inside the persisted resume payload. Recovery attribution reads
 * account identifiers out of this metadata after process death, so an
 * escaped spelling of the same account must attribute to that account,
 * and a malformed escape must drop only its own value, never invent one
 * or take the well-formed identifiers down with it.
 */
class OperationAccountScopeEscapeTest {

    @Test
    fun escapedSlashQuoteAndBackslashDecodeToTheRealAccount() {
        assertEquals(
            setOf("https://a.example/x\"y\\z"),
            OperationAccountScope.fromResumePayload(
                """{"account":"https:\/\/a.example\/x\"y\\z"}"""
            )
        )
    }

    @Test
    fun unicodeEscapesDecodeIncludingArabicAndSurrogatePairs() {
        assertEquals(
            setOf("https://a.example/سلام", "https://b.example/😀"),
            OperationAccountScope.fromResumePayload(
                """{"sourceUrl":"https://a.example/\u0633\u0644\u0627\u0645",""" +
                    """"targetUrl":"https://b.example/\ud83d\ude00"}"""
            )
        )
    }

    @Test
    fun controlEscapesDecodeVerbatim() {
        assertEquals(
            setOf("a\nb\tc\rd\be\u000Cf"),
            OperationAccountScope.fromResumePayload(
                """{"account":"a\nb\tc\rd\be\ff"}"""
            )
        )
    }

    @Test
    fun malformedEscapeDropsOnlyItsOwnValue() {
        // Unknown escape, non-hex unicode escape and a truncated unicode
        // escape are each unattributable; the well-formed side survives.
        assertEquals(
            setOf("https://b.example"),
            OperationAccountScope.fromResumePayload(
                """{"sourceUrl":"https://a.example/\x","targetUrl":"https://b.example"}"""
            )
        )
        assertEquals(
            setOf("https://b.example"),
            OperationAccountScope.fromResumePayload(
                """{"sourceUrl":"https://a.example/\u12G4","targetUrl":"https://b.example"}"""
            )
        )
        assertEquals(
            setOf("https://b.example"),
            OperationAccountScope.fromResumePayload(
                """{"sourceUrl":"https://a.example/\u12","targetUrl":"https://b.example"}"""
            )
        )
    }

    @Test
    fun unterminatedValueIsNotExtracted() {
        // The closing quote is itself escaped, so the value never ends.
        assertEquals(
            emptySet<String>(),
            OperationAccountScope.fromResumePayload(
                """{"account":"https://a.example\"}"""
            )
        )
    }

    @Test
    fun allFiveKeysExtractAndDuplicatesAndBlanksCollapse() {
        assertEquals(
            setOf("https://a.example", "https://b.example"),
            OperationAccountScope.fromResumePayload(
                """{"account":"https://a.example","sourceUrl":"https://a.example",""" +
                    """"targetUrl":"https://b.example","sourceAccount":"  ",""" +
                    """"targetAccount":""}"""
            )
        )
    }

    @Test
    fun lookalikeKeysAndNonStringValuesAreIgnored() {
        assertEquals(
            emptySet<String>(),
            OperationAccountScope.fromResumePayload(
                """{"myaccount":"https://a.example","accountId":"https://b.example",""" +
                    """"Account":"https://c.example","account":42,"sourceUrl":true,""" +
                    """"targetUrl":["https://d.example"]}"""
            )
        )
    }
}
