package com.example

import com.example.apps.system.parsePeHeader
import com.example.apps.utilities.MathExpressionParser
import com.example.core.model.BharatAppId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayInputStream

class ExampleUnitTest {
    @Test
    fun `all 21 built-in desktop applications are registered`() {
        assertEquals(21, BharatAppId.entries.size)
        assertTrue(BharatAppId.entries.any { it == BharatAppId.BROWSER })
        assertTrue(BharatAppId.entries.any { it == BharatAppId.TERMINAL })
        assertTrue(BharatAppId.entries.any { it == BharatAppId.EXE_COMPATIBILITY })
    }

    @Test
    fun `scientific calculator parser evaluates arithmetic and functions`() {
        assertEquals(14.0, MathExpressionParser("2+3*4").parse(), 0.0001)
        assertEquals(20.0, MathExpressionParser("(2+3)*4").parse(), 0.0001)
        assertEquals(5.0, MathExpressionParser("sqrt(25)").parse(), 0.0001)
        assertEquals(8.0, MathExpressionParser("2^3").parse(), 0.0001)
        assertEquals(1.0, MathExpressionParser("sin(90)").parse(), 0.0001)
    }

    @Test
    fun `pe header parser detects valid x64 windows executable and rejects non-pe bytes`() {
        val nonPe = parsePeHeader("readme.txt", 10L, ByteArrayInputStream("hello".toByteArray()))
        assertFalse(nonPe.isValidMzHeader)
        assertFalse(nonPe.isValidPeSignature)

        // Construct minimal valid MZ + PE32+ (AMD64) header
        val bytes = ByteArray(256)
        bytes[0] = 0x4D // 'M'
        bytes[1] = 0x5A // 'Z'
        bytes[0x3C] = 0x80.toByte() // PE offset = 128
        bytes[128] = 0x50 // 'P'
        bytes[129] = 0x45 // 'E'
        bytes[130] = 0x00
        bytes[131] = 0x00
        // COFF Machine = 0x8664 (AMD64) little-endian
        bytes[132] = 0x64
        bytes[133] = 0x86.toByte()
        // NumberOfSections = 4
        bytes[134] = 0x04
        bytes[135] = 0x00
        // Optional header starts at 152, Subsystem at +68 = 220 -> 2 (Windows GUI)
        bytes[220] = 0x02
        bytes[221] = 0x00

        val pe = parsePeHeader("sample.exe", bytes.size.toLong(), ByteArrayInputStream(bytes))
        assertTrue(pe.isValidMzHeader)
        assertTrue(pe.isValidPeSignature)
        assertTrue(pe.machineArch.contains("x86_64"))
        assertEquals("Windows GUI", pe.subsystem)
        assertEquals(4, pe.sectionsCount)
    }
}
