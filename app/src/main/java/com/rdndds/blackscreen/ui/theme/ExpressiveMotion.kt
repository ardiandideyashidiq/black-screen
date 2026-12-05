package com.rdndds.blackscreen.ui.theme

import androidx.compose.animation.core.SpringSpec
import androidx.compose.animation.core.spring
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize

/**
 * Exact Material 3 Expressive motion spring tokens.
 *
 * Spatial springs (damping 0.6 - 0.8) bounce naturally for geometry:
 * position, size, scale, rotation, and corner-radius morphs.
 *
 * Effects springs (damping 1.0) never overshoot and are used for color and opacity.
 */
object ExpressiveMotion {
    fun <T> defaultSpatial(): SpringSpec<T> = spring(
        dampingRatio = 0.8f,
        stiffness = 380f,
    )

    fun <T> fastSpatial(): SpringSpec<T> = spring(
        dampingRatio = 0.6f,
        stiffness = 800f,
    )

    fun <T> slowSpatial(): SpringSpec<T> = spring(
        dampingRatio = 0.8f,
        stiffness = 200f,
    )

    fun <T> defaultEffects(): SpringSpec<T> = spring(
        dampingRatio = 1.0f,
        stiffness = 1600f,
    )

    fun <T> fastEffects(): SpringSpec<T> = spring(
        dampingRatio = 1.0f,
        stiffness = 3800f,
    )

    fun <T> slowEffects(): SpringSpec<T> = spring(
        dampingRatio = 1.0f,
        stiffness = 800f,
    )

    fun dpFastSpatial(): SpringSpec<Dp> = fastSpatial()
    fun dpDefaultSpatial(): SpringSpec<Dp> = defaultSpatial()
    fun intSizeDefaultSpatial(): SpringSpec<IntSize> = defaultSpatial()
    fun intOffsetDefaultSpatial(): SpringSpec<IntOffset> = defaultSpatial()
}
