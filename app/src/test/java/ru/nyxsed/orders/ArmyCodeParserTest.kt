package ru.nyxsed.orders

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test
import ru.nyxsed.orders.model.ArmyCodeParseException
import ru.nyxsed.orders.model.ArmyCodeParser
import java.io.ByteArrayOutputStream
import java.nio.charset.StandardCharsets
import java.util.Base64

class ArmyCodeParserTest {

    @Test
    fun parsesSimpleNomadsCode() {
        val data = ArmyCodeParser.parse("gfUGbm9tYWRzASCBLAEBAQACAIbiAQEAAIGeAQEA")

        assertEquals(501, data.sectorialId)
        assertEquals("nomads", data.sectorialName)
        assertEquals(" ", data.armyName)
        assertEquals(300, data.maxPoints)
        assertEquals(1, data.groups.size)
        val group = data.groups.single()
        assertEquals(1, group.number)
        assertEquals(false, group.isReinforcement)
        assertEquals(listOf("1762-1-1", "414-1-1"), group.members.map { "${it.unitId}-${it.groupId}-${it.optionId}" })
    }

    @Test
    fun parsesUrlEncodedMultiGroupCode() {
        val code = "glsKc2hhc3Zhc3RpaQdTaGFzIHYzgSwCAQEACgCCFQEEAACB9gEEAACCEAEDAACB9QEJAACB%2FQEBAACCFAEBAACCFAEBAACB9wEDAACCEAEEAACCDAEBAAIBAAYAgf8BAQAAhQoBAwAAhQoBCAAAhQoBBgAAhRABAgAAggEBhyUA"
        val data = ArmyCodeParser.parse(code)

        assertEquals(603, data.sectorialId)
        assertEquals("shasvastii", data.sectorialName)
        assertEquals("Shas v3", data.armyName)
        assertEquals(300, data.maxPoints)
        assertEquals(listOf(10, 6), data.groups.map { it.members.size })
    }

    @Test
    fun parsesLiteralPlusAndEncodedPadding() {
        val code = "gloFbW9yYXQhIE1vcmF0cyAzMDBwdCAtIFNpbmdsZSBTb2dlcmF0IHYygSwCAQEACgCCCgEFAACCBgEDAACGJAEBAACCEwEBAACB+QEBAACB+QEBAACB+QEBAACB/QECAACB+AEFAACCBwECAAIBAAUAgfEBBwAAgfEBCwAAhicBBAAAghQBAQAAgfgBBQA%3D"
        val data = ArmyCodeParser.parse(code)

        assertEquals(602, data.sectorialId)
        assertEquals("morat", data.sectorialName)
        assertEquals(" Morats 300pt - Single Sogerat v2", data.armyName)
        assertEquals(300, data.maxPoints)
        assertEquals(listOf(10, 5), data.groups.map { it.members.size })
    }

    @Test
    fun stripsArmyListUrlPrefix() {
        val bare = "gfUGbm9tYWRzASCBLAEBAQACAIbiAQEAAIGeAQEA"
        val fromUrl = ArmyCodeParser.parse("https://www.infinitytheuniverse.com/army/list/$bare")
        assertEquals(ArmyCodeParser.parse(bare), fromUrl)
    }

    @Test
    fun parsesN5SpecOpsModifiers() {
        val code = "gl0JbmV4dC13YXZlASCBLAEBAQABAIeBAQcAAQIjW3sidHlwZSI6InN0YXQiLCJzdGF0IjoiYnMiLCJxIjoxfV0aW3sidHlwZSI6InNraWxsIiwiaWQiOjY3fV0%3D"
        val data = ArmyCodeParser.parse(code)

        assertEquals(605, data.sectorialId)
        assertEquals("next-wave", data.sectorialName)
        assertEquals(300, data.maxPoints)
        assertEquals(1, data.groups.size)
        assertEquals(1, data.groups.single().members.size)
        val member = data.groups.single().members.single()
        assertEquals(1921, member.unitId)
        assertEquals(1, member.groupId)
        assertEquals(7, member.optionId)
    }

    @Test
    fun parsesClassicSpecOpsPayload() {
        val bytes = ByteArrayOutputStream().apply {
            write(106) // sectorialId
            writeString("test")
            write(0) // empty army name
            write(123) // maxPoints
            write(1) // one group
            write(1); write(1); write(0); write(2) // number, version=1, reinforcement=0, size=2
            // member 1: classic Spec-Ops (8 ints + 4 empty lists)
            write(byteArrayOf(0, 1, 1, 7, 1, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0))
            // member 2: regular trooper (legacy layout, no N5 modifier flag)
            write(byteArrayOf(0, 5, 1, 3, 0))
        }.toByteArray()
        val data = ArmyCodeParser.parse(Base64.getEncoder().encodeToString(bytes))

        val members = data.groups.single().members
        assertEquals(listOf("1-1-7", "5-1-3"), members.map { "${it.unitId}-${it.groupId}-${it.optionId}" })
    }

    @Test
    fun parsesReinforcementVersionGroups() {
        val code = "gloFbW9yYXQBIIEsBAEBAAMAhiQBAQAAggYBBwAAgewBCwACAQABAIYoAQIAAwEBAwCGTwEBAACGTgEBAACGTgEBAAQBAQIAhk0BAQAAhk0BAQA%3D"
        val data = ArmyCodeParser.parse(code)

        assertEquals(602, data.sectorialId)
        assertEquals(listOf(3, 1, 3, 2), data.groups.map { it.members.size })
        assertTrue(data.groups.any { it.isReinforcement })
    }

    @Test
    fun rejectsTrailingGarbage() {
        val valid = Base64.getDecoder().decode("gfUGbm9tYWRzASCBLAEBAQACAIbiAQEAAIGeAQEA")
        val corrupted = Base64.getEncoder().encodeToString(valid + byteArrayOf(99, 42))
        assertThrows(ArmyCodeParseException::class.java) {
            ArmyCodeParser.parse(corrupted)
        }
    }

    @Test
    fun rejectsInvalidCodes() {
        listOf("", "   ", "not-valid-base64!!!", "%ZZinvalid", "AQ==").forEach { code ->
            assertThrows(ArmyCodeParseException::class.java) {
                ArmyCodeParser.parse(code)
            }
        }
    }

    @Test
    fun emptyArmyNameIsReadAsNullOnlyWhenLengthIsZero() {
        val out = ByteArrayOutputStream()
        out.write(101)
        out.writeString("panoceania")
        out.writeString("")
        out.write(0x80)
        out.write(150) // maxPoints = 150 (two-byte varint)
        out.write(1)
        out.write(1); out.write(0); out.write(0) // group 1, version=0, 0 members
        val data = ArmyCodeParser.parse(Base64.getEncoder().encodeToString(out.toByteArray()))
        assertNull(data.armyName)
        assertTrue(data.groups.single().members.isEmpty())
    }

    private fun ByteArrayOutputStream.writeString(value: String) {
        val bytes = value.toByteArray(StandardCharsets.UTF_8)
        write(bytes.size)
        write(bytes)
    }
}
