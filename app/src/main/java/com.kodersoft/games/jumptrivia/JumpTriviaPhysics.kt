package com.kodersoft.games.jumptrivia

object JumpTriviaPhysics {

    fun xToZoneIndex(normX: Float): Int {
        return (normX.coerceIn(0f, 0.999f) * 4f).toInt().coerceIn(0, 3)
    }

    fun scoreAnswer(isCorrect: Boolean, streak: Int, isFinalRound: Boolean, remainingSec: Float): Int {
        if (!isCorrect) return 0
        val base = 100 + (remainingSec * 10f).toInt().coerceAtLeast(0)
        val streakBonus = (streak.coerceAtMost(5)) * 25
        val mult = if (isFinalRound) 2 else 1
        return (base + streakBonus) * mult
    }

    fun questionsForMode(mode: JumpTriviaMode): List<TriviaQuestion> = when (mode) {
        JumpTriviaMode.KIDS_EDITION -> listOf(
            TriviaQuestion("Which planet is known as the Red Planet?", listOf("Venus", "Mars", "Jupiter", "Saturn"), 1),
            TriviaQuestion("How many legs does a spider have?", listOf("6", "8", "10", "12"), 1),
            TriviaQuestion("What do bees make?", listOf("Milk", "Butter", "Honey", "Jam"), 2),
            TriviaQuestion("Which ocean is the largest?", listOf("Atlantic", "Indian", "Arctic", "Pacific"), 3),
            TriviaQuestion("What color is an emerald?", listOf("Green", "Blue", "Red", "Yellow"), 0),
            TriviaQuestion("Which animal is the tallest on land?", listOf("Elephant", "Giraffe", "Lion", "Zebra"), 1),
            TriviaQuestion("How many days are in a leap year?", listOf("364", "365", "366", "360"), 2),
            TriviaQuestion("What gas do plants breathe in?", listOf("Oxygen", "Nitrogen", "CO2", "Helium"), 2)
        )
        JumpTriviaMode.FAMILY_TRIVIA, JumpTriviaMode.LIGHTNING_ROUND -> listOf(
            TriviaQuestion("What is the capital of Japan?", listOf("Kyoto", "Seoul", "Tokyo", "Osaka"), 2),
            TriviaQuestion("Which element has chemical symbol Au?", listOf("Silver", "Gold", "Argon", "Copper"), 1),
            TriviaQuestion("In bowling, how many pins form a full rack?", listOf("8", "9", "10", "12"), 2),
            TriviaQuestion("Who painted the Mona Lisa?", listOf("Picasso", "Monet", "Van Gogh", "Da Vinci"), 3),
            TriviaQuestion("Which planet has the most moons?", listOf("Earth", "Mars", "Saturn", "Mercury"), 2),
            TriviaQuestion("What is the hardest natural substance?", listOf("Quartz", "Diamond", "Iron", "Granite"), 1),
            TriviaQuestion("How many players are on a soccer team on field?", listOf("9", "10", "11", "12"), 2),
            TriviaQuestion("Which continent is the Sahara Desert in?", listOf("Asia", "Africa", "Australia", "Europe"), 1),
            TriviaQuestion("What is the boiling point of water in Celsius?", listOf("90°C", "100°C", "110°C", "212°C"), 1),
            TriviaQuestion("Which instrument has 88 keys?", listOf("Violin", "Harp", "Piano", "Flute"), 2),
            TriviaQuestion("What is the fastest land animal?", listOf("Cheetah", "Gazelle", "Horse", "Ostrich"), 0),
            TriviaQuestion("Which metal is liquid at room temperature?", listOf("Lead", "Mercury", "Zinc", "Tin"), 1)
        )
    }
}
