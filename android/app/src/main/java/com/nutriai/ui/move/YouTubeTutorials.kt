package com.nutriai.ui.move

object YouTubeTutorials {
    private data class Tutorial(val pattern: Regex, val title: String, val searchQuery: String)

    private val tutorials = listOf(
        Tutorial(Regex("bench press", RegexOption.IGNORE_CASE), "Bench Press — Perfect Form", "bench press proper form technique"),
        Tutorial(Regex("squat|back squat|front squat|goblet squat", RegexOption.IGNORE_CASE), "Squat — Complete Guide", "squat proper form depth technique"),
        Tutorial(Regex("deadlift|sumo deadlift|romanian deadlift|rdl", RegexOption.IGNORE_CASE), "Deadlift — Step by Step", "deadlift form guide beginners"),
        Tutorial(Regex("overhead press|military press|ohp|shoulder press", RegexOption.IGNORE_CASE), "Overhead Press Technique", "overhead press form strict press"),
        Tutorial(Regex("barbell row|bent.?over row|pendlay", RegexOption.IGNORE_CASE), "Barbell Row — Full Tutorial", "barbell row proper form"),
        Tutorial(Regex("pull.?up|chin.?up", RegexOption.IGNORE_CASE), "Pull-ups — Beginner to Advanced", "pull up progression beginner form"),
        Tutorial(Regex("bicep.?curl|barbell curl|dumbbell curl|ez.?bar curl", RegexOption.IGNORE_CASE), "Bicep Curl — Max Growth", "bicep curl form common mistakes"),
        Tutorial(Regex("tricep|skull.?crusher|pushdown|overhead extension", RegexOption.IGNORE_CASE), "Tricep Exercises — Best Form", "tricep exercises proper form"),
        Tutorial(Regex("lateral raise|side raise", RegexOption.IGNORE_CASE), "Lateral Raise — Shoulder Width", "lateral raise form shoulder growth"),
        Tutorial(Regex("face pull", RegexOption.IGNORE_CASE), "Face Pulls — Rear Delts & Posture", "face pull form cable rear delt"),
        Tutorial(Regex("hip thrust|glute bridge", RegexOption.IGNORE_CASE), "Hip Thrust — Glute Activation", "hip thrust form glute activation"),
        Tutorial(Regex("lunge|split squat|bulgarian", RegexOption.IGNORE_CASE), "Lunges — Proper Depth & Balance", "lunge form split squat technique"),
        Tutorial(Regex("cable crossover|cable fly|pec fly", RegexOption.IGNORE_CASE), "Cable Flyes — Chest Isolation", "cable crossover chest fly form"),
        Tutorial(Regex("lat pulldown|lat pull", RegexOption.IGNORE_CASE), "Lat Pulldown — Back Width", "lat pulldown form grip width"),
        Tutorial(Regex("cable row|seated row", RegexOption.IGNORE_CASE), "Seated Cable Row — Thickness", "seated cable row form back"),
        Tutorial(Regex("dip|chest dip|tricep dip", RegexOption.IGNORE_CASE), "Dips — Chest vs Tricep Focus", "dip form chest tricep technique"),
        Tutorial(Regex("plank|hollow hold", RegexOption.IGNORE_CASE), "Plank — Stop Doing It Wrong", "plank proper form core activation"),
        Tutorial(Regex("farmer.?walk|farmer.?carry", RegexOption.IGNORE_CASE), "Farmer Walks — Forearm & Grip", "farmer walk carry form grip"),
        Tutorial(Regex("hammer curl", RegexOption.IGNORE_CASE), "Hammer Curls — Forearm Mass", "hammer curl form brachialis forearm"),
        Tutorial(Regex("wrist curl|reverse curl|forearm", RegexOption.IGNORE_CASE), "Forearm Training — Complete Guide", "forearm wrist curl exercise form"),
        Tutorial(Regex("calf raise|calf press", RegexOption.IGNORE_CASE), "Calf Raises — Full ROM", "calf raise form soleus gastrocnemius"),
        Tutorial(Regex("push.?up|push up", RegexOption.IGNORE_CASE), "Push-ups — Perfect Every Rep", "push up proper form progression"),
        Tutorial(Regex("shrug|trap", RegexOption.IGNORE_CASE), "Shrugs — Trap Growth", "barbell shrug form trap exercise"),
        Tutorial(Regex("leg press|hack squat", RegexOption.IGNORE_CASE), "Leg Press — Foot Placement", "leg press form foot placement"),
        Tutorial(Regex("leg curl|hamstring curl", RegexOption.IGNORE_CASE), "Leg Curls — Hamstring Guide", "leg curl hamstring form"),
        Tutorial(Regex("leg extension|quad extension", RegexOption.IGNORE_CASE), "Leg Extensions — Knee-Safe", "leg extension form quad safe"),
        Tutorial(Regex("crunch|sit.?up|ab.*roll", RegexOption.IGNORE_CASE), "Ab Crunches — Do Them Right", "crunch form ab activation"),
        Tutorial(Regex("russian twist|wood.?chop", RegexOption.IGNORE_CASE), "Russian Twist — Oblique Power", "russian twist form oblique"),
        Tutorial(Regex("mountain climber|burpee|hiit", RegexOption.IGNORE_CASE), "HIIT Form — Burn Fat Safely", "mountain climber burpee hiit form"),
        Tutorial(Regex("arnold press", RegexOption.IGNORE_CASE), "Arnold Press — Shoulder Mass", "arnold press form dumbbell shoulder"),
    )

    fun forExercise(name: String): Pair<String, String>? {
        val t = tutorials.firstOrNull { it.pattern.containsMatchIn(name) } ?: return null
        return t.title to "https://www.youtube.com/results?search_query=${t.searchQuery.replace(" ", "+")}"
    }
}
