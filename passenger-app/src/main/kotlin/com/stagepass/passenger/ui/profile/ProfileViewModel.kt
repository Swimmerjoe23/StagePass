package com.stagepass.passenger.ui.profile

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.stagepass.shared.auth.AuthRepository
import com.stagepass.shared.model.User
import com.stagepass.shared.repository.UserRepository
import com.stagepass.shared.util.Resource
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

data class ProfileUiState(
    val user: User? = null,
    val isLoading: Boolean = true,
    val isSaving: Boolean = false,
    val saveSuccess: Boolean = false,
    val error: String? = null
)

@HiltViewModel
class ProfileViewModel @Inject constructor(
    private val authRepository: AuthRepository,
    private val userRepository: UserRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(ProfileUiState())
    val uiState: StateFlow<ProfileUiState> = _uiState.asStateFlow()

    init {
        val uid = authRepository.currentUser?.uid
        if (uid != null) {
            viewModelScope.launch {
                userRepository.observeUser(uid).collect { user ->
                    _uiState.value = ProfileUiState(user = user, isLoading = false)
                }
            }
        } else {
            _uiState.value = ProfileUiState(isLoading = false)
        }
    }

    fun updateName(name: String) {
        val user = _uiState.value.user ?: return
        _uiState.value = _uiState.value.copy(isSaving = true)
        viewModelScope.launch {
            when (userRepository.createOrUpdateUser(user.copy(name = name))) {
                is Resource.Success -> _uiState.value = _uiState.value.copy(
                    isSaving = false, saveSuccess = true
                )
                is Resource.Error -> _uiState.value = _uiState.value.copy(
                    isSaving = false, error = "Failed to update name"
                )
                Resource.Loading -> Unit
            }
        }
    }

    fun signOut() {
        authRepository.signOut()
    }
}
