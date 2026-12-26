package de.mohit.locmock.feature.mapboxsetup.ui.models

private const val VISIBLE_PREFIX_LENGTH = 7
private const val VISIBLE_SUFFIX_LENGTH = 4
private const val MASK = "••••"

/**
 * Masks a token for display, so only its start and its last characters remain visible, e.g.
 * `pk.eyJ1••••abcd`. Short tokens keep only the `pk.` prefix visible.
 *
 * @param token The token to mask.
 * @return The masked token.
 */
fun maskToken(token: String): String =
    if (token.length <= VISIBLE_PREFIX_LENGTH + VISIBLE_SUFFIX_LENGTH) {
        token.take(3) + MASK
    } else {
        token.take(VISIBLE_PREFIX_LENGTH) + MASK + token.takeLast(VISIBLE_SUFFIX_LENGTH)
    }
