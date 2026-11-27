package com.tt990.launcher.theme

import android.graphics.Color

/**
 * A colour variation of the Gloss theme (2a).
 * - bg: idle background, vertical gradient top / middle / bottom.
 * - menu: menu background, radial gradient centre / middle / edge.
 * - gel: the accent gel (soft-key pill, selection): top, base, low (hard stop at 50%), border.
 */
class GlossPalette(
    val name: String,
    bg: List<String>, menu: List<String>, gel: List<String>,
    ink: String = "#2E2550", dim: String = "#B0B8C6",
) {
    val bg = bg.map(::c).toIntArray()
    val menu = menu.map(::c).toIntArray()
    val gelTop = c(gel[0]); val gelBase = c(gel[1]); val gelLow = c(gel[2]); val gelBorder = c(gel[3])
    val ink = c(ink); val dim = c(dim)

    companion object {
        private fun c(s: String) = Color.parseColor(s)

        val ALL = listOf(
            GlossPalette("Baby Blue", listOf("#AED6F7", "#CFE6FF", "#E8DDFF"), listOf("#FFFFFF", "#EEEAFC", "#CFC8F2"),
                listOf("#E3F2FF", "#AED6F7", "#92C3EE", "#6A9CC9")),
            GlossPalette("Lilac", listOf("#D9BDF5", "#EBDDFB", "#FFE3EE"), listOf("#FFFFFF", "#F5EEFF", "#DCC8F5"),
                listOf("#F5E8FF", "#DDBDF5", "#C9A2EC", "#9C78C4")),
            GlossPalette("Bubblegum", listOf("#F9B8D0", "#FFDDE9", "#FFF0D9"), listOf("#FFFFFF", "#FFF0F5", "#F5C8DA"),
                listOf("#FFE3EE", "#F9B8D0", "#EE9CBB", "#C77A99")),
            GlossPalette("Mint", listOf("#AEE8CB", "#D6F5E6", "#E3F2FF"), listOf("#FFFFFF", "#EEFBF4", "#C4EBD8"),
                listOf("#E3FAEE", "#AEE8CB", "#94DDB8", "#6AAE8C")),
            GlossPalette("Silver", listOf("#C6CDD8", "#E6EAF0", "#F5F7FA"), listOf("#FFFFFF", "#F0F2F6", "#CDD3DD"),
                listOf("#E3F2FF", "#AED6F7", "#92C3EE", "#6A9CC9")),
        )
    }
}
