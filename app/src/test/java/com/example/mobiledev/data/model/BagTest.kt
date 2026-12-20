package com.example.mobiledev.data.model

import com.google.firebase.Timestamp
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Date

/** Tests voor Bag.canBeReservedAt: wanneer mag een klant een pakket nog reserveren? */
class BagTest {

    private val now = 1_000_000L

    private fun bag(
        active: Boolean = true,
        quantityLeft: Int = 3,
        pickupEndMillis: Long? = now + 60_000
    ) = Bag(
        title = "Brood",
        active = active,
        quantityLeft = quantityLeft,
        pickupEnd = pickupEndMillis?.let { Timestamp(Date(it)) }
    )

    @Test
    fun activeBagWithStockAndOpenWindow_canBeReserved() {
        assertTrue(bag().canBeReservedAt(now))
    }

    @Test
    fun offlineBag_cannotBeReserved() {
        assertFalse(bag(active = false).canBeReservedAt(now))
    }

    @Test
    fun soldOutBag_cannotBeReserved() {
        assertFalse(bag(quantityLeft = 0).canBeReservedAt(now))
    }

    @Test
    fun bagWhosePickupWindowHasEnded_cannotBeReserved() {
        assertFalse(bag(pickupEndMillis = now - 1).canBeReservedAt(now))
    }

    @Test
    fun pickupEndExactlyNow_cannotBeReserved() {
        assertFalse(bag(pickupEndMillis = now).canBeReservedAt(now))
    }

    @Test
    fun bagWithoutPickupEnd_cannotBeReserved() {
        assertFalse(bag(pickupEndMillis = null).canBeReservedAt(now))
    }
}
