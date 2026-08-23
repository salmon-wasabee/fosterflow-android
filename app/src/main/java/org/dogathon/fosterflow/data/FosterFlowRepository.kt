package org.dogathon.fosterflow.data

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.dogathon.fosterflow.domain.Account
import org.dogathon.fosterflow.domain.AppSnapshot
import org.dogathon.fosterflow.domain.ContactPreference
import org.dogathon.fosterflow.domain.Conversation
import org.dogathon.fosterflow.domain.FosterHome
import org.dogathon.fosterflow.domain.MatchEngine
import org.dogathon.fosterflow.domain.MatchResult
import org.dogathon.fosterflow.domain.MedicalRecord
import org.dogathon.fosterflow.domain.Message
import org.dogathon.fosterflow.domain.NewPetRequest
import org.dogathon.fosterflow.domain.Pet
import org.dogathon.fosterflow.domain.PlacementStatus
import org.dogathon.fosterflow.domain.ProfileUpdateRequest
import org.dogathon.fosterflow.domain.SignUpRequest
import org.dogathon.fosterflow.domain.UserRole

class FosterFlowRepository(context: Context) {
    private val database = FosterFlowDatabase(context.applicationContext)
    private val preferences = context.getSharedPreferences("fosterflow_session", Context.MODE_PRIVATE)

    suspend fun currentAccount(): Account? = withContext(Dispatchers.IO) {
        preferences.getString(KEY_ACCOUNT_ID, null)?.let(database::accountById)
    }

    suspend fun login(email: String, password: String): Account = withContext(Dispatchers.IO) {
        val account = database.authenticate(email, password)
            ?: throw IllegalArgumentException("Email or password is incorrect.")
        preferences.edit().putString(KEY_ACCOUNT_ID, account.id).apply()
        account
    }

    suspend fun signUp(request: SignUpRequest): Account = withContext(Dispatchers.IO) {
        if (request.role != UserRole.FOSTER) {
            throw IllegalStateException("Coordinator access is invitation-only in this demo.")
        }
        val account = database.createAccount(request)
        preferences.edit().putString(KEY_ACCOUNT_ID, account.id).apply()
        account
    }

    suspend fun logout() = withContext(Dispatchers.IO) {
        preferences.edit().remove(KEY_ACCOUNT_ID).apply()
    }

    suspend fun snapshot(): AppSnapshot = withContext(Dispatchers.IO) { database.snapshot() }

    suspend fun addPet(actor: Account, request: NewPetRequest) = withContext(Dispatchers.IO) {
        requireCoordinator(actor)
        database.addPet(request)
    }

    suspend fun placePet(actor: Account, petId: String, homeId: String) = withContext(Dispatchers.IO) {
        requireCoordinator(actor)
        database.createPlacement(petId, homeId, actor.id)
    }

    suspend fun completePlacement(actor: Account, placementId: String) = withContext(Dispatchers.IO) {
        requireCoordinator(actor)
        database.completePlacement(placementId)
    }

    suspend fun toggleHomeAvailability(actor: Account, homeId: String) = withContext(Dispatchers.IO) {
        val verifiedActor = requireKnownActor(actor)
        if (
            verifiedActor.role == UserRole.FOSTER &&
            database.homeOwnerAccountId(homeId) != verifiedActor.id
        ) {
            throw IllegalStateException("Foster volunteers can update only their own home.")
        }
        database.toggleHomeAvailability(homeId)
    }

    suspend fun updateFosterProfile(
        actor: Account,
        homeId: String,
        request: ProfileUpdateRequest,
    ): FosterHome = withContext(Dispatchers.IO) {
        val verifiedActor = requireKnownActor(actor)
        val home = database.fosterHomeById(homeId)
            ?: throw IllegalArgumentException("Foster profile no longer exists.")
        if (!FosterFlowAccessPolicy.canManageHome(verifiedActor, home.ownerAccountId)) {
            throw IllegalStateException("Foster volunteers can update only their own profile.")
        }
        validateProfileUpdate(request)
        database.updateFosterProfile(homeId, request)
    }

    suspend fun conversations(actor: Account): List<Conversation> = withContext(Dispatchers.IO) {
        val verifiedActor = requireKnownActor(actor)
        if (verifiedActor.role == UserRole.COORDINATOR) {
            database.conversations()
        } else {
            database.conversationsForOwner(verifiedActor.id)
        }
    }

    suspend fun messages(actor: Account, conversationId: String): List<Message> =
        withContext(Dispatchers.IO) {
            val verifiedActor = requireKnownActor(actor)
            requireConversationAccess(verifiedActor, conversationId)
            database.messages(conversationId)
        }

