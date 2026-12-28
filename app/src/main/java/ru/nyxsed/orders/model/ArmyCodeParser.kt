package ru.nyxsed.orders.model

import java.net.URLDecoder
import java.nio.charset.StandardCharsets
import java.util.Base64

class ArmyCodeParseException(message: String) : Exception(message)

data class ArmyMember(
    val slotIndex: Int,
    val unitId: Int,
    val groupId: Int,
    val optionId: Int
)

data class ArmyCombatGroup(
    val number: Int,
    val isReinforcement: Boolean,
    val members: List<ArmyMember>
)

data class ArmyCodeData(
    val sectorialId: Int,
    val sectorialName: String,
    val armyName: String?,
    val maxPoints: Int,
    val groups: List<ArmyCombatGroup>
)

/**
 * Decodes a Corvus Belli Infinity Army list code.
 *
 * The code is Base64-encoded binary data (optionally URL-encoded and/or prefixed with
 * an infinitytheuniverse.com/army/list/ URL):
 * - integers are 1 byte for 0..127, otherwise 2 bytes: ((b1 & 0x7F) << 8) | b2;
 * - strings are a length integer followed by UTF-8 bytes.
 *
 * Layout:
 * header (sectorialId, sectorialName, armyName, maxPoints, combatGroupCount),
 * then for each combat group: groupNumber, version, [reinforcement if version == 1],
 * memberCount, members (slotIndex, unitId, groupId, optionId, classicSpecOpsFlag,
 * [classic Spec-Ops payload], [N5 modifier flag + JSON modifiers]).
 *
 * N5 added the modifier flag without bumping the header version, so parsing is tried
 * first with modifiers and then without, requiring the buffer to be fully consumed.
 */
object ArmyCodeParser {

    private val URL_PREFIX = Regex(
        "^(?i)(?:https?://)?(?:www\\.)?infinity(?:the)?universe\\.com/army/list/"
    )

    fun parse(code: String): ArmyCodeData {
        val bytes = decodeBase64(code)
        val reader = ByteReader(bytes)

        val sectorialId = reader.requiredInt("sectorialId")
        val sectorialNameLength = reader.requiredInt("sectorialNameLength")
        val sectorialName = reader.readStringOrNull(sectorialNameLength)
            ?: throw ArmyCodeParseException("Truncated string: sectorialName")
        val armyNameLength = reader.requiredInt("armyNameLength")
        val armyName = if (armyNameLength > 0) {
            reader.readStringOrNull(armyNameLength)
                ?: throw ArmyCodeParseException("Truncated string: armyName")
        } else {
            null
        }
        val maxPoints = reader.requiredInt("maxPoints")
        val groupCount = reader.requiredInt("combatGroupCount")
        if (groupCount <= 0 || groupCount > reader.remaining) {
            throw ArmyCodeParseException("Invalid combat group count: $groupCount")
        }

        val groupsStart = reader.position
        val groups = parseGroups(reader, groupsStart, groupCount, withSpecOpsModifiers = true)
            ?: parseGroups(reader, groupsStart, groupCount, withSpecOpsModifiers = false)
            ?: throw ArmyCodeParseException("Unsupported or corrupted army code")

        return ArmyCodeData(
            sectorialId = sectorialId,
            sectorialName = sectorialName,
            armyName = armyName,
            maxPoints = maxPoints,
            groups = groups
        )
    }

    private fun normalizeInput(code: String): String {
        val withoutPrefix = code.trim().replace(URL_PREFIX, "")
        return withoutPrefix.filterNot { it.isWhitespace() }
    }

    private fun decodeBase64(code: String): ByteArray {
        val normalized = normalizeInput(code)
        if (normalized.isEmpty()) throw ArmyCodeParseException("Empty army code")

        try {
            return Base64.getDecoder().decode(normalized)
        } catch (_: IllegalArgumentException) {
            // Corvus Belli sometimes returns URL-encoded Base64 (%2B, %2F, %3D).
            // Escape literal '+' before URLDecoder so it is not turned into a space.
        }

        return try {
            val urlDecoded = URLDecoder.decode(normalized.replace("+", "%2B"), StandardCharsets.UTF_8)
            Base64.getDecoder().decode(urlDecoded)
        } catch (e: Exception) {
            throw ArmyCodeParseException("Invalid Base64 army code: ${e.message}")
        }
    }

