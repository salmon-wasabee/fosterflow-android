package org.dogathon.fosterflow.domain

import kotlin.math.asin
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

object MatchEngine {
    fun rank(
        pet: Pet,
        homes: List<FosterHome>,
        activePlacementCounts: Map<String, Int>,
    ): List<MatchResult> = homes.mapNotNull { home ->
        val activeCount = activePlacementCounts[home.id] ?: 0
        val remainingCapacity = home.maxPets - activeCount

        if (incompatibilityReason(pet, home, activeCount) != null) return@mapNotNull null

        val distance = distanceMiles(
            pet.shelterLatitude,
            pet.shelterLongitude,
            home.latitude,
            home.longitude,
        )

        var score = 40 // All hard household and availability constraints passed.
        val reasons = mutableListOf("household compatible", "accepts ${pet.size.name.lowercase()} dogs")

        score += 15
        if (pet.medicalLevel == MedicalLevel.SPECIAL) {
            score += 10
            reasons += "medical-care ready"
        } else {
            score += 10
        }

        val distancePoints = (20.0 - distance.coerceAtMost(20.0)).roundToInt()
        score += distancePoints
        reasons += if (distance < 1.0) "under 1 mile away" else "%.1f miles away".format(distance)

        score += if (remainingCapacity > 1) 10 else 6
        reasons += "$remainingCapacity open ${if (remainingCapacity == 1) "spot" else "spots"}"

        if (home.hasTransport) {
            score += 5
            reasons += "has transport"
        }

        MatchResult(
            home = home,
            score = score.coerceIn(0, 100),
            distanceMiles = distance,
            reasons = reasons,
        )
    }.sortedWith(compareByDescending<MatchResult> { it.score }.thenBy { it.distanceMiles })

    fun incompatibilityReason(pet: Pet, home: FosterHome, activeCount: Int): String? = when {
        home.status != HomeStatus.AVAILABLE -> "The foster home is paused."
        activeCount >= home.maxPets -> "The foster home is full."
        else -> careCompatibilityReason(pet, home)
    }

    /** Compatibility checks that remain relevant after a placement has started. */
    fun careCompatibilityReason(pet: Pet, home: FosterHome): String? = when {
        !home.accepts(pet.size) -> "The home does not accept ${pet.size.name.lowercase()} dogs."
        pet.medicalLevel == MedicalLevel.SPECIAL && !home.acceptsMedicalNeeds ->
            "The home is not approved for special medical care."
        home.hasResidentDogs && !pet.dogFriendly -> "The pet is not compatible with resident dogs."
        home.hasResidentCats && !pet.catFriendly -> "The pet is not compatible with resident cats."
        home.hasChildren && !pet.childFriendly -> "The pet is not compatible with children."
        else -> null
    }

    fun distanceMiles(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {
        val earthRadiusMiles = 3958.8
        val dLat = Math.toRadians(lat2 - lat1)
        val dLon = Math.toRadians(lon2 - lon1)
        val a = sin(dLat / 2).pow(2) +
            cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) * sin(dLon / 2).pow(2)
        return 2 * earthRadiusMiles * asin(sqrt(a))
    }

    private fun FosterHome.accepts(size: PetSize): Boolean = when (size) {
        PetSize.SMALL -> acceptsSmall
        PetSize.MEDIUM -> acceptsMedium
        PetSize.LARGE -> acceptsLarge
    }
}
