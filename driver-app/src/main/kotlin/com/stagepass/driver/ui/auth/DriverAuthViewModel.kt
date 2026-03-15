package com.stagepass.driver.ui.auth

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

data class DriverAuthState(
    val isLoading: Boolean = false,
    val error: String? = null,
    val verificationId: String? = null,
    val isSuccess: Boolean = false
)

@HiltViewModel
class DriverAuthViewModel @Inject constructor(
    private val authRepository: AuthRepository,
    private val userRepository: UserRepository
) : ViewModel() {

    private val _state = MutableStateFlow(DriverAuthState())
    val state: StateFlow<DriverAuthState> = _state.asStateFlow()

    val isLoggedIn get() = authRepository.isLoggedIn

    fun sendOtp(phone: String, activity: Activity) {
        _state.value = DriverAuthState(isLoading = true)
        authRepository.sendOtp(phone, activity, object : PhoneAuthProvider.OnVerificationStateChangedCallbacks() {
            override fun onVerificationCompleted(credential: PhoneAuthCredential) {
                signIn(credential)
            }
            override fun onVerificationFailed(e: com.google.firebase.FirebaseException) {
                _state.value = DriverAuthState(error = e.message ?: "Verification failed")
            }
            override fun onCodeSent(id: String, token: PhoneAuthProvider.ForceResendingToken) {
                _state.value = DriverAuthState(verificationId = id)
            }
        })
    }

    fun verifyOtp(verificationId: String, code: String) {
        _state.value = DriverAuthState(isLoading = true)
        signIn(PhoneAuthProvider.getCredential(verificationId, code))
    }

    private fun signIn(credential: PhoneAuthCredential) {
        viewModelScope.launch {
            when (val result = authRepository.signInWithCredential(credential)) {
                is Resource.Success -> {
                    val user = User(
                        id = result.data.uid,
                        phone = result.data.phoneNumber ?: "",
                        role = UserRole.DRIVER
                    )
                    userRepository.createOrUpdateUser(user)
                    _state.value = DriverAuthState(isSuccess = true)
                }
                is Resource.Error -> _state.value = DriverAuthState(error = result.message)
                Resource.Loading -> Unit
            }
        }
    }

    fun clearError() { _state.value = _state.value.copy(error = null) }
}
