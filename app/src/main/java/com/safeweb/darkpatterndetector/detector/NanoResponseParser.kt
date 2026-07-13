package com.safeweb.darkpatterndetector.detector

internal object NanoResponseParser {
    private val lineRegex = Regex("""PATTERN:\s*(\w+)\|(.+)""", RegexOption.IGNORE_CASE)

    fun parse(response: String?): List<DarkPattern> {
        if (response.isNullOrBlank() || response.trim().equals("NONE", ignoreCase = true)) {
            return emptyList()
        }

        return response.lineSequence().mapNotNull { line ->
            val match = lineRegex.find(line.trim()) ?: return@mapNotNull null
            val type = PatternType.fromString(match.groupValues[1])
            if (type == PatternType.UNKNOWN) return@mapNotNull null
            DarkPattern(
                type = type,
                description = "${type.displayName} detected by Gemini Nano",
                confidence = 0.85f,
                matchedText = match.groupValues[2].trim().take(300)
            )
        }.distinctBy { it.type }.toList()
    }
}
