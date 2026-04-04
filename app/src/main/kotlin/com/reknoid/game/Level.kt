package com.reknoid.game

data class Level(
    val id: Int,
    val name: String,
    val layout: List<List<BrickType>>,
    val difficulty: Int
)

enum class BrickType {
    EMPTY,
    NORMAL,
    STRONG_2,
    STRONG_3,
    INDESTRUCTIBLE,
    POWER_UP,
    EXPLOSIVE
}