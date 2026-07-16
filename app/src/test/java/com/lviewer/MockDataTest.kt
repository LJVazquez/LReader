package com.lviewer

import com.lviewer.data.getMockItems
import com.lviewer.data.getMockOptions
import org.junit.Test
import org.junit.Assert.*

class MockDataTest {
    @Test
    fun getMockOptions_returnsFourItems() {
        assertEquals(4, getMockOptions().size)
    }

    @Test
    fun getMockOptions_eachItemHasRequiredFields() {
        for (item in getMockOptions()) {
            assertTrue("id should not be blank: ${item.id}", item.id.isNotBlank())
            assertTrue("icon should not be blank: ${item.id}", item.icon.isNotBlank())
            assertTrue("title should not be blank: ${item.id}", item.title.isNotBlank())
            assertTrue("description should not be blank: ${item.id}", item.description.isNotBlank())
        }
    }

    @Test
    fun getMockOptions_idsAreUnique() {
        val ids = getMockOptions().map { it.id }
        assertEquals(ids.toSet().size, ids.size)
    }

    @Test
    fun getMockItems_returnsTenItems() {
        assertEquals(10, getMockItems().size)
    }
}
