package org.dogathon.fosterflow.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class MatchEngineTest {
    private val pet = Pet(
        id = "pet-1",
        name = "Milo",
        breed = "Mixed breed",
        ageMonths = 24,
        size = PetSize.MEDIUM,
        medicalLevel = MedicalLevel.NONE,
        dogFriendly = true,
        catFriendly = true,
        childFriendly = true,
        shelterLatitude = 37.80,
        shelterLongitude = -122.45,
        status = PetStatus.NEEDS_FOSTER,
        urgent = true,
        notes = "",
    )

    @Test
    fun unavailableAndFullHomesAreExcluded() {
        val paused = home(id = "paused", status = HomeStatus.PAUSED)
        val full = home(id = "full", maxPets = 1)

        val results = MatchEngine.rank(pet, listOf(paused, full), mapOf("full" to 1))

        assertTrue(results.isEmpty())
    }

    @Test
    fun incompatibleHouseholdsAreExcluded() {
        val petThatCannotLiveWithCats = pet.copy(catFriendly = false)
        val catHome = home(id = "cat-home", hasResidentCats = true)

        val results = MatchEngine.rank(petThatCannotLiveWithCats, listOf(catHome), emptyMap())

        assertTrue(results.isEmpty())
    }

    @Test
    fun closerCompatibleHomeRanksFirst() {
        val nearby = home(id = "nearby", latitude = 37.80, longitude = -122.44)
        val distant = home(id = "distant", latitude = 37.70, longitude = -122.20)

        val results = MatchEngine.rank(pet, listOf(distant, nearby), emptyMap())

        assertEquals("nearby", results.first().home.id)
        assertTrue(results.first().score > results.last().score)
    }

    @Test
    fun specialMedicalNeedsRequireApprovedHome() {
        val medicalPet = pet.copy(medicalLevel = MedicalLevel.SPECIAL)
        val unapproved = home(id = "unapproved").copy(acceptsMedicalNeeds = false)

        val reason = MatchEngine.incompatibilityReason(medicalPet, unapproved, activeCount = 0)

        assertEquals("The home is not approved for special medical care.", reason)
    }

    @Test
    fun activeCountMakesAtCapacityHomeIncompatible() {
        val oneSpotHome = home(id = "one-spot", maxPets = 1)

        val reason = MatchEngine.incompatibilityReason(pet, oneSpotHome, activeCount = 1)

        assertEquals("The foster home is full.", reason)
    }

    @Test
    fun activeCareCompatibilityFlagsProfileChangesWithoutTreatingCapacityAsAConflict() {
        val largeMedicalPet = pet.copy(
            size = PetSize.LARGE,
            medicalLevel = MedicalLevel.SPECIAL,
        )
        val pausedButCompatible = home(id = "paused", status = HomeStatus.PAUSED, maxPets = 1)
        val noLongerAcceptsLarge = pausedButCompatible.copy(acceptsLarge = false)

        assertEquals(null, MatchEngine.careCompatibilityReason(largeMedicalPet, pausedButCompatible))
        assertEquals(
            "The home does not accept large dogs.",
            MatchEngine.careCompatibilityReason(largeMedicalPet, noLongerAcceptsLarge),
        )
    }

    private fun home(
        id: String,
        status: HomeStatus = HomeStatus.AVAILABLE,
        maxPets: Int = 2,
        latitude: Double = 37.79,
        longitude: Double = -122.43,
        hasResidentCats: Boolean = false,
    ) = FosterHome(
        id = id,
        ownerAccountId = null,
        displayName = id,
        city = "San Francisco",
        postalCode = "94118",
        latitude = latitude,
        longitude = longitude,
        maxPets = maxPets,
        acceptsSmall = true,
        acceptsMedium = true,
        acceptsLarge = true,
        acceptsMedicalNeeds = true,
        hasResidentDogs = false,
        hasResidentCats = hasResidentCats,
        hasChildren = false,
        hasTransport = true,
        status = status,
        notes = "",
    )
}
