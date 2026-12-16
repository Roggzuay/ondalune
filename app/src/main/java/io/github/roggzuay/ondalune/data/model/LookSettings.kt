package io.github.roggzuay.ondalune.data.model

/** How colours are made from a seed. One to one with materialkolor's styles, so the model holds no library type. */
enum class ThemePalette(val label: String) {
    TONAL_SPOT("Tonal spot"),
    NEUTRAL("Neutral"),
    VIBRANT("Vibrant"),
    EXPRESSIVE("Expressive"),
    RAINBOW("Rainbow"),
    FRUIT_SALAD("Fruit salad"),
    MONOCHROME("Monochrome"),
    FIDELITY("Fidelity"),
    CONTENT("Content")
}

/** CALM uses Material's standard motion instead of the springy one. */
enum class MotionStyle(val label: String) { EXPRESSIVE("Expressive"), CALM("Calm") }

/** How the Your Mix covers are laid out; [pieceCount] covers are shown. */
enum class HeroLayout(val label: String, val pieceCount: Int) {
    SCATTER("Scatter", 5),
    ORBIT("Orbit", 6),
    STACK("Stack", 4),
    MOSAIC("Mosaic", 6),
    BLOOM("Bloom", 6),
    SKYLINE("Skyline", 5),
    DUO("Duo", 2),
    CONFETTI("Confetti", 8)
}

/** The family of shapes the Your Mix covers are cut into. */
enum class HeroShapeSet(val label: String) {
    CLASSIC("Classic"),
    PETALS("Petals"),
    SPIKY("Spiky"),
    GEOMETRIC("Geometric"),
    PIXEL("Pixel"),
    MIXED("Mixed")
}

/** EACH_MIX deals a new layout and shape set with every new mix. */
enum class HeroVariety { FIXED, EACH_MIX }

/**
 * Container behind the playing track's row. FIXED is the same vivid tone in light and dark mode,
 * so the row reads as a lit tile; SOFT is a translucent wash with only the title and bars in the accent.
 */
enum class NowPlayingRow(val label: String) {
    FIXED("Vivid"), TONAL("Tinted"), TERTIARY("Second colour"), SOLID("Solid"), SOFT("Soft")
}

/** Silhouette used to cut artwork. */
enum class ArtShape(val label: String) {
    SQUIRCLE("Squircle"), ROUNDED("Rounded"), SQUARE("Square"), CIRCLE("Circle"), PILL("Pill"), FLOWER("Flower"),
    COOKIE("Cookie"), CLOVER("Clover"), SUNNY("Sunny"), PUFFY("Puffy"), GEM("Gem"), ARCH("Arch"), MIXED("Mixed")
}

/** A picked colour as it is stored and shared: #RRGGBB. */
val ColorSeedPattern = Regex("^#[0-9A-Fa-f]{6}$")
