package com.youtubeclone.app.data

/** Video padhai / NEET / medical / AI se jura hai ya nahi — keyword se pehchano. */
object FocusGuard {
    const val ALERT_EVERY_MS = 15L * 60 * 1000

    private val words = listOf(
        "neet", "mbbs", "medical", "medicine", "doctor", "biology", "physics", "chemistry", "ncert",
        "health", "hospital", "anatomy", "disease", "bimari", "surgery", "surgical", "dawa", "symptom",
        "patholog", "pharma", "nursing", "botany", "zoology", "human body", "cancer", "diabetes",
        "aiims", "nta", "pyq", "mock test", "revision", "study", "padhai", "research", "mri", "scan",
        "artificial intelligence", "chatgpt", "gemini", "claude", "machine learning", "genetic", "cell",
        "neuro", "cardio", "vaccine", "virus", "bacteria", "enzyme", "hormone", "organ", "blood",
        "counselling", "counseling", "jee", "ncert", "class 11", "class 12", "lecture",
    )
    private val ai = Regex("\\bai\\b", RegexOption.IGNORE_CASE)

    fun relevant(vararg parts: String?): Boolean {
        val t = parts.filterNotNull().joinToString(" ").lowercase()
        return ai.containsMatchIn(t) || words.any { t.contains(it) }
    }
}
