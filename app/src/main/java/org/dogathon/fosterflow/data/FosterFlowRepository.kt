package org.dogathon.fosterflow.data

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.dogathon.fosterflow.domain.Account
import org.dogathon.fosterflow.domain.AppSnapshot
import org.dogathon.fosterflow.domain.MatchEngine
import org.dogathon.fosterflow.domain.MatchResult
import org.dogathon.fosterflow.domain.NewPetRequest
import org.dogathon.fosterflow.domain.Pet
import org.dogathon.fosterflow.domain.PlacementStatus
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
        database.createPlacement(petId, homeId)
    }

    suspend fun completePlacement(actor: Account, placementId: String) = withContext(Dispatchers.IO) {
        requireCoordinator(actor)
        database.completePlacement(placementId)
    }

    suspend fun toggleHomeAvailability(actor: Account, homeId: String) = withContext(Dispatchers.IO) {
        if (actor.role == UserRole.FOSTER && database.homeOwnerAccountId(homeId) != actor.id) {
            throw IllegalStateException("Foster volunteers can update only their own home.")
        }
        database.toggleHomeAvailability(homeId)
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
        if (actor.role != UserRole.COORDINATOR) {
            throw IllegalStateException("This action requires a rescue coordinator.")
        }
    }

    companion object {
        private const val KEY_ACCOUNT_ID = "account_id"
    }
}
