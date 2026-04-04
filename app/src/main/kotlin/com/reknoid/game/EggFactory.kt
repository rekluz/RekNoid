package com.reknoid.game

import androidx.compose.ui.graphics.Color

fun createEggFromBrick(
    id: Int,
    x: Float,
    y: Float,
    width: Float,
    height: Float,
    type: BrickType,
    row: Int
): Egg {
    return when (type) {
        BrickType.EMPTY -> Egg(id, x, y, width, height, type, 0, Color.Transparent, 0, row, false)

        BrickType.NORMAL -> Egg(id, x, y, width, height, type, 1, Color.Green, 100, row)

        BrickType.STRONG_2 -> Egg(id, x, y, width, height, type, 2, Color.Yellow, 200, row)

        BrickType.STRONG_3 -> Egg(id, x, y, width, height, type, 3, Color.Red, 300, row)

        BrickType.INDESTRUCTIBLE -> Egg(id, x, y, width, height, type, Int.MAX_VALUE, Color.Gray, 0, row)

        BrickType.POWER_UP -> Egg(id, x, y, width, height, type, 1, Color.Cyan, 150, row)

        BrickType.EXPLOSIVE -> Egg(id, x, y, width, height, type, 1, Color.Magenta, 250, row)
    }
}