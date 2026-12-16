package com.coredumped.project.navigation

import androidx.lifecycle.Lifecycle
import androidx.navigation.NavController

/**
 * True only when the current screen is fully on-screen (enter/exit transition finished).
 * While a screen is animating in or out, its back-stack entry is capped below RESUMED,
 * so taps landing during the ~300 ms transition are ignored instead of being applied
 * to the wrong screen.
 */
private fun NavController.isCurrentEntryResumed(): Boolean =
    currentBackStackEntry?.lifecycle?.currentState == Lifecycle.State.RESUMED

/**
 * Tap-safe replacement for [NavController.popBackStack].
 *
 * Children often double- or triple-tap. A raw `popBackStack()` from a second tap during the
 * exit animation pops the *previous* screen too, and on the root ("home") empties the back
 * stack, leaving a blank white screen. This guard:
 *  - never pops the last remaining destination, and
 *  - ignores taps while a navigation transition is still running.
 */
fun NavController.safePopBackStack(): Boolean {
    if (previousBackStackEntry == null) return false
    if (!isCurrentEntryResumed()) return false
    return popBackStack()
}

/**
 * Tap-safe navigation for menu tiles: ignores repeat taps while the transition runs and
 * never stacks a second copy of the same screen.
 */
fun NavController.safeNavigate(route: String) {
    if (!isCurrentEntryResumed()) return
    navigate(route) { launchSingleTop = true }
}
