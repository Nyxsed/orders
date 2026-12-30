package ru.nyxsed.orders.ui.components

import androidx.annotation.StringRes
import ru.nyxsed.orders.R

data class MechanicTableEntry(
    val min: Int,
    val max: Int,
    val icon: String,
    @param:StringRes val titleRes: Int,
    @param:StringRes val descRes: Int
) {
    val rangeLabel: String
        get() = if (min == max) min.toString() else "$min–$max"

    fun matches(roll: Int): Boolean = roll in min..max
}

val BOOTY_TABLE: List<MechanicTableEntry> = listOf(
    MechanicTableEntry(1, 2, "🛡️", R.string.help_booty_arm1_title, R.string.help_booty_arm1_desc),
    MechanicTableEntry(3, 4, "🔥", R.string.help_booty_flamethrower_title, R.string.help_booty_flamethrower_desc),
    MechanicTableEntry(5, 6, "💣", R.string.help_booty_grenades_title, R.string.help_booty_grenades_desc),
    MechanicTableEntry(7, 8, "🗡️", R.string.help_booty_da_cc_title, R.string.help_booty_da_cc_desc),
    MechanicTableEntry(9, 9, "👁️", R.string.help_booty_visor_title, R.string.help_booty_visor_desc),
    MechanicTableEntry(10, 10, "⚔️", R.string.help_booty_exp_cc_title, R.string.help_booty_exp_cc_desc),
    MechanicTableEntry(11, 11, "🕸️", R.string.help_booty_adhesive_title, R.string.help_booty_adhesive_desc),
    MechanicTableEntry(12, 12, "🛡️", R.string.help_booty_immunity_ap_title, R.string.help_booty_immunity_ap_desc),
    MechanicTableEntry(13, 13, "🚀", R.string.help_booty_panzerfaust_title, R.string.help_booty_panzerfaust_desc),
    MechanicTableEntry(14, 14, "🗡️", R.string.help_booty_monofilament_title, R.string.help_booty_monofilament_desc),
    MechanicTableEntry(15, 15, "🏃", R.string.help_booty_mov84_title, R.string.help_booty_mov84_desc),
    MechanicTableEntry(16, 16, "🔫", R.string.help_booty_shock_title, R.string.help_booty_shock_desc),
    MechanicTableEntry(17, 17, "🎯", R.string.help_booty_sniper_title, R.string.help_booty_sniper_desc),
    MechanicTableEntry(18, 18, "🛡️", R.string.help_booty_immunity_arm_title, R.string.help_booty_immunity_arm_desc),
    MechanicTableEntry(19, 19, "👻", R.string.help_booty_mimetism_title, R.string.help_booty_mimetism_desc),
    MechanicTableEntry(20, 20, "💥", R.string.help_booty_hmg_title, R.string.help_booty_hmg_desc)
)

val METACHEMISTRY_TABLE: List<MechanicTableEntry> = listOf(
    MechanicTableEntry(1, 3, "💪", R.string.help_meta_ph3_title, R.string.help_meta_ph3_desc),
    MechanicTableEntry(4, 5, "🦘", R.string.help_meta_superjump_title, R.string.help_meta_superjump_desc),
    MechanicTableEntry(6, 7, "♻️", R.string.help_meta_regen_title, R.string.help_meta_regen_desc),
    MechanicTableEntry(8, 10, "🧗", R.string.help_meta_climbing_title, R.string.help_meta_climbing_desc),
    MechanicTableEntry(11, 12, "🏃", R.string.help_meta_mov84_title, R.string.help_meta_mov84_desc),
    MechanicTableEntry(13, 14, "🛡️", R.string.help_meta_bts6_title, R.string.help_meta_bts6_desc),
    MechanicTableEntry(15, 15, "❤️", R.string.help_meta_nwi_title, R.string.help_meta_nwi_desc),
    MechanicTableEntry(16, 16, "🛡️", R.string.help_meta_arm_immunity_title, R.string.help_meta_arm_immunity_desc),
    MechanicTableEntry(17, 17, "🦁", R.string.help_meta_dogged_title, R.string.help_meta_dogged_desc),
    MechanicTableEntry(18, 18, "🦘", R.string.help_meta_mov64_superjump_title, R.string.help_meta_mov64_superjump_desc),
    MechanicTableEntry(19, 19, "🧗", R.string.help_meta_mov84_climbing_title, R.string.help_meta_mov84_climbing_desc),
    MechanicTableEntry(20, 20, "🧪", R.string.help_meta_ph3_regen_title, R.string.help_meta_ph3_regen_desc)
)

fun mechanicTableFor(isBooty: Boolean): List<MechanicTableEntry> =
    if (isBooty) BOOTY_TABLE else METACHEMISTRY_TABLE