    private fun parseGroups(
        reader: ByteReader,
        start: Int,
        groupCount: Int,
        withSpecOpsModifiers: Boolean
    ): List<ArmyCombatGroup>? {
        reader.position = start
        val groups = ArrayList<ArmyCombatGroup>(groupCount)
        // Minimum bytes per member: slotIndex, unitId, groupId, optionId, classicSpecOpsFlag
        // plus the N5 modifier flag when it is expected.
        val minBytesPerMember = if (withSpecOpsModifiers) 6 else 5

        repeat(groupCount) {
            val groupNumber = reader.readIntOrNull() ?: return null
            val version = reader.readIntOrNull() ?: return null
            if (version != GROUP_VERSION_LEGACY && version != GROUP_VERSION_REINFORCEMENTS) return null

            var isReinforcement = false
            if (version == GROUP_VERSION_REINFORCEMENTS) {
                val reinforcement = reader.readIntOrNull() ?: return null
                if (reinforcement != 0 && reinforcement != 1) return null
                isReinforcement = reinforcement == 1
            }

            val memberCount = reader.readIntOrNull() ?: return null
            if (memberCount < 0 || memberCount > reader.remaining / minBytesPerMember) return null

            val members = ArrayList<ArmyMember>(memberCount)
            repeat(memberCount) {
                val member = readMember(reader, withSpecOpsModifiers) ?: return null
                members.add(member)
            }
            groups.add(
                ArmyCombatGroup(
                    number = groupNumber,
                    isReinforcement = isReinforcement,
                    members = members
                )
            )
        }

        if (reader.remaining != 0) return null
        return groups
    }

    private fun readMember(reader: ByteReader, withSpecOpsModifiers: Boolean): ArmyMember? {
        val slotIndex = reader.readIntOrNull() ?: return null
        val unitId = reader.readIntOrNull() ?: return null
        val groupId = reader.readIntOrNull() ?: return null
        val optionId = reader.readIntOrNull() ?: return null
        val classicSpecOpsFlag = reader.readIntOrNull() ?: return null

        if (unitId <= 0) return null

        when (classicSpecOpsFlag) {
            0 -> Unit
            1 -> if (!skipClassicSpecOps(reader)) return null
            else -> return null
        }

        if (withSpecOpsModifiers) {
            when (val modifierFlag = reader.readIntOrNull() ?: return null) {
                0 -> Unit
                1 -> if (!skipModifiers(reader)) return null
                else -> return null
            }
        }

        return ArmyMember(
            slotIndex = slotIndex,
            unitId = unitId,
            groupId = groupId,
            optionId = optionId
        )
    }

    /** Classic ITS Spec-Ops payload: 8 fixed integers followed by 4 integer lists. */
    private fun skipClassicSpecOps(reader: ByteReader): Boolean {
        repeat(8) {
            if (reader.readIntOrNull() == null) return false
        }
        repeat(4) {
            val count = reader.readIntOrNull() ?: return false
            if (count > reader.remaining) return false
            repeat(count) {
                if (reader.readIntOrNull() == null) return false
            }
        }
        return true
    }

    /** N5 Spec-Ops modifiers: count followed by length-prefixed JSON arrays. */
    private fun skipModifiers(reader: ByteReader): Boolean {
        val modifierCount = reader.readIntOrNull() ?: return false
        if (modifierCount <= 0) return false
        repeat(modifierCount) {
            val length = reader.readIntOrNull() ?: return false
            if (length <= 0) return false
            val json = reader.readStringOrNull(length) ?: return false
            if (!looksLikeModifierArray(json)) return false
        }
        return true
    }

    private fun looksLikeModifierArray(text: String): Boolean {
        val trimmed = text.trim()
        return trimmed.length >= 4 &&
            trimmed.first() == '[' &&
            trimmed.last() == ']' &&
            trimmed.contains('{') &&
            trimmed.contains('}')
    }

    private class ByteReader(private val data: ByteArray) {
        var position: Int = 0
        val remaining: Int get() = data.size - position

        fun readIntOrNull(): Int? {
            if (position >= data.size) return null
            val first = data[position++].toInt()
            if (first >= 0) return first
            if (position >= data.size) return null
            val second = data[position++].toInt() and 0xFF
            return ((first and 0x7F) shl 8) or second
        }

        fun requiredInt(fieldName: String): Int =
            readIntOrNull() ?: throw ArmyCodeParseException("Truncated field: $fieldName")

        fun readStringOrNull(length: Int): String? {
            if (length < 0 || length > remaining) return null
            val value = String(data, position, length, StandardCharsets.UTF_8)
            position += length
            return value
        }

    }

    private const val GROUP_VERSION_LEGACY = 0
    private const val GROUP_VERSION_REINFORCEMENTS = 1
}
