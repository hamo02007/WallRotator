package com.m7md.wallrotator.clock

/** Hand shapes (inspired by classic clock-hand catalogues). */
enum class HandStyle(val id: String, val title: String) {
    AUTO("auto", "تلقائي"),
    BATON("baton", "عصا"),
    DAUPHINE("dauphine", "دوفين"),
    SWORD("sword", "سيف"),
    SKELETON("skeleton", "مفرّغ"),
    ARROW("arrow", "سهم طيار"),
    LEAF("leaf", "ورقة"),
    LOLLIPOP("lollipop", "مصاصة"),
    BREGUET("breguet", "بريجيه"),
    SPADE("spade", "بستوني"),
    FLEUR("fleur", "زخرفة");

    fun resolve(face: ClockFace): HandStyle = if (this == AUTO) face.defaultHands else this

    companion object {
        fun byId(id: String?): HandStyle = entries.firstOrNull { it.id == id } ?: AUTO
    }
}

/** Every clock face of the app. Coordinates of all faces: radius 500 units. */
enum class ClockFace(
    val id: String,
    val title: String,
    val analog: Boolean,
    val tall: Boolean,
    val defaultAccent: Int,
    val defaultHands: HandStyle,
    val animated: Boolean,
) {
    APPLE_TALL("apple_tall", "ديجيتال طويل (Apple Watch)", false, false, 0xFF1EA7FF.toInt(), HandStyle.BATON, false),
    IOS("ios", "آيفون أفقي", false, false, 0xFFFFFFFF.toInt(), HandStyle.BATON, false),
    ONE_UI("one_ui", "سامسونج رأسي", false, false, 0xFFFFD60A.toInt(), HandStyle.BATON, false),
    LCD_SPORT("lcd_sport", "LCD رياضي", false, false, 0xFF9BEA2C.toInt(), HandStyle.BATON, false),
    WHITE_DIGITAL("white_digital", "ديجيتال أبيض كبير", false, false, 0xFFE53935.toInt(), HandStyle.BATON, false),
    NEON_TUNNEL("neon_tunnel", "نيون نفق", false, true, 0xFFFF5A1F.toInt(), HandStyle.BATON, false),
    GSHOCK("gshock", "G-Shock أحمر", true, false, 0xFFE4282F.toInt(), HandStyle.SWORD, false),
    ORANGE_MULTI("orange_multi", "متعدد العدادات برتقالي", true, false, 0xFFFF6A13.toInt(), HandStyle.SKELETON, false),
    RED_SPORT("red_sport", "رياضي أحمر", true, false, 0xFFE02020.toInt(), HandStyle.SWORD, false),
    STENCIL_SPORT("stencil_sport", "ستنسل رياضي", true, false, 0xFFE53935.toInt(), HandStyle.SKELETON, false),
    PILOT("pilot", "ساعة طيار", true, false, 0xFFDDE6B0.toInt(), HandStyle.SWORD, false),
    MILITARY("military", "كرونوغراف عسكري", true, false, 0xFF6EC2B5.toInt(), HandStyle.BATON, false),
    SKELETON_GEARS("skeleton_gears", "تروس ميكانيكية", true, false, 0xFFD1B26F.toInt(), HandStyle.DAUPHINE, true),
    CLASSIC("classic", "كلاسيك أرقام", true, false, 0xFFD32F2F.toInt(), HandStyle.SPADE, false),
    ROMAN("roman", "روماني مزخرف", true, false, 0xFFD1B26F.toInt(), HandStyle.FLEUR, false),
    VINTAGE("vintage", "محفور قديم", true, false, 0xFF6D6D6D.toInt(), HandStyle.BREGUET, false),
    MATH_DARK("math_dark", "رياضيات خشب", true, false, 0xFFD8B26E.toInt(), HandStyle.LEAF, false),
    MATH_WHITE("math_white", "رياضيات تفاضل", true, false, 0xFF111111.toInt(), HandStyle.BATON, false),
    MATH_ADVANCED("math_advanced", "رياضيات متقدمة", true, false, 0xFFE53935.toInt(), HandStyle.BATON, false),
    MATH_CHALK("math_chalk", "سبورة حساب", true, false, 0xFFFFFFFF.toInt(), HandStyle.SWORD, false),
    MINIMAL("minimal", "عقارب بسيطة", true, false, 0xFFFF9F0A.toInt(), HandStyle.BATON, false);

    companion object {
        fun byId(id: String?): ClockFace = entries.firstOrNull { it.id == id } ?: APPLE_TALL
    }
}

data class ClockConfig(
    val face: ClockFace = ClockFace.APPLE_TALL,
    val hands: HandStyle = HandStyle.AUTO,
    val accent: Int = 0,
    val sizePct: Int = 100,
    val posX: Int = 50,
    val posY: Int = 32,
    val dialAlpha: Int = 100,
    val sweep: Boolean = true,
    val seconds: Boolean = true,
    val h24: Boolean = false,
    val react: Boolean = true,
) {
    /** True when the clock must be redrawn every frame. */
    val needsFrames: Boolean
        get() = face.animated || (face.analog && seconds && sweep)
}