    suspend fun sendMessage(
        actor: Account,
        conversationId: String,
        body: String,
    ): Message = withContext(Dispatchers.IO) {
        val verifiedActor = requireKnownActor(actor)
        requireConversationAccess(verifiedActor, conversationId)
        val cleanBody = body.trim()
        require(cleanBody.isNotEmpty()) { "Message cannot be empty." }
        require(cleanBody.length <= MAX_MESSAGE_LENGTH) {
            "Message must be $MAX_MESSAGE_LENGTH characters or fewer."
        }
        database.sendMessage(conversationId, verifiedActor.id, cleanBody)
    }

    suspend fun markConversationRead(actor: Account, conversationId: String) =
        withContext(Dispatchers.IO) {
            val verifiedActor = requireKnownActor(actor)
            requireConversationAccess(verifiedActor, conversationId)
            database.markConversationRead(conversationId, verifiedActor.id)
        }

    suspend fun medicalRecords(actor: Account, petId: String): List<MedicalRecord> =
        withContext(Dispatchers.IO) {
            val verifiedActor = requireKnownActor(actor)
            val ownsActivePlacement = verifiedActor.role == UserRole.FOSTER &&
                database.fosterOwnsActivePlacementForPet(verifiedActor.id, petId)
            if (!FosterFlowAccessPolicy.canReadMedicalRecords(verifiedActor, ownsActivePlacement)) {
                throw IllegalStateException(
                    "Medical records are available only to coordinators and the pet's active foster.",
                )
            }
            database.medicalRecords(petId)
        }

    suspend fun resetDemo(actor: Account) = withContext(Dispatchers.IO) {
        requireCoordinator(actor)
        database.resetDemoData()
    }

    fun matchesFor(pet: Pet, snapshot: AppSnapshot): List<MatchResult> {
        val counts = snapshot.placements
            .filter { it.status == PlacementStatus.ACTIVE }
            .groupingBy { it.fosterHomeId }
            .eachCount()
        return MatchEngine.rank(pet, snapshot.fosterHomes, counts)
    }

    private fun requireCoordinator(actor: Account) {
        val verifiedActor = requireKnownActor(actor)
        if (verifiedActor.role != UserRole.COORDINATOR) {
            throw IllegalStateException("This action requires a rescue coordinator.")
        }
    }

    private fun requireKnownActor(actor: Account): Account {
        val verified = database.accountById(actor.id)
            ?: throw IllegalStateException("Your session is no longer valid. Please sign in again.")
        if (verified.role != actor.role) {
            throw IllegalStateException("Your account permissions have changed. Please sign in again.")
        }
        return verified
    }

    private fun requireConversationAccess(actor: Account, conversationId: String) {
        val ownerAccountId = database.conversationHomeOwnerAccountId(conversationId)
        if (!FosterFlowAccessPolicy.canAccessConversation(actor, ownerAccountId)) {
            throw IllegalStateException("You do not have access to this conversation.")
        }
    }

    private fun validateProfileUpdate(request: ProfileUpdateRequest) {
        require(request.displayName.trim().isNotEmpty()) { "Display name is required." }
        require(request.displayName.trim().length <= 80) {
            "Display name must be 80 characters or fewer."
        }
        require(request.phone.trim().length <= 30) { "Phone must be 30 characters or fewer." }
        require(request.bio.trim().length <= 500) { "Bio must be 500 characters or fewer." }
        require(request.experienceYears in 0..60) {
            "Experience must be between 0 and 60 years."
        }
        require(request.maxPets in 1..5) { "Capacity must be between 1 and 5 pets." }
        require(request.acceptsSmall || request.acceptsMedium || request.acceptsLarge) {
            "Select at least one pet size."
        }
        if (request.preferredContact in setOf(ContactPreference.PHONE, ContactPreference.TEXT)) {
            require(request.phone.isNotBlank()) {
                "A phone number is required for phone or text contact."
            }
        }
    }

    companion object {
        private const val KEY_ACCOUNT_ID = "account_id"
        private const val MAX_MESSAGE_LENGTH = 2_000
    }
}

internal object FosterFlowAccessPolicy {
    fun canManageHome(actor: Account, ownerAccountId: String?): Boolean =
        actor.role == UserRole.COORDINATOR ||
            (actor.role == UserRole.FOSTER && ownerAccountId == actor.id)

    fun canAccessConversation(actor: Account, ownerAccountId: String?): Boolean =
        canManageHome(actor, ownerAccountId)

    fun canReadMedicalRecords(actor: Account, ownsActivePlacement: Boolean): Boolean =
        actor.role == UserRole.COORDINATOR ||
            (actor.role == UserRole.FOSTER && ownsActivePlacement)
}
