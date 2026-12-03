package com.youtubeclone.app.data

/** Video padhai / NEET / medical / AI se jura hai ya nahi — keyword se pehchano. */
object FocusGuard {
    const val ALERT_EVERY_MS = 15L * 60 * 1000
    const val BLOCK_MS = 4L * 60 * 60 * 1000
    const val MAX_PER_DAY = 4

    private fun sp(ctx: android.content.Context) = ctx.getSharedPreferences("focus", android.content.Context.MODE_PRIVATE)
    private fun today() = java.time.LocalDate.now().toString()

    /** Alert aaya: waqt aur aaj ki ginti save karo. */
    fun recordAlert(ctx: android.content.Context) {
        val p = sp(ctx)
        val c = if (p.getString("day", "") == today()) p.getInt("count", 0) else 0
        p.edit().putString("day", today()).putInt("count", c + 1).putLong("last", System.currentTimeMillis()).apply()
    }

    /** Dusra (padhai ke bahar ka) video abhi band hai to wajah, warna null. */
    fun blockMessage(ctx: android.content.Context): String? {
        val p = sp(ctx)
        val c = if (p.getString("day", "") == today()) p.getInt("count", 0) else 0
        if (c >= MAX_PER_DAY) return "Aaj 4 baar dusre video dekh liye. Ab kal tak aise video band. Padhai karo!"
        val left = p.getLong("last", 0L) + BLOCK_MS - System.currentTimeMillis()
        if (left > 0) {
            val m = left / 60_000
            return "Abhi dusre video band hain. ${m / 60} ghante ${m % 60} minute baad dekh sakte ho. Tab tak padhai karo!"
        }
        return null
    }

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
