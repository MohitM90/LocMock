package de.mohit.locmock.feature.editor.ui

import de.mohit.locmock.data.simulations.models.SpeedMultiplier
import java.math.BigDecimal

/**
 * Returns the factor of the multiplier without trailing zeros, e.g. `0.25`, `1`, or `16`.
 *
 * @return The factor as shown next to an `x`.
 */
fun SpeedMultiplier.toLabel(): String = BigDecimal.valueOf(factor).stripTrailingZeros().toPlainString()
