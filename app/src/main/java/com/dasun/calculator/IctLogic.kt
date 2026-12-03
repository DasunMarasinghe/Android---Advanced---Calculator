package com.dasun.calculator

import java.math.BigDecimal
import java.math.BigInteger
import java.math.RoundingMode

enum class AppMode(val title: String) {
    STANDARD("Standard"),
    SCIENTIFIC("Scientific"),
    BASE_CONVERTER("Base (BIN/HEX)"),
    DATA_STORAGE("Data Storage")
}

enum class BaseSystem(val radix: Int, val label: String) {
    DEC(10, "Decimal (Base 10)"),
    BIN(2, "Binary (Base 2)"),
    OCT(8, "Octal (Base 8)"),
    HEX(16, "Hexadecimal (Base 16)")
}

data class BaseConversionResult(
    val dec: String = "0",
    val bin: String = "0",
    val oct: String = "0",
    val hex: String = "0",
    val isError: Boolean = false,
    val errorMessage: String = ""
)

enum class StorageUnit(val label: String, val symbol: String, val bytesMultiplier: BigDecimal) {
    BIT("Bit", "b", BigDecimal("0.125")),
    BYTE("Byte", "B", BigDecimal("1")),
    KIB("Kibibyte", "KiB", BigDecimal("1024")),
    KB("Kilobyte", "KB", BigDecimal("1000")),
    MIB("Mebibyte", "MiB", BigDecimal("1048576")),
    MB("Megabyte", "MB", BigDecimal("1000000")),
    GIB("Gibibyte", "GiB", BigDecimal("1073741824")),
    GB("Gigabyte", "GB", BigDecimal("1000000000")),
    TIB("Tebibyte", "TiB", BigDecimal("1099511627776")),
    TB("Terabyte", "TB", BigDecimal("1000000000000"))
}

data class StorageConversionResult(
    val bit: String = "0",
    val byte: String = "0",
    val kib: String = "0",
    val kb: String = "0",
    val mib: String = "0",
    val mb: String = "0",
    val gib: String = "0",
    val gb: String = "0"
)

object IctLogic {

    fun convertBase(input: String, fromBase: BaseSystem): BaseConversionResult {
        val cleanInput = input.trim().replace(" ", "")
        if (cleanInput.isEmpty()) {
            return BaseConversionResult("0", "0", "0", "0")
        }
        return try {
            val value = BigInteger(cleanInput, fromBase.radix)
            val binStr = value.toString(2)
            val formattedBin = formatBinary(binStr)
            BaseConversionResult(
                dec = value.toString(10),
                bin = formattedBin,
                oct = value.toString(8),
                hex = value.toString(16).uppercase(),
                isError = false
            )
        } catch (_: NumberFormatException) {
            BaseConversionResult(
                isError = true,
                errorMessage = "Invalid ${fromBase.name} input"
            )
        }
    }

    private fun formatBinary(bin: String): String {
        if (bin.isEmpty()) return "0"
        val padding = (4 - bin.length % 4) % 4
        val padded = "0".repeat(padding) + bin
        return padded.chunked(4).joinToString(" ")
    }

    fun convertStorage(inputAmount: String, fromUnit: StorageUnit): StorageConversionResult {
        val clean = inputAmount.trim()
        if (clean.isEmpty()) return StorageConversionResult()
        val num = clean.toBigDecimalOrNull() ?: return StorageConversionResult()

        // Convert to bytes first
        val totalBytes = num.multiply(fromUnit.bytesMultiplier)

        fun formatUnit(unit: StorageUnit): String {
            val converted = totalBytes.divide(unit.bytesMultiplier, 8, RoundingMode.HALF_UP)
            return Evaluator.format(converted)
        }

        return StorageConversionResult(
            bit = formatUnit(StorageUnit.BIT),
            byte = formatUnit(StorageUnit.BYTE),
            kib = formatUnit(StorageUnit.KIB),
            kb = formatUnit(StorageUnit.KB),
            mib = formatUnit(StorageUnit.MIB),
            mb = formatUnit(StorageUnit.MB),
            gib = formatUnit(StorageUnit.GIB),
            gb = formatUnit(StorageUnit.GB)
        )
    }

    fun isValidDigitForBase(digit: Char, base: BaseSystem): Boolean {
        return when (base) {
            BaseSystem.BIN -> digit in "01"
            BaseSystem.OCT -> digit in "01234567"
            BaseSystem.DEC -> digit in "0123456789"
            BaseSystem.HEX -> digit in "0123456789ABCDEF"
        }
    }
}
