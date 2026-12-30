package ru.nyxsed.orders.model

/** Resolved Booty roll result for a specific trooper type (TAG variants differ for 12, 16, 18, 20). */
data class BootyEffect(
    /** Text shown on the card in gold, using game terms. */
    val text: String,
    /** True when the result grants a weapon from the catalog. */
    val isWeapon: Boolean,
    /** Catalog weapon names added to the trooper's weapon list. */
    val weaponNames: List<String>
)

fun bootyEffectFor(roll: Int?, isTag: Boolean): BootyEffect? {
    if (roll == null || roll !in 1..20) return null
    return when (roll) {
        in 1..2 -> BootyEffect("+1 ARM", false, emptyList())
        in 3..4 -> BootyEffect("Light Flamethrower", true, listOf("Light Flamethrower"))
        in 5..6 -> BootyEffect("Grenades", true, listOf("Grenades"))
        in 7..8 -> BootyEffect("DA CC Weapon", true, listOf("DA CC Weapon"))
        9 -> BootyEffect("Multispectral Visor L1", false, emptyList())
        10 -> BootyEffect("EXP CC Weapon", true, listOf("EXP CC Weapon"))
        11 -> BootyEffect("Adhesive Launcher Rifle", true, listOf("Adhesive Launcher Rifle"))
        12 -> if (isTag) {
            BootyEffect("Immunity (AP)", false, emptyList())
        } else {
            BootyEffect("+2 ARM", false, emptyList())
        }
        13 -> BootyEffect("Panzerfaust", true, listOf("Panzerfaust"))
        14 -> BootyEffect("Monofilament CC Weapon", true, listOf("Monofilament CC Weapon"))
        15 -> BootyEffect("MOV 8-4", false, emptyList())
        16 -> if (isTag) {
            BootyEffect("BS Attack (Shock)", false, emptyList())
        } else {
            BootyEffect("MULTI Rifle", true, listOf("MULTI Rifle"))
        }
        17 -> BootyEffect("MULTI Sniper Rifle", true, listOf("MULTI Sniper Rifle"))
        18 -> if (isTag) {
            BootyEffect("Immunity (ARM)", false, emptyList())
        } else {
            BootyEffect("+4 ARM", false, emptyList())
        }
        19 -> BootyEffect("Mimetism (-6)", false, emptyList())
        20 -> if (isTag) {
            BootyEffect("BS Attack (+1B)", false, emptyList())
        } else {
            BootyEffect("HMG", true, listOf("Heavy Machine Gun"))
        }
        else -> null
    }
}
