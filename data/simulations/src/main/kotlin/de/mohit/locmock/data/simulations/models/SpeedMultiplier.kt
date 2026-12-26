package de.mohit.locmock.data.simulations.models

/**
 * The factor by which the simulated speed is multiplied. Only the listed steps are allowed; faster
 * and slower move to the neighboring step and stay at the bounds.
 *
 * @property factor The multiplication factor applied to the simulated speed.
 */
enum class SpeedMultiplier(val factor: Double) {
    X0_25(0.25),
    X0_5(0.5),
    X1(1.0),
    X2(2.0),
    X4(4.0),
    X8(8.0),
    X16(16.0);

    /**
     * Returns the next higher step.
     *
     * @return The next higher multiplier, or this one if it is already the highest.
     */
    fun faster(): SpeedMultiplier = entries.getOrElse(ordinal + 1) { this }

    /**
     * Returns the next lower step.
     *
     * @return The next lower multiplier, or this one if it is already the lowest.
     */
    fun slower(): SpeedMultiplier = entries.getOrElse(ordinal - 1) { this }

    companion object {
        /** The multiplier used when none is specified. */
        val DEFAULT = X1

        /**
         * Finds the step with the given factor.
         *
         * @param factor The factor to look up, for example `2.0`.
         * @return The matching multiplier, or `null` if [factor] is not one of the steps.
         */
        fun fromFactor(factor: Double): SpeedMultiplier? = entries.firstOrNull { it.factor == factor }
    }
}
