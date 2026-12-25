package com.meet11.krono.core.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.ui.unit.dp

object KronoShape {
    val CardCorner = 36.dp
    val BoxCorner = 28.dp

    val card = RoundedCornerShape(CardCorner)
    val box = RoundedCornerShape(BoxCorner)
    val control = RoundedCornerShape(18.dp)
    val chip = RoundedCornerShape(14.dp)
    val sheet = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp)
    val bar = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
}

val MaterialShapes = Shapes(
    extraSmall = KronoShape.control,
    small = KronoShape.control,
    medium = KronoShape.control,
    large = KronoShape.box,
    extraLarge = KronoShape.box
)
