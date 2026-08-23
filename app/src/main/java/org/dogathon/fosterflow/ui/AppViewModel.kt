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
import org.dogathon.fosterflow.domain.Conversation
import org.dogathon.fosterflow.domain.MatchResult
import org.dogathon.fosterflow.domain.MedicalRecord
import org.dogathon.fosterflow.domain.Message
import org.dogathon.fosterflow.domain.NewPetRequest
import org.dogathon.fosterflow.domain.Pet
import org.dogathon.fosterflow.domain.PlacementStatus
import org.dogathon.fosterflow.domain.ProfileUpdateRequest
import org.dogathon.fosterflow.domain.SignUpRequest
import org.dogathon.fosterflow.domain.UserRole

enum class AppScreen {
    DASHBOARD,
    PETS,
    HOMES,
    PLACEMENTS,
    MESSAGES,
    PROFILE,
    PET_DETAIL,
    MATCHES,
}

data class AppUiState(
    val account: Account? = null,
    val snapshot: AppSnapshot = AppSnapshot(),
    val screen: AppScreen = AppScreen.DASHBOARD,
    val selectedPetId: String? = null,
    val matches: List<MatchResult> = emptyList(),
    val medicalRecords: List<MedicalRecord> = emptyList(),
    val conversations: List<Conversation> = emptyList(),
    val messages: List<Message> = emptyList(),
    val petDetailReturnScreen: AppScreen = AppScreen.PETS,
    val matchesReturnScreen: AppScreen = AppScreen.PETS,
    val profileReturnScreen: AppScreen = AppScreen.HOMES,
    val loading: Boolean = true,
    val actionInProgress: Boolean = false,
    val error: String? = null,
    val message: String? = null,
) {
    val selectedPet: Pet? get() = snapshot.pets.firstOrNull { it.id == selectedPetId }
    val currentFosterHome get() = snapshot.fosterHomes.firstOrNull { it.ownerAccountId == account?.id }
    val unreadMessageCount: Int get() = messages.count { !it.isRead && it.senderAccountId != account?.id }
    val canReadSelectedMedicalRecords: Boolean get() {
        val actor = account ?: return false
        if (actor.role == UserRole.COORDINATOR) return true
        val homeId = currentFosterHome?.id ?: return false
        val petId = selectedPetId ?: return false
        return snapshot.placements.any {
            it.petId == petId && it.fosterHomeId == homeId && it.status == PlacementStatus.ACTIVE
        }
    }
}

private data class WorkspaceData(
    val snapshot: AppSnapshot,
    val conversations: List<Conversation>,
    val messages: List<Message>,
)

class AppViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = FosterFlowRepository(application)

    var uiState by androidx.compose.runtime.mutableStateOf(AppUiState())
        private set

    init {
        viewModelScope.launch {
            val account = repository.currentAccount()
            val workspace = account?.let { loadWorkspace(it) }
            uiState = uiState.copy(
                account = account,
                snapshot = workspace?.snapshot ?: AppSnapshot(),
                conversations = workspace?.conversations.orEmpty(),
                messages = workspace?.messages.orEmpty(),
                loading = false,
            )
        }
    }

    fun login(email: String, password: String) = runAction {
        require(email.isNotBlank() && password.isNotBlank()) { "Enter your email and password." }
        val account = repository.login(email, password)
        val workspace = loadWorkspace(account)
        uiState = uiState.copy(
            account = account,
            snapshot = workspace.snapshot,
            conversations = workspace.conversations,
            messages = workspace.messages,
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
        val workspace = loadWorkspace(account)
        uiState = uiState.copy(
            account = account,
            snapshot = workspace.snapshot,
            conversations = workspace.conversations,
            messages = workspace.messages,
            screen = AppScreen.DASHBOARD,
            message = "Your FosterFlow profile is ready.",
        )
    }

    fun logout() = runAction {
        repository.logout()
        uiState = AppUiState(loading = false)
    }

    fun navigate(screen: AppScreen) {
        val profileReturnScreen = if (screen == AppScreen.PROFILE) {
            uiState.screen.takeIf {
                it !in setOf(AppScreen.PROFILE, AppScreen.PET_DETAIL, AppScreen.MATCHES)
            } ?: AppScreen.HOMES
        } else {
            uiState.profileReturnScreen
        }
        uiState = uiState.copy(
            screen = screen,
            profileReturnScreen = profileReturnScreen,
            error = null,
            message = null,
        )
        if (screen == AppScreen.MESSAGES) refreshCommunications()
    }

    fun viewPet(pet: Pet) {
        val actor = uiState.account ?: return
        val returnScreen = uiState.screen.takeIf {
            it in setOf(AppScreen.DASHBOARD, AppScreen.PETS, AppScreen.PLACEMENTS)
        } ?: AppScreen.PETS
        uiState = uiState.copy(
            screen = AppScreen.PET_DETAIL,
            selectedPetId = pet.id,
            petDetailReturnScreen = returnScreen,
            medicalRecords = emptyList(),
            error = null,
            message = null,
        )
        if (!uiState.canReadSelectedMedicalRecords) return
        runAction {
            uiState = uiState.copy(medicalRecords = repository.medicalRecords(actor, pet.id))
        }
    }

    fun findMatches(pet: Pet) {
        if (uiState.account?.role != UserRole.COORDINATOR) {
            uiState = uiState.copy(error = "A rescue coordinator must approve and record placements.")
            return
        }
        val returnScreen = uiState.screen.takeIf {
            it in setOf(AppScreen.DASHBOARD, AppScreen.PETS, AppScreen.PET_DETAIL)
        } ?: AppScreen.PETS
        uiState = uiState.copy(
            screen = AppScreen.MATCHES,
            selectedPetId = pet.id,
            matchesReturnScreen = returnScreen,
            matches = repository.matchesFor(pet, uiState.snapshot),
            error = null,
            message = null,
        )
    }

    fun closePetDetail() = navigate(uiState.petDetailReturnScreen)

    fun closeMatches() = navigate(uiState.matchesReturnScreen)

    fun closeProfile() = navigate(uiState.profileReturnScreen)

    fun placePet(homeId: String) = runAction {
        val pet = uiState.selectedPet ?: error("Choose a pet first.")
        val actor = uiState.account ?: error("Sign in again to continue.")
        repository.placePet(actor, pet.id, homeId)
        val workspace = loadWorkspace(actor)
        val homeName = workspace.snapshot.fosterHomes.firstOrNull { it.id == homeId }?.displayName ?: "foster home"
        uiState = uiState.copy(
            snapshot = workspace.snapshot,
            conversations = workspace.conversations,
            messages = workspace.messages,
            screen = AppScreen.PLACEMENTS,
            matches = emptyList(),
            medicalRecords = emptyList(),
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

    fun updateFosterProfile(request: ProfileUpdateRequest) = runAction {
        val actor = uiState.account ?: error("Sign in again to continue.")
        val home = uiState.currentFosterHome
            ?: error("Your foster profile could not be found.")
        repository.updateFosterProfile(actor, home.id, request)
        val workspace = loadWorkspace(actor)
        uiState = uiState.copy(
            snapshot = workspace.snapshot,
            conversations = workspace.conversations,
            messages = workspace.messages,
            screen = AppScreen.HOMES,
            message = "Your foster profile was updated. Care conflicts appear in Messages.",
        )
    }

    fun sendMessage(conversationId: String, body: String) = runAction {
        val actor = uiState.account ?: error("Sign in again to continue.")
        repository.sendMessage(actor, conversationId, body)
        val communication = loadCommunications(actor)
        uiState = uiState.copy(
            conversations = communication.first,
            messages = communication.second,
            message = "Message sent.",
        )
    }

    fun markConversationRead(conversationId: String) = runAction {
        val actor = uiState.account ?: error("Sign in again to continue.")
        repository.markConversationRead(actor, conversationId)
        val communication = loadCommunications(actor)
        uiState = uiState.copy(
            conversations = communication.first,
            messages = communication.second,
        )
    }

    fun dismissFeedback() {
        uiState = uiState.copy(error = null, message = null)
    }

    fun resetDemo() = runAction {
        val actor = uiState.account ?: error("Sign in again to continue.")
        repository.resetDemo(actor)
        val workspace = loadWorkspace(actor)
        uiState = uiState.copy(
            snapshot = workspace.snapshot,
            conversations = workspace.conversations,
            messages = workspace.messages,
            screen = AppScreen.DASHBOARD,
            selectedPetId = null,
            matches = emptyList(),
            medicalRecords = emptyList(),
            message = "Demo pets, homes, and placements were reset.",
        )
    }

    private fun refreshCommunications() {
        val actor = uiState.account ?: return
        if (uiState.actionInProgress) return
        viewModelScope.launch {
            try {
                val communication = loadCommunications(actor)
                uiState = uiState.copy(
                    conversations = communication.first,
                    messages = communication.second,
                )
            } catch (error: Throwable) {
                uiState = uiState.copy(error = error.message ?: "Messages could not be refreshed.")
            }
        }
    }

    private suspend fun loadWorkspace(account: Account): WorkspaceData {
        val communication = loadCommunications(account)
        return WorkspaceData(
            snapshot = repository.snapshot(),
            conversations = communication.first,
            messages = communication.second,
        )
    }

    private suspend fun loadCommunications(account: Account): Pair<List<Conversation>, List<Message>> {
        val conversations = repository.conversations(account)
        val messages = conversations.flatMap { repository.messages(account, it.id) }
        return conversations to messages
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
