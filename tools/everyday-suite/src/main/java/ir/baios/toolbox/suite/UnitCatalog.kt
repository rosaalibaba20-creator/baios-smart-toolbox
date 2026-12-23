package ir.baios.toolbox.suite

import java.math.BigDecimal

// The original length tool keeps its ID and legacy behavior; do not duplicate it.
private val labels = mapOf(
    "Data size" to ("data-size" to "حجم داده"),
    "Data rate" to ("data-rate" to "سرعت انتقال داده"),
    "Time" to ("time" to "واحد زمان"),
    "Temperature" to ("temperature" to "دما"),
    "Mass" to ("mass" to "جرم"),
    "Speed" to ("speed" to "سرعت"),
    "Volume" to ("volume" to "حجم"),
    "Area" to ("area" to "مساحت"),
    "Pressure" to ("pressure" to "فشار"),
    "Energy" to ("energy" to "انرژی")
)

internal val unitTools: List<SuiteTool> = QUANTITIES.filter { it.name != "Length" }.map { quantity ->
    val (slug, label) = labels.getValue(quantity.name)
    val units = quantity.units.sortedBy { if (it.symbol == quantity.defaultUnit) 0 else 1 }
    SuiteTool(
        "baios.convert-$slug", "مبدل $label", "تبدیل مقدار به واحدهای دیگر در دستگاه",
        SuiteCategory.CONVERT, "devtoys:UnitConverterTool.kt",
        listOf(ToolField("مقدار", "1", FieldKind.NUMBER),
            ToolField("واحد مبدأ", units.first().symbol, FieldKind.CHOICE, units.map { it.symbol })),
        null
    ) { a ->
        val unit = units.first { it.symbol == a[1] }
        val value = parseQuantity(normalizeDigits(a[0])) ?: error("number")
        require(value.precision() <= 64 && value.scale() in -100..100)
        if (quantity.name == "Temperature") {
            require(convertUnit(value,unit,units.first{it.symbol=="K"}) >= BigDecimal.ZERO)
        }
        units.filter { it !== unit }.joinToString("\n") {
            it.symbol + ": " + formatQuantity(convertUnit(value, unit, it))
        }
    }
}
