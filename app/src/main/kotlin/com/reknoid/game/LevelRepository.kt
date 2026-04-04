package com.reknoid.game

object LevelRepository {

    fun getLevel(level: Int): Level {
        return levels.getOrElse(level - 1) { levels.last() }
    }

    fun getAllLevels(): List<Level> = levels

    private val levels = listOf(

        // LEVEL 1 (VERY EASY)
        Level(
            id = 1,
            name = "Warmup",
            difficulty = 1,
            layout = grid(
                "........",
                "..NNNN..",
                "..NNNN..",
                "........"
            )
        ),

        // LEVEL 2
        Level(
            id = 2,
            name = "Getting There",
            difficulty = 2,
            layout = grid(
                "..NNNN..",
                "..NSSN..",
                "..NNNN..",
                "........"
            )
        ),

        // LEVEL 3
        Level(
            id = 3,
            name = "First Challenge",
            difficulty = 3,
            layout = grid(
                "..SSSS..",
                "..NNNN..",
                "..PPPP..",
                "........"
            )
        ),

        // LEVEL 4
        Level(
            id = 4,
            name = "Walls",
            difficulty = 4,
            layout = grid(
                "IIIIIIII",
                "..NNNN..",
                "..NNNN..",
                "IIIIIIII"
            )
        ),

        // LEVEL 5
        Level(
            id = 5,
            name = "Explosive Intro",
            difficulty = 5,
            layout = grid(
                "..EEEE..",
                "..NNNN..",
                "..SSSS..",
                "........"
            )
        ),

        // LEVEL 6
        Level(
            id = 6,
            name = "Mixed Chaos",
            difficulty = 6,
            layout = grid(
                "..NPNPN..",
                "..SSSS..",
                "..EEEE..",
                "........"
            )
        ),

        // LEVEL 7
        Level(
            id = 7,
            name = "Heavy Duty",
            difficulty = 7,
            layout = grid(
                "..TTTT..",
                "..SSSS..",
                "..NNNN..",
                "........"
            )
        ),

        // LEVEL 8
        Level(
            id = 8,
            name = "Fortress",
            difficulty = 8,
            layout = grid(
                "IIIIIIII",
                "..TTTT..",
                "..SSSS..",
                "IIIIIIII"
            )
        ),

        // LEVEL 9
        Level(
            id = 9,
            name = "Power Storm",
            difficulty = 9,
            layout = grid(
                "..PPPP..",
                "..EEEE..",
                "..SSSS..",
                "..NNNN.."
            )
        ),

        // LEVEL 10 (CHALLENGE)
        Level(
            id = 10,
            name = "REKnoid Trial",
            difficulty = 10,
            layout = grid(
                "IIIIIIII",
                "..TTTT..",
                "..EEEE..",
                "..PPPP..",
                "IIIIIIII"
            )
        )
    )

    /**
     * Legend:
     * . = EMPTY
     * N = NORMAL
     * S = STRONG_2
     * T = STRONG_3
     * I = INDESTRUCTIBLE
     * P = POWER_UP
     * E = EXPLOSIVE
     */
    private fun grid(vararg rows: String): List<List<BrickType>> {
        return rows.map { row ->
            row.map { char ->
                when (char) {
                    '.' -> BrickType.EMPTY
                    'N' -> BrickType.NORMAL
                    'S' -> BrickType.STRONG_2
                    'T' -> BrickType.STRONG_3
                    'I' -> BrickType.INDESTRUCTIBLE
                    'P' -> BrickType.POWER_UP
                    'E' -> BrickType.EXPLOSIVE
                    else -> BrickType.EMPTY
                }
            }
        }
    }
}