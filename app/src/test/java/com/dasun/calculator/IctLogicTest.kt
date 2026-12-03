package com.dasun.calculator

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class IctLogicTest {

    @Test
    fun decimalToBinaryOctalHexConversion() {
        val res = IctLogic.convertBase("255", BaseSystem.DEC)
        assertEquals("255", res.dec)
        assertEquals("1111 1111", res.bin)
        assertEquals("377", res.oct)
        assertEquals("FF", res.hex)
        assertFalse(res.isError)
    }

    @Test
    fun hexToBinaryDecimalConversion() {
        val res = IctLogic.convertBase("A0", BaseSystem.HEX)
        assertEquals("160", res.dec)
        assertEquals("1010 0000", res.bin)
        assertEquals("240", res.oct)
        assertEquals("A0", res.hex)
        assertFalse(res.isError)
    }

    @Test
    fun binaryToDecimalConversion() {
        val res = IctLogic.convertBase("1010", BaseSystem.BIN)
        assertEquals("10", res.dec)
        assertEquals("1010", res.bin)
        assertEquals("12", res.oct)
        assertEquals("A", res.hex)
    }

    @Test
    fun invalidDigitForBaseValidation() {
        assertTrue(IctLogic.isValidDigitForBase('1', BaseSystem.BIN))
        assertFalse(IctLogic.isValidDigitForBase('2', BaseSystem.BIN))

        assertTrue(IctLogic.isValidDigitForBase('7', BaseSystem.OCT))
        assertFalse(IctLogic.isValidDigitForBase('8', BaseSystem.OCT))

        assertTrue(IctLogic.isValidDigitForBase('9', BaseSystem.DEC))
        assertFalse(IctLogic.isValidDigitForBase('A', BaseSystem.DEC))

        assertTrue(IctLogic.isValidDigitForBase('F', BaseSystem.HEX))
    }

    @Test
    fun storageUnitConversionMegabytes() {
        val res = IctLogic.convertStorage("1", StorageUnit.MB)
        assertEquals("1000000", res.byte)
        assertEquals("8000000", res.bit)
        assertEquals("1", res.mb)
    }
}
