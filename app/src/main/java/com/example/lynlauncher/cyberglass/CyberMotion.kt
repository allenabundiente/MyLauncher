package com.example.lynlauncher.cyberglass

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.SpringSpec
import androidx.compose.animation.core.spring

/** Short spring motion tokens for the Cyber Glass add-on. */
object CyberMotion {
    /** A short, lightly bouncy spring for small scale and press motion. */
    fun <T> springSpec(): SpringSpec<T> = spring(
        dampingRatio = Spring.DampingRatioMediumBouncy,
        stiffness = Spring.StiffnessMedium,
    )
}
