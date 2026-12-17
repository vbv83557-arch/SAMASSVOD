package com.samavod.vod

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class FileManagerLayoutPolicyTest {
    private fun entry(name: String) = RemoteEntry(name, "/$name", false, 1L, "")

    @Test fun gridIsTwoColumnsAndListIsOne() {
        assertEquals(FileManagerLayout.GRID, FileManagerLayoutPolicy.layout(true))
        assertEquals(FileManagerLayout.LIST, FileManagerLayoutPolicy.layout(false))
        assertEquals(2, FileManagerLayoutPolicy.columns(true))
        assertEquals(1, FileManagerLayoutPolicy.columns(false))
    }

    @Test fun gridRowsKeepOrderAndTrailingOddEntry() {
        val entries = listOf(entry("a"), entry("b"), entry("c"))
        assertEquals(
            listOf(listOf(entries[0], entries[1]), listOf(entries[2])),
            FileManagerLayoutPolicy.rows(entries, gridView = true)
        )
        assertEquals(entries.map { listOf(it) }, FileManagerLayoutPolicy.rows(entries, gridView = false))
        assertTrue(FileManagerLayoutPolicy.rows(emptyList<RemoteEntry>(), gridView = true).isEmpty())
    }

    @Test fun labelsMatchTheCurrentScreen() {
        assertEquals("☷", FileManagerLayoutPolicy.toggleLabel(gridView = true))
        assertEquals("▦", FileManagerLayoutPolicy.toggleLabel(gridView = false))
        assertEquals("▦  شبكة افتراضية", FileManagerLayoutPolicy.defaultLayoutLabel(true, arabic = true))
        assertEquals("☷  قائمة افتراضية", FileManagerLayoutPolicy.defaultLayoutLabel(false, arabic = true))
        assertEquals("▦  Default grid", FileManagerLayoutPolicy.defaultLayoutLabel(true, arabic = false))
        assertEquals("☷  Default list", FileManagerLayoutPolicy.defaultLayoutLabel(false, arabic = false))
    }

    @Test fun presentationExposesLayoutRowsAndToggle() {
        val entries = listOf(entry("a"), entry("b"), entry("c"))
        val grid = FileManagerUiPresentation.present(
            FileManagerUiFixture(status = FileManagerUiStatus.CONTENT, entries = entries, gridView = true),
            arabic = true
        )
        assertEquals(FileManagerLayout.GRID, grid.layout)
        assertEquals(2, grid.layoutColumns)
        assertEquals(2, grid.entryRows.size)
        assertEquals("☷", grid.layoutToggleLabel)

        val hidden = FileManagerUiPresentation.present(
            FileManagerUiFixture(status = FileManagerUiStatus.LOADING, entries = entries, gridView = true),
            arabic = false
        )
        assertTrue(hidden.entryRows.isEmpty())
    }
}
