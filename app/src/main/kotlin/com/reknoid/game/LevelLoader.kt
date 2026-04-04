package com.reknoid.game

fun generateEggsFromLevel(level: Level): List<Egg> {
    val eggs = mutableListOf<Egg>()

    val brickWidth = 100f
    val brickHeight = 40f

    var id = 0

    level.layout.forEachIndexed { rowIndex, row ->
        row.forEachIndexed { colIndex, type ->

            if (type == BrickType.EMPTY) return@forEachIndexed

            val x = colIndex * brickWidth
            val y = rowIndex * brickHeight

            eggs.add(
                createEggFromBrick(
                    id = id++,
                    x = x,
                    y = y,
                    width = brickWidth,
                    height = brickHeight,
                    type = type,
                    row = rowIndex
                )
            )
        }
    }

    return eggs
}