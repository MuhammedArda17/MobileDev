package com.example.mobiledev.data.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** Tests voor het omzetten van tekst uit Firestore naar rol, status en categorie. */
class EnumsTest {

    @Test
    fun userRole_fromValue_knownValues() {
        assertEquals(UserRole.CUSTOMER, UserRole.fromValue("customer"))
        assertEquals(UserRole.MERCHANT, UserRole.fromValue("merchant"))
    }

    @Test
    fun userRole_fromValue_unknownOrNull_givesNull() {
        assertNull(UserRole.fromValue("admin"))
        assertNull(UserRole.fromValue(null))
    }

    @Test
    fun userRole_valueMatchesWhatIsStoredInFirestore() {
        assertEquals("customer", UserRole.CUSTOMER.value)
        assertEquals("merchant", UserRole.MERCHANT.value)
    }

    @Test
    fun reservationStatus_fromValue_knownValues() {
        assertEquals(ReservationStatus.RESERVED, ReservationStatus.fromValue("reserved"))
        assertEquals(ReservationStatus.COLLECTED, ReservationStatus.fromValue("collected"))
        assertEquals(ReservationStatus.CANCELLED, ReservationStatus.fromValue("cancelled"))
    }

    @Test
    fun reservationStatus_fromValue_unknownOrNull_fallsBackToReserved() {
        assertEquals(ReservationStatus.RESERVED, ReservationStatus.fromValue("kapot"))
        assertEquals(ReservationStatus.RESERVED, ReservationStatus.fromValue(null))
    }

    @Test
    fun newReservation_startsAsReserved() {
        assertEquals("reserved", Reservation().status)
    }

    @Test
    fun storeCategory_fromValue_knownValues() {
        assertEquals(StoreCategory.BAKER, StoreCategory.fromValue("bakker"))
        assertEquals(StoreCategory.SUPERMARKET, StoreCategory.fromValue("supermarkt"))
        assertEquals(StoreCategory.RESTAURANT, StoreCategory.fromValue("restaurant"))
    }

    @Test
    fun storeCategory_fromValue_unknownOrNull_givesNull() {
        assertNull(StoreCategory.fromValue("garage"))
        assertNull(StoreCategory.fromValue(null))
    }

    @Test
    fun everyStoreCategory_canBeFoundAgainByItsValue() {
        StoreCategory.entries.forEach { category ->
            assertEquals(category, StoreCategory.fromValue(category.value))
        }
    }

    @Test
    fun newUser_isACustomerByDefault() {
        assertEquals("customer", User().role)
    }
}
