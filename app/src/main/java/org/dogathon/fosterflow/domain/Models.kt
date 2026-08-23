package org.dogathon.fosterflow.domain

enum class UserRole { FOSTER, COORDINATOR }

enum class PetSize { SMALL, MEDIUM, LARGE }

enum class MedicalLevel { NONE, ROUTINE, SPECIAL }

enum class PetStatus { NEEDS_FOSTER, PLACED }

enum class HomeStatus { AVAILABLE, PAUSED }

enum class PlacementStatus { ACTIVE, COMPLETED }

enum class ContactPreference { IN_APP, PHONE, TEXT, EMAIL }

enum class MedicalRecordStatus { CURRENT, COMPLETED, DUE }

data class Account(
    val id: String,
    val name: String,
    val email: String,
    val role: UserRole,
)

data class FosterHome(
    val id: String,
    val ownerAccountId: String?,
    val displayName: String,
    val city: String,
    val postalCode: String,
    val latitude: Double,
    val longitude: Double,
    val maxPets: Int,
    val acceptsSmall: Boolean,
    val acceptsMedium: Boolean,
    val acceptsLarge: Boolean,
    val acceptsMedicalNeeds: Boolean,
    val hasResidentDogs: Boolean,
    val hasResidentCats: Boolean,
    val hasChildren: Boolean,
    val hasTransport: Boolean,
    val status: HomeStatus,
    val notes: String,
    val phone: String = "",
    val preferredContact: ContactPreference = ContactPreference.IN_APP,
    val bio: String = "",
    val experienceYears: Int = 0,
    val emergencyAvailability: Boolean = false,
)

data class Pet(
    val id: String,
    val name: String,
    val breed: String,
    val ageMonths: Int,
    val size: PetSize,
    val medicalLevel: MedicalLevel,
    val dogFriendly: Boolean,
    val catFriendly: Boolean,
    val childFriendly: Boolean,
    val shelterLatitude: Double,
    val shelterLongitude: Double,
    val status: PetStatus,
    val urgent: Boolean,
    val notes: String,
    val photoResourceName: String = "",
)

data class MedicalRecord(
    val id: String,
    val petId: String,
    val title: String,
    val clinic: String,
    val occurredAt: Long,
    val summary: String,
    val documentName: String,
    val status: MedicalRecordStatus,
)

data class Conversation(
    val id: String,
    val fosterHomeId: String,
    val placementId: String?,
    val petId: String?,
    val subject: String,
    val updatedAt: Long,
)

data class Message(
    val id: String,
    val conversationId: String,
    val senderAccountId: String,
    val body: String,
    val sentAt: Long,
    val isRead: Boolean,
)

data class Placement(
    val id: String,
    val petId: String,
    val fosterHomeId: String,
    val startedAt: Long,
    val status: PlacementStatus,
)

data class AppSnapshot(
    val fosterHomes: List<FosterHome> = emptyList(),
    val pets: List<Pet> = emptyList(),
    val placements: List<Placement> = emptyList(),
) {
    val waitingPets: Int get() = pets.count { it.status == PetStatus.NEEDS_FOSTER }
    val activePlacements: Int get() = placements.count { it.status == PlacementStatus.ACTIVE }

    fun activeCountFor(homeId: String): Int = placements.count {
        it.fosterHomeId == homeId && it.status == PlacementStatus.ACTIVE
    }

    fun remainingCapacity(home: FosterHome): Int =
        (home.maxPets - activeCountFor(home.id)).coerceAtLeast(0)

    val availableHomes: Int get() = fosterHomes.count {
        it.status == HomeStatus.AVAILABLE && remainingCapacity(it) > 0
    }
}

data class MatchResult(
    val home: FosterHome,
    val score: Int,
    val distanceMiles: Double,
    val reasons: List<String>,
)

data class SignUpRequest(
    val name: String,
    val email: String,
    val password: String,
    val role: UserRole,
    val city: String,
    val postalCode: String,
    val maxPets: Int,
    val acceptsSmall: Boolean,
    val acceptsMedium: Boolean,
    val acceptsLarge: Boolean,
    val acceptsMedicalNeeds: Boolean,
    val hasResidentDogs: Boolean,
    val hasResidentCats: Boolean,
    val hasChildren: Boolean,
    val hasTransport: Boolean,
)

data class NewPetRequest(
    val name: String,
    val breed: String,
    val ageMonths: Int,
    val size: PetSize,
    val medicalLevel: MedicalLevel,
    val dogFriendly: Boolean,
    val catFriendly: Boolean,
    val childFriendly: Boolean,
    val urgent: Boolean,
    val notes: String,
)

data class ProfileUpdateRequest(
    val displayName: String,
    val phone: String,
    val preferredContact: ContactPreference,
    val bio: String,
    val experienceYears: Int,
    val emergencyAvailability: Boolean,
    val maxPets: Int,
    val acceptsSmall: Boolean,
    val acceptsMedium: Boolean,
    val acceptsLarge: Boolean,
    val acceptsMedicalNeeds: Boolean,
    val hasResidentDogs: Boolean,
    val hasResidentCats: Boolean,
    val hasChildren: Boolean,
    val hasTransport: Boolean,
)
