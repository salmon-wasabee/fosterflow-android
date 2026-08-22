package org.dogathon.fosterflow.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import kotlinx.coroutines.launch
import org.dogathon.fosterflow.data.FosterFlowRepository
import org.dogathon.fosterflow.domain.Account
import org.dogathon.fosterflow.domain.AppSnapshot
import org.dogathon.fosterflow.domain.MatchResult
import org.dogathon.fosterflow.domain.NewPetRequest
import org.dogathon.fosterflow.domain.Pet
import org.dogathon.fosterflow.domain.SignUpRequest
import org.dogathon.fosterflow.domain.UserRole

enum class AppScreen { DASHBOARD, PETS, HOMES, PLACEMENTS, MATCHES }

data class AppUiState(
    val account: Account? = null,
    val snapshot: AppSnapshot = AppSnapshot(),
    val screen: AppScreen = AppScreen.DASHBOARD,
    val selectedPetId: String? = null,
    val matches: List<MatchResult> = emptyList(),
    val loading: Boolean = true,
    val actionInProgress: Boolean = false,
    val error: String? = null,
    val message: String? = null,
) {
    val selectedPet: Pet? get() = snapshot.pets.firstOrNull { it.id == selectedPetId }
}

class AppViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = FosterFlowRepository(application)

    var uiState by androidx.compose.runtime.mutableStateOf(AppUiState())
        private set

    init {
        viewModelScope.launch {
            val account = repository.currentAccount()
            uiState = uiState.copy(
                account = account,
                snapshot = if (account == null) AppSnapshot() else repository.snapshot(),
                loading = false,
            )
        }
    }

    fun login(email: String, password: String) = runAction {
        require(email.isNotBlank() && password.isNotBlank()) { "Enter your email and password." }
        val account = repository.login(email, password)
        uiState = uiState.copy(
            account = account,
            snapshot = repository.snapshot(),
            screen = AppScreen.DASHBOARD,
            message = "Welcome back, ${account.name.substringBefore(' ')}.",
        )
    }

    fun signUp(request: SignUpRequest) = runAction {
        require(request.name.trim().length >= 2) { "Enter your full name." }
        require('@' in request.email && '.' in request.email.substringAfter('@', "")) {
            "Enter a valid email address."
        }
        require(request.password.length >= 6) { "Use at least 6 characters for the password." }
        require(
            request.role != UserRole.FOSTER ||
                request.acceptsSmall || request.acceptsMedium || request.acceptsLarge,
        ) {
            "Choose at least one dog size you can foster."
        }
        require(request.role != UserRole.FOSTER || request.postalCode.matches(Regex("\\d{5}"))) {
            "Enter a five-digit ZIP code."
        }
        val account = repository.signUp(request)
        uiState = uiState.copy(
            account = account,
            snapshot = repository.snapshot(),
            screen = AppScreen.DASHBOARD,
            message = "Your FosterFlow profile is ready.",
        )
    }

    fun logout() = runAction {
        repository.logout()
        uiState = AppUiState(loading = false)
    }

    fun navigate(screen: AppScreen) {
        uiState = uiState.copy(screen = screen, error = null, message = null)
    }

    fun findMatches(pet: Pet) {
        if (uiState.account?.role != UserRole.COORDINATOR) {
            uiState = uiState.copy(error = "A rescue coordinator must approve and record placements.")
            return
        }
        uiState = uiState.copy(
            screen = AppScreen.MATCHES,
            selectedPetId = pet.id,
            matches = repository.matchesFor(pet, uiState.snapshot),
            error = null,
            message = null,
        )
    }

    fun placePet(homeId: String) = runAction {
        val pet = uiState.selectedPet ?: error("Choose a pet first.")
        val actor = uiState.account ?: error("Sign in again to continue.")
        repository.placePet(actor, pet.id, homeId)
        val snapshot = repository.snapshot()
        val homeName = snapshot.fosterHomes.firstOrNull { it.id == homeId }?.displayName ?: "foster home"
        uiState = uiState.copy(
            snapshot = snapshot,
            screen = AppScreen.PLACEMENTS,
            matches = emptyList(),
            message = "${pet.name} was placed with $homeName.",
        )
    }

    fun completePlacement(placementId: String) = runAction {
        val actor = uiState.account ?: error("Sign in again to continue.")
        repository.completePlacement(actor, placementId)
        uiState = uiState.copy(
            snapshot = repository.snapshot(),
            message = "Placement completed; capacity is available again.",
        )
    }

    fun toggleHomeAvailability(homeId: String) = runAction {
        val actor = uiState.account ?: error("Sign in again to continue.")
        repository.toggleHomeAvailability(actor, homeId)
        uiState = uiState.copy(
            snapshot = repository.snapshot(),
            message = "Foster-home availability updated.",
        )
    }

    fun addPet(request: NewPetRequest) = runAction {
        require(request.name.isNotBlank()) { "Enter the pet's name." }
        require(request.breed.isNotBlank()) { "Enter a breed or mix." }
        val actor = uiState.account ?: error("Sign in again to continue.")
        repository.addPet(actor, request)
        uiState = uiState.copy(
            snapshot = repository.snapshot(),
            message = "${request.name.trim()} was added to the rescue list.",
        )
    }

    fun dismissFeedback() {
        uiState = uiState.copy(error = null, message = null)
    }

    fun resetDemo() = runAction {
        val actor = uiState.account ?: error("Sign in again to continue.")
        repository.resetDemo(actor)
        uiState = uiState.copy(
            snapshot = repository.snapshot(),
            screen = AppScreen.DASHBOARD,
            selectedPetId = null,
            matches = emptyList(),
            message = "Demo pets, homes, and placements were reset.",
        )
    }

    private fun runAction(block: suspend () -> Unit) {
        if (uiState.actionInProgress) return
        uiState = uiState.copy(actionInProgress = true, error = null, message = null)
        viewModelScope.launch {
            try {
                block()
            } catch (error: Throwable) {
                uiState = uiState.copy(error = error.message ?: "Something went wrong.")
            } finally {
                uiState = uiState.copy(actionInProgress = false)
            }
        }
    }
}
