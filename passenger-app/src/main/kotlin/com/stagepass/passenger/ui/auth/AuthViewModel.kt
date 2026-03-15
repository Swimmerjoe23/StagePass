package com.stagepass.passenger.ui.auth

import android.app.Activity
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.google.firebase.auth.PhoneAuthCredential
import com.google.firebase.auth.PhoneAuthProvider
import com.stagepass.shared.auth.AuthRepository
import com.stagepass.shared.model.User
import com.stagepass.shared.model.UserRole
import com.stagepass.shared.repository.UserRepository
import com.stagepass.shared.util.Resource
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

data class AuthUiState(
    val isLoading: Boolean = false,
    val error: String? = null,
    val verificationId: String? = null,
    val isSuccess: Boolean = false
)

@HiltViewModel
class AuthViewModel @Inject constructor(
    private val authRepository: AuthRepository,
    private val userRepository: UserRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(AuthUiState())
    val uiState: StateFlow<AuthUiState> = _uiState.asStateFlow()

    val isLoggedIn get() = authRepository.isLoggedIn

    fun sendOtp(phoneNumber: String, activity: Activity) {
        _uiState.value = AuthUiState(isLoading = true)
        authRepository.sendOtp(
            phoneNumber = phoneNumber,
            activity = activity,
            callbacks = object : PhoneAuthProvider.OnVerificationStateChangedCallbacks() {
                override fun onVerificationCompleted(credential: PhoneAuthCredential) {
                    signInWithCredential(credential)
                }

                override fun onVerificationFailed(e: com.google.firebase.FirebaseException) {
                    _uiState.value = AuthUiState(error = e.message ?: "Verification failed")
                }

                override fun onCodeSent(
                    verificationId: String,
                    token: PhoneAuthProvider.ForceResendingToken
                ) {
                    _uiState.value = AuthUiState(verificationId = verificationId)
                }
            }
        )
    }

    fun verifyOtp(verificationId: String, code: String) {
        _uiState.value = AuthUiState(isLoading = true)
        val credential = PhoneAuthProvider.getCredential(verificationId, code)
        signInWithCredential(credential)
    }

    private fun signInWithCredential(credential: PhoneAuthCredential) {
        viewModelScope.launch {
            when (val result = authRepository.signInWithCredential(credential)) {
                is Resource.Success -> {
                    val firebaseUser = result.data
                    val user = User(
                        id = firebaseUser.uid,
                        phone = firebaseUser.phoneNumber ?: "",
                        name = firebaseUser.displayName ?: "",
                        role = UserRole.PASSENGER
                    )
                    userRepository.createOrUpdateUser(user)
                    _uiState.value = AuthUiState(isSuccess = true)
                }
                is Resource.Error -> {
                    _uiState.value = AuthUiState(error = result.message)
                }
                Resource.Loading -> Unit
            }
        }
    }

    fun clearError() {
        _uiState.value = _uiState.value.copy(error = null)
    }
}
