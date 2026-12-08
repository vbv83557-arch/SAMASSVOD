package com.samavod.vod

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment

@RunWith(RobolectricTestRunner::class)
class AccountDefaultSelectionTest {
    @Test fun activatingAnotherSavedAccountLeavesExactlyOneDefault() {
        val database=ScanDatabase(RuntimeEnvironment.getApplication())
        val firstUrl="https://first-account.example"
        val secondUrl="https://second-account.example"
        database.saveSource(firstUrl,"")
        database.setAccount(firstUrl,"First account","FULL",false)
        database.saveSource(secondUrl,"")
        database.setAccount(secondUrl,"Second account","FULL",false)

        database.activateAccount(firstUrl)
        assertTrue(database.accounts().first{it.baseUrl==firstUrl}.active)
        assertFalse(database.accounts().first{it.baseUrl==secondUrl}.active)

        database.activateAccount(secondUrl)
        val accounts=database.accounts()
        assertEquals(1,accounts.count{it.active})
        assertTrue(accounts.first{it.baseUrl==secondUrl}.active)
        assertFalse(accounts.first{it.baseUrl==firstUrl}.active)
        database.close()
    }
}
