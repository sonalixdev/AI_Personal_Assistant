package com.sonali.aipersonalassistant

import com.sonali.aipersonalassistant.ui.adapter.tablesToLists
import org.junit.Assert.assertEquals
import org.junit.Test

class MarkdownTablesTest {

    @Test
    fun tableRowsBecomeLists() {
        val table = """
            Ideas:

            | Snack | Prep time | Why |
            |-------|:---------:|-----|
            | **Toast** | 5 min | Quick |
            | Yogurt | 4 min | |

            Enjoy!
        """.trimIndent()

        val expected = """
            Ideas:


            **Toast**

            - Prep time: 5 min
            - Why: Quick

            **Yogurt**

            - Prep time: 4 min


            Enjoy!
        """.trimIndent()

        assertEquals(expected, tablesToLists(table))
    }

    @Test
    fun numberedRowsUseTheNameAsHeading() {
        val table = "| # | Dish | Time |\n|---|------|------|\n| **1** | **Pasta** | 20 min |"
        assertEquals("\n**1. Pasta**\n\n- Time: 20 min\n", tablesToLists(table))
    }

    @Test
    fun otherTextIsUnchanged() {
        val text = "Use a | b here\n\n---\n\n```\n| a | b |\n|---|---|\n```"
        assertEquals(text, tablesToLists(text))
    }
}
