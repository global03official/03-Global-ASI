package com.example

import com.example.data.FactoryData
import com.example.data.HubOptionsCatalog
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CatalogVerificationTest {

    @Test
    fun hubOptions_allHaveUniqueIdsTitlesAndDescriptions() {
        val options = HubOptionsCatalog.allOptions
        assertTrue("Expected at least 100 hub options, found ${options.size}", options.size >= 100)
        val ids = options.map { it.id }
        assertEquals("Hub option IDs must be unique", ids.size, ids.toSet().size)
        options.forEach { opt ->
            assertTrue("Option ${opt.id} title blank", opt.title.isNotBlank())
            assertTrue("Option ${opt.id} description blank", opt.description.isNotBlank())
            assertTrue("Option ${opt.id} category blank", opt.category.isNotBlank())
        }
    }

    @Test
    fun factories_allHaveUniqueIdsAndTitles() {
        val factories = FactoryData.allFactories
        assertEquals(47, factories.size)
        val ids = factories.map { it.id }
        assertEquals("Factory IDs must be unique", ids.size, ids.toSet().size)
        factories.forEach { f ->
            assertTrue("Factory ${f.id} title blank", f.title.isNotBlank())
            assertTrue("Factory ${f.id} description blank", f.description.isNotBlank())
        }
    }
}
