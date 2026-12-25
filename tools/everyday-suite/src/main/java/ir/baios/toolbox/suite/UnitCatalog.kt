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

private val unitNamesFa = mapOf(
    "ns" to "نانوثانیه", "µs" to "میکروثانیه", "ms" to "میلی‌ثانیه", "s" to "ثانیه",
    "min" to "دقیقه", "h" to "ساعت", "d" to "روز", "wk" to "هفته", "yr" to "سال (۳۶۵٫۲۵ روز)",
    "°C" to "سلسیوس", "°F" to "فارنهایت", "K" to "کلوین",
    "mg" to "میلی‌گرم", "g" to "گرم", "kg" to "کیلوگرم", "t" to "تن", "oz" to "اونس", "lb" to "پوند", "st" to "استون",
    "m/s" to "متر بر ثانیه", "km/h" to "کیلومتر بر ساعت", "mph" to "مایل بر ساعت", "kn" to "گره دریایی", "ft/s" to "فوت بر ثانیه",
    "mL" to "میلی‌لیتر", "L" to "لیتر", "m³" to "متر مکعب", "tsp" to "قاشق چای‌خوری آمریکا",
    "tbsp" to "قاشق غذاخوری آمریکا", "fl oz" to "اونس مایع آمریکا", "cup" to "پیمانه آمریکا", "gal" to "گالن آمریکا", "imp gal" to "گالن بریتانیا",
    "mm²" to "میلی‌متر مربع", "cm²" to "سانتی‌متر مربع", "m²" to "متر مربع", "ha" to "هکتار", "km²" to "کیلومتر مربع", "ft²" to "فوت مربع", "ac" to "ایکر", "mi²" to "مایل مربع",
    "Pa" to "پاسکال", "kPa" to "کیلوپاسکال", "bar" to "بار", "atm" to "اتمسفر", "psi" to "پوند بر اینچ مربع", "mmHg" to "میلی‌متر جیوه",
    "J" to "ژول", "kJ" to "کیلوژول", "cal" to "کالری", "kcal" to "کیلوکالری", "Wh" to "وات‌ساعت", "kWh" to "کیلووات‌ساعت", "eV" to "الکترون‌ولت"
)
private val prefixesFa = mapOf("" to "", "k" to "کیلو", "M" to "مگا", "G" to "گیگا", "T" to "ترا", "P" to "پتا", "E" to "اگزا",
    "Ki" to "کیبی", "Mi" to "مبی", "Gi" to "گیبی", "Ti" to "تبی", "Pi" to "پبی", "Ei" to "اگزبی")
private fun displayUnit(symbol: String): String {
    val direct=unitNamesFa[symbol]
    if(direct!=null) return direct+" ("+symbol+")"
    val core=symbol.removeSuffix("/s")
    val suffix=if(symbol.endsWith("/s"))" بر ثانیه" else ""
    val base=when { core.endsWith("bit")->"bit";core.endsWith("B")->"B";else->return symbol }
    val prefix=prefixesFa[core.removeSuffix(base)]?:return symbol
    return prefix+(if(base=="bit")"بیت" else "بایت")+suffix+" ("+symbol+")"
}

internal val unitTools: List<SuiteTool> = QUANTITIES.filter { it.name != "Length" }.map { quantity ->
    val (slug, label) = labels.getValue(quantity.name)
    val units = quantity.units.sortedBy { if (it.symbol == quantity.defaultUnit) 0 else 1 }
    SuiteTool(
        "baios.convert-$slug", "مبدل $label", "تبدیل مقدار به واحدهای دیگر در دستگاه",
        SuiteCategory.CONVERT, "devtoys:UnitConverterTool.kt",
        listOf(ToolField("مقدار", "1", FieldKind.NUMBER),
            ToolField("واحد مبدأ", displayUnit(units.first().symbol), FieldKind.CHOICE, units.map { displayUnit(it.symbol) })),
        null
    ) { a ->
        val unit = units.first { displayUnit(it.symbol) == a[1] }
        val value = parseQuantity(normalizeDigits(a[0])) ?: error("number")
        require(value.precision() <= 64 && value.scale() in -100..100)
        if (quantity.name == "Temperature") {
            require(convertUnit(value,unit,units.first{it.symbol=="K"}) >= BigDecimal.ZERO)
        }
        units.filter { it !== unit }.joinToString("\n") {
            displayUnit(it.symbol) + ": " + formatQuantity(convertUnit(value, unit, it))
        }
    }
}
