package com.torjanan.tjchatt.ui.components

import kotlin.random.Random
import com.torjanan.tjchatt.ui.theme.accent

/**
 * Pure per-launch variant planner for the dream-world splash entry.
 * Every launch seeds from System.nanoTime (plus a random salt) so the
 * aurora palette, shooting star, fireflies and portal timing differ each
 * time, while staying inside the fixed 3.3s splash budget (Abdul, 2026-12-27: +1.5s) and keeping the
 * TJ violet/pink identity. No Android/Compose types here: fully unit-testable.
 */
object DreamEntryPlanner {

    /** Total splash budget; the portal must finish inside it. */
    const val SPLASH_BUDGET_MS = 3300

    /** Aurora hue families, all inside the TJ violet/pink/gold identity. */
    enum class AuroraPalette { VIOLET_PINK, INDIGO_MAGENTA, PURPLE_GOLD, VIOLET_CYAN }

    data class Firefly(
        /** Position as a fraction of screen width/height, 0f..1f. */
        val xFraction: Float,
        val yFraction: Float,
        /** Twinkle/drift phase offset in radians, 0..2π. */
        val phaseRadians: Float,
        /** Palette slot 0..2 (primary/secondary/accent of the aurora). */
        val colorSlot: Int,
        /** Relative glow size, 0.7..1.4. */
        val scale: Float
    )

    data class ShootingStar(
        /** When in the splash the streak starts, ms from entry. */
        val startDelayMs: Int,
        /** Streak duration, ms. startDelayMs + durationMs <= budget. */
        val durationMs: Int,
        /** Start point + travel, as screen fractions. */
        val startXFraction: Float,
        val startYFraction: Float,
        val travelXFraction: Float,
        val travelYFraction: Float
    )

    data class DreamVariant(
        val palette: AuroraPalette,
        /** Aurora band tilt, degrees, -18..18. */
        val auroraTiltDegrees: Float,
        /** Aurora drift speed multiplier, 0.8..1.3. */
        val auroraSpeed: Float,
        val shootingStar: ShootingStar,
        val fireflies: List<Firefly>,
        /** Portal zoom duration, ms; always <= SPLASH_BUDGET_MS - 250. */
        val portalDurationMs: Int,
        /** Portal starting scale, 0.78..0.88 (ends at 1f). */
        val portalStartScale: Float,
        /** Medallion pulse period, ms, 1300..1900. */
        val pulsePeriodMs: Int
    )

    /** Seed for a fresh launch: unpredictable across launches. */
    fun launchSeed(): Long = System.nanoTime() xor (Random.nextLong() shl 1)

    fun plan(seed: Long): DreamVariant {
        val random = Random(seed)
        val palette = AuroraPalette.entries[random.nextInt(AuroraPalette.entries.size)]

        val starDuration = random.nextInt(420, 721)
        val starStart = random.nextInt(150, SPLASH_BUDGET_MS - starDuration - 120)
        val starFromLeft = random.nextBoolean()
        val shootingStar = ShootingStar(
            startDelayMs = starStart,
            durationMs = starDuration,
            startXFraction = if (starFromLeft) random.nextFloatIn(0.05f, 0.35f)
            else random.nextFloatIn(0.65f, 0.95f),
            startYFraction = random.nextFloatIn(0.06f, 0.30f),
            travelXFraction = (if (starFromLeft) 1f else -1f) * random.nextFloatIn(0.35f, 0.60f),
            travelYFraction = random.nextFloatIn(0.10f, 0.24f)
        )

        val fireflyCount = random.nextInt(6, 11)
        val fireflies = List(fireflyCount) {
            Firefly(
                xFraction = random.nextFloatIn(0.06f, 0.94f),
                yFraction = random.nextFloatIn(0.12f, 0.90f),
                phaseRadians = random.nextFloatIn(0f, (2.0 * Math.PI).toFloat()),
                colorSlot = random.nextInt(3),
                scale = random.nextFloatIn(0.7f, 1.4f)
            )
        }

        return DreamVariant(
            palette = palette,
            auroraTiltDegrees = random.nextFloatIn(-18f, 18f),
            auroraSpeed = random.nextFloatIn(0.8f, 1.3f),
            shootingStar = shootingStar,
            fireflies = fireflies,
            portalDurationMs = random.nextInt(1800, SPLASH_BUDGET_MS - 250),
            portalStartScale = random.nextFloatIn(0.78f, 0.88f),
            pulsePeriodMs = random.nextInt(1300, 1901)
        )
    }

    private fun Random.nextFloatIn(from: Float, until: Float): Float =
        from + nextFloat() * (until - from)
}
