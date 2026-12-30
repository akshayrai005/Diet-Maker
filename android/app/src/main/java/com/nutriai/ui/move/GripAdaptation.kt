package com.nutriai.ui.move

object GripAdaptation {
    private data class Rule(val pattern: Regex, val tip: String)

    private val rules = listOf(
        Rule(Regex("bicep.?curl|barbell curl|ez.?bar curl|preacher curl|concentration curl", RegexOption.IGNORE_CASE),
            "If your wrist angles inward, use an EZ-bar or dumbbells instead of a straight bar. Supinate (palms-up) only as far as comfortable. Hammer curls (neutral grip) work the brachialis without wrist strain."),
        Rule(Regex("hammer curl", RegexOption.IGNORE_CASE),
            "Ideal for angled wrists — neutral grip keeps the forearm in its natural plane. Squeeze at the top for 2 seconds. Can also do cross-body hammer curls for more brachialis activation."),
        Rule(Regex("reverse curl|reverse wrist|wrist curl", RegexOption.IGNORE_CASE),
            "Use an EZ-bar to reduce wrist torque. Start light — forearm extensors fatigue fast. Keep elbows pinned to your sides."),
        Rule(Regex("bench press|chest press|floor press", RegexOption.IGNORE_CASE),
            "Use dumbbells if a barbell forces your wrists into an uncomfortable angle. Keep wrists stacked over elbows — a slight inward angle is fine. Wrist wraps help with heavier loads."),
        Rule(Regex("overhead press|shoulder press|military press|arnold press", RegexOption.IGNORE_CASE),
            "Dumbbells let each wrist find its natural angle. Don't lock out aggressively — stop just short of full extension if your wrists protest. Neutral-grip pressing (palms facing each other) is easier on angled wrists."),
        Rule(Regex("pull.?up|chin.?up|lat pull", RegexOption.IGNORE_CASE),
            "Use a neutral-grip (palms facing each other) attachment or handles. If only a straight bar is available, go slightly wider than shoulder-width with a pronated grip. Avoid very close supinated grip — it torques angled wrists."),
        Rule(Regex("deadlift|row|bent.?over", RegexOption.IGNORE_CASE),
            "Mixed grip deadlifts: always supinate the same arm (your stronger/straighter one). For rows, use dumbbells or a neutral-grip cable attachment. Hook grip is fine if comfortable."),
        Rule(Regex("push.?up|push up|dip", RegexOption.IGNORE_CASE),
            "Use push-up handles or hexagonal dumbbells as handles — they let your wrists stay neutral instead of forced flat. For dips, slightly wider grip reduces wrist load."),
        Rule(Regex("lateral raise|front raise|rear delt|face pull", RegexOption.IGNORE_CASE),
            "Light weight, high reps (15-20). Lead with your elbow, not your hand. For lateral raises, a slight forward lean and thumbs-slightly-down (pouring water) hits the medial delt better."),
        Rule(Regex("skull.?crusher|tricep.?extension|overhead.?tricep|french press", RegexOption.IGNORE_CASE),
            "Use an EZ-bar or dumbbells. The angled grips on an EZ-bar align with natural wrist rotation. With dumbbells, use a neutral grip (palms facing each other)."),
        Rule(Regex("cable|rope|pushdown|pulldown", RegexOption.IGNORE_CASE),
            "Rope attachments are ideal — each hand grips independently at its natural angle. For pushdowns, spread the rope ends apart at the bottom for peak contraction."),
        Rule(Regex("farmer|carry|walk|shrug|trap", RegexOption.IGNORE_CASE),
            "Farmer walks are excellent for angled wrists — neutral grip with heavy weight. Use hex-bar for shrugs if available. Grip strengtheners help long-term."),
        Rule(Regex("plank|dead bug|bird dog|core|abs|crunch", RegexOption.IGNORE_CASE),
            "For planks on hands: use fists on a mat or push-up handles to keep wrists neutral. Forearm planks avoid wrist loading entirely and are equally effective."),
    )

    fun forExercise(name: String): String? = rules.firstOrNull { it.pattern.containsMatchIn(name) }?.tip
}
