package com.tt990.launcher.theme

import android.graphics.Color

/**
 * A colour variation of the Y2K Desktop theme (2di and its variants A/B/C).
 * - stripes: the 3 colours of the striped border; desktop: the desktop fill.
 * - title: title-bar gradient (left, right).
 * - space / star: starfield pane background and the second star colour.
 * - marquee: background, text/border.
 * - glitter: clock text; glow1/glow2: its glow; date: small glitter text.
 * - heart: glossy heart (light, dark). art: art panel border and translucent fill.
 * - deskShadow: text shadow on the desktop. ring / ringGlow: selected orb rings.
 */
class Y2kPalette(
    val name: String,
    stripes: List<String>, desktop: String, title: List<String>,
    space: String, star: String, marquee: List<String>,
    glitter: String, glow1: String, glow2: String, date: String,
    heart: List<String>, artBorder: String, artFill: Int,
    deskShadow: String, ring: String, ringGlow: String,
) {
    val stripes = stripes.map(::c).toIntArray()
    val desktop = c(desktop)
    val title1 = c(title[0]); val title2 = c(title[1])
    val space = c(space); val star = c(star)
    val marqueeBg = c(marquee[0]); val marqueeFg = c(marquee[1])
    val glitter = c(glitter); val glow1 = c(glow1); val glow2 = c(glow2); val date = c(date)
    val heartLight = c(heart[0]); val heartDark = c(heart[1])
    val artBorder = c(artBorder); val artFill = artFill
    val deskShadow = c(deskShadow); val ring = c(ring); val ringGlow = c(ringGlow)

    companion object {
        private fun c(s: String) = Color.parseColor(s)

        val ALL = listOf(
            Y2kPalette("Hot Pink", listOf("#B98AE6", "#F4A6E8", "#8FB6F0"), "#EE9CF0", listOf("#F06BA8", "#FFB3D9"),
                "#120838", "#FFB3E6", listOf("#FF00A8", "#FFE600"),
                "#CFE8FF", "#FF7AD9", "#B04BFF", "#FFB3E6",
                listOf("#FF9ACB", "#D6307A"), "#FF7AD9", Color.argb(166, 74, 16, 110),
                "#6A1A6A", "#FF00A8", "#FF7AD9"),
            Y2kPalette("Pastel Dream", listOf("#C9B6F2", "#F8D6EF", "#B8E2D2"), "#F6C9EC", listOf("#C79BEA", "#F6C9EC"),
                "#2B2260", "#FFD1EC", listOf("#FFB8E0", "#4A1E6A"),
                "#FFFFFF", "#FFB8E0", "#C9A6FF", "#FFD1EC",
                listOf("#FFC4E0", "#F07AB0"), "#FFB8E0", Color.argb(140, 90, 60, 150),
                "#8A4A8A", "#C79BEA", "#FFB8E0"),
            Y2kPalette("Aqua Sky", listOf("#6FA8E0", "#BFE3F7", "#FFFFFF"), "#9ED3F2", listOf("#2F6FD0", "#8FC8F5"),
                "#081A44", "#A8E6FF", listOf("#0B6F8C", "#FFF27A"),
                "#FFFFFF", "#5FD8FF", "#7A6BFF", "#A8E6FF",
                listOf("#FFB3D9", "#E0478F"), "#5FD8FF", Color.argb(153, 20, 60, 130),
                "#1A4A7A", "#0B6F8C", "#5FD8FF"),
            Y2kPalette("Mint & Lilac", listOf("#B59BE8", "#D6F5E2", "#FFE38A"), "#BDEFD2", listOf("#8A5AD8", "#C9B0F2"),
                "#1E0E3E", "#C9F7D8", listOf("#7A4AD0", "#D8FF8A"),
                "#F0FFF4", "#8CF0B8", "#B07BFF", "#C9F7D8",
                listOf("#E5CCFF", "#9B6BE8"), "#8CF0B8", Color.argb(153, 60, 30, 110),
                "#2E6A4A", "#7A4AD0", "#8CF0B8"),
        )
    }
}
