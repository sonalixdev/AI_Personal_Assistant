package com.sonali.aipersonalassistant.ui.adapter

private val SEPARATOR_ROW = Regex("""\|?\s*:?-+:?\s*(\|\s*:?-+:?\s*)*\|?""")

// Wide tables are unreadable in a phone-sized bubble, so each row becomes a short list:
// the first cell is the heading and the other cells are bullets.
fun tablesToLists(markdown: String): String {

    val lines = markdown.lines()
    val result = mutableListOf<String>()
    var index = 0
    var inCodeBlock = false

    while (index < lines.size) {

        val line = lines[index]
        if (line.trimStart().startsWith("```")) inCodeBlock = !inCodeBlock

        val isTable = !inCodeBlock && '|' in line &&
            lines.getOrNull(index + 1)?.let { '|' in it && SEPARATOR_ROW.matches(it.trim()) } == true

        if (!isTable) {
            result += line
            index++
            continue
        }

        val headers = cellsOf(line)
        index += 2

        while (index < lines.size && '|' in lines[index]) {
            val cells = cellsOf(lines[index])
            val plainCells = cells.map { it.replace("**", "") }

            // In a numbered table the name is in the second column.
            val isNumbered = cells.size > 1 && plainCells[0].removeSuffix(".").toIntOrNull() != null
            val headingCells = if (isNumbered) 2 else 1
            val heading =
                if (isNumbered) "${plainCells[0].removeSuffix(".")}. ${plainCells[1]}" else plainCells[0]

            result += ""
            result += "**$heading**"
            result += ""
            cells.drop(headingCells).forEachIndexed { column, cell ->
                val header = headers.getOrNull(column + headingCells).orEmpty().replace("**", "")
                if (cell.isNotEmpty()) {
                    result += if (header.isEmpty()) "- $cell" else "- $header: $cell"
                }
            }
            index++
        }
        result += ""
    }

    return result.joinToString("\n")
}

private fun cellsOf(row: String): List<String> =
    row.trim().removePrefix("|").removeSuffix("|").split("|").map { it.trim() }
