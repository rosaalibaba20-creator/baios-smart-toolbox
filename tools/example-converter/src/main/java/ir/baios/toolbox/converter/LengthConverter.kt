package ir.baios.toolbox.converter

object LengthConverter {
    fun metersToCentimeters(meters: Double): Double? {
        val result = meters * 100.0
        return result.takeIf { it.isFinite() }
    }
}
