package com.m7md.wallrotator.clock

import android.graphics.Canvas
import android.graphics.Color
import com.m7md.wallrotator.clock.Mx.abs
import com.m7md.wallrotator.clock.Mx.frac
import com.m7md.wallrotator.clock.Mx.i
import com.m7md.wallrotator.clock.Mx.integral
import com.m7md.wallrotator.clock.Mx.matrix
import com.m7md.wallrotator.clock.Mx.par
import com.m7md.wallrotator.clock.Mx.pow
import com.m7md.wallrotator.clock.Mx.prod
import com.m7md.wallrotator.clock.Mx.row
import com.m7md.wallrotator.clock.Mx.sqrt
import com.m7md.wallrotator.clock.Mx.sum
import com.m7md.wallrotator.clock.Mx.t
import com.m7md.wallrotator.clock.Mx.union

/** Every formula evaluates to its hour (index 0 = 12 o'clock). */
private object MathSets {

    // Wooden board (image 2)
    val dark: List<M> = listOf(
        sqrt("144"),
        pow(par(t("−1")), t("2")),
        t("3·2−4"),
        sqrt("27", index = "3"),
        row(frac("50", "2"), t("="), frac("100", "x")),
        frac("130", "26"),
        t("3!"),
        sqrt("49"),
        pow("2", "3"),
        row(frac("2", "3"), t("="), frac("6", "x")),
        row(pow("21", "0"), t("+"), pow("3", "2")),
        frac(t("100"), t("−89")),
    )

    // White calculus (image 3)
    val white: List<M> = listOf(
        frac(frac("30", "5"), frac("19", "38")),
        row(t("sin"), par(frac("π", "2"))),
        row(frac("d", "dx"), t("2x")),
        row(t("det"), matrix(listOf("5", "1"), listOf("7", "2"))),
        row(prod("n=1", "3"), frac("n+1", "n")),
        sqrt(sqrt(row(pow("7", "2"), t("+"), pow("24", "2")))),
        t("3!"),
        row(frac("1", "4"), t("×"), par(frac("8", "2"))),
        row(t("2"), par(pow("2", "2"))),
        row(integral("0", "3"), pow(i("x"), t("2")), t("dx")),
        row(sum("n=1", "4"), i("n")),
        abs(row(union("n=0", "10"), t("{n}"))),
    )

    // Advanced constants (image 4)
    val advanced: List<M> = listOf(
        frac(pow("π", "2"), row(integral("0", "∞"), frac(t("x dx"), t("sinh(√3 x)")))),
        row(t("−"), pow(i("e"), i("iπ"))),
        frac(t("γ"), row(integral("0", "∞"), frac(t("exp(−x²) − exp(−x)"), i("x")), t("dx"))),
        row(t("79 tan"), par(row(frac("π", "8"), t("−"), frac("5", "2"), t("arctan"), par(frac("1", "7"))))),
        frac(t("π"), row(sum("k=0", "∞"), frac(pow(par(t("−1")), t("k")), t("2k+1")))),
        frac(t("1"), row(t("tan"), par(row(frac("π", "16"), t("+"), frac("1", "4"), t("arctan"), frac("1", "239"))))),
        frac(t("π"), row(integral("0", "1"), frac(t("ln x"), t("x−1")), t("dx²"))),
        frac(t("1"), row(t("tan"), par(row(frac("π", "4"), t("− 2arctan"), frac("1", "3"))))),
        frac(pow("π", "2"), row(sum("k=0", "∞"), frac(t("1"), pow(par(t("2k+1")), t("2"))))),
        pow(par(row(t("tan"), par(frac("π", "9")), t("tan"), par(frac("2π", "9")), t("tan"), par(frac("4π", "9")))), t("4")),
        frac(t("π"), t("arccsc(2φ)")),
        row(pow("10", "12"), t("+"), pow("10", "7"), t("− 45"), sum("k=1", "999"), pow("csc", "4"), frac("kπ", "1000")),
    )

    // Chalkboard arithmetic (last image)
    val chalk: List<M> = listOf(
        t("10÷5×6"),
        t("2−3÷3"),
        t("1+2−1"),
        t("2÷2+2"),
        t("2×6÷3"),
        t("1+2×2"),
        t("9÷3×2"),
        t("9−4÷2"),
        pow("2", "3×1"),
        t("10−9÷9"),
        t("2×10÷2"),
        sqrt("10×12+1"),
    )

