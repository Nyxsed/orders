package ru.nyxsed.orders

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import ru.nyxsed.orders.model.bootyEffectFor

class BootyMechanicsTest {

    @Test
    fun tagAndNonTagVariantsResolveCorrectly() {
        val tag20 = bootyEffectFor(20, isTag = true)!!
        assertEquals("BS Attack (+1B)", tag20.text)
        assertFalse(tag20.isWeapon)
        assertTrue(tag20.weaponNames.isEmpty())

        val nonTag20 = bootyEffectFor(20, isTag = false)!!
        assertEquals("HMG", nonTag20.text)
        assertTrue(nonTag20.isWeapon)
        assertEquals(listOf("Heavy Machine Gun"), nonTag20.weaponNames)

        val tag16 = bootyEffectFor(16, isTag = true)!!
        assertEquals("BS Attack (Shock)", tag16.text)
        assertFalse(tag16.isWeapon)
        val nonTag16 = bootyEffectFor(16, isTag = false)!!
        assertEquals(listOf("MULTI Rifle"), nonTag16.weaponNames)

        val tag12 = bootyEffectFor(12, isTag = true)!!
        assertEquals("Immunity (AP)", tag12.text)
        val nonTag12 = bootyEffectFor(12, isTag = false)!!
        assertEquals("+2 ARM", nonTag12.text)

        val tag18 = bootyEffectFor(18, isTag = true)!!
        assertEquals("Immunity (ARM)", tag18.text)
        val nonTag18 = bootyEffectFor(18, isTag = false)!!
        assertEquals("+4 ARM", nonTag18.text)
        // Manual pick of a range (1-2 stored as 1) resolves the same effect.
        assertEquals("+1 ARM", bootyEffectFor(1, isTag = false)!!.text)
        assertNull(bootyEffectFor(null, isTag = false))
        assertNull(bootyEffectFor(21, isTag = false))
    }
}