    /** Faint scribbles in the background of the chalkboard / wooden faces. */
    val scribbles: List<M> = listOf(
        row(t("lim"), pow(par(row(t("1+"), frac("1", "x"))), i("x")), t("= e")),
        t("6×2=12  6×3=18"),
        row(t("x ="), sqrt(i("a"))),
        row(frac("AD", "AB"), t("="), frac("DE", "BC")),
        row(t("AB ="), sqrt(row(pow("AC", "2"), t("+"), pow("BC", "2")))),
        t("(x+y)² − (x−y)²"),
        row(pow("a", "2"), t("+"), pow("b", "2"), t("="), pow("c", "2")),
        t("cos α = x"),
        t("sin²α + cos²α = 1"),
        row(pow(i("a"), t("n−m")), t("·"), frac("1", "tg α")),
        row(t("Σ"), t("V"), i("k")),
        row(t("f(x) ="), frac(t("x²+1"), t("x−1"))),
    )
}

private fun ClockPainter.mathRing(c: Canvas, set: List<M>, r: Float, size: Float, maxW: Float, color: Int) {
    for (k in set.indices) {
        val ang = k * 30f
        math.drawCentered(c, set[k], px(ang, r), py(ang, r), size, maxW, color)
    }
}

private fun ClockPainter.scribbles(c: Canvas, r: Float, color: Int, size: Float) {
    val spots = listOf(
        -120f to -170f, 110f to -190f, -170f to -60f, 150f to -70f, -60f to 30f, 120f to 40f,
        -160f to 120f, 70f to 140f, -40f to 210f, 30f to -110f, -20f to -240f, 180f to 190f,
    )
    for (k in spots.indices) {
        val (x, y) = spots[k]
        if (x * x + y * y < r * r) math.drawCentered(c, MathSets.scribbles[k], x, y, size, r * 0.9f, color)
    }
}

internal fun ClockPainter.faceMathDark(c: Canvas) {
    val ink = 0xFFF1E4C8.toInt()
    radialDisc(c, 500f, 0xFF2A2725.toInt(), 0xFF0F0E0D.toInt())
    math.typeface = Fonts.sansBold
    math.italicTypeface = Fonts.sansBold
    ring(c, 300f, 4f, a(ink, 0.8f))
    scribbles(c, 290f, a(ink, 0.6f), 26f)
    mathRing(c, MathSets.dark, 395f, 72f, 230f, ink)
    analogHands(c, 230f, 360f, 0xFFF5F5F5.toInt(), accent, widthScale = 0.9f, capColor = 0xFFEEEEEE.toInt())
}

internal fun ClockPainter.faceMathWhite(c: Canvas) {
    val ink = 0xFF111111.toInt()
    dial(c, 500f, 0xFFF7F7F5.toInt())
    math.typeface = Fonts.serif
    math.italicTypeface = Fonts.serifItalic
    mathRing(c, MathSets.white, 385f, 56f, 220f, ink)
    analogHands(c, 230f, 330f, accent, 0xFFE53935.toInt(), widthScale = 1.1f, capColor = accent)
}

internal fun ClockPainter.faceMathAdvanced(c: Canvas) {
    val ink = 0xFF111111.toInt()
    dial(c, 500f, 0xFFF4F4F2.toInt())
    ring(c, 490f, 20f, 0xFF1A1A1A.toInt())
    math.typeface = Fonts.serif
    math.italicTypeface = Fonts.serifItalic
    disc(c, 160f, 0xFFD7D7D7.toInt())
    ticks(c, 12, 140f, 160f, 4f, 0xFF333333.toInt())
    mathRing(c, MathSets.advanced, 345f, 42f, 255f, ink)
    analogHands(c, 150f, 290f, 0xFF111111.toInt(), accent, widthScale = 0.8f, capColor = 0xFF111111.toInt(), secLen = 330f)
}

internal fun ClockPainter.faceMathChalk(c: Canvas) {
    val chalk = 0xFFF2F2F2.toInt()
    radialDisc(c, 500f, 0xFF2B2D2E.toInt(), 0xFF111213.toInt())
    math.typeface = Fonts.sans
    math.italicTypeface = Fonts.sans
    scribbles(c, 330f, a(chalk, 0.25f), 30f)
    math.typeface = Fonts.sansBold
    math.italicTypeface = Fonts.sansBold
    mathRing(c, MathSets.chalk, 380f, 70f, 270f, chalk)
    analogHands(c, 230f, 360f, 0xFFDADADA.toInt(), Color.WHITE, widthScale = 0.9f, capColor = 0xFFCCCCCC.toInt())
}
