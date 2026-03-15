package com.stagepass.passenger.ui.booking

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.google.firebase.auth.FirebaseAuth
import com.stagepass.shared.model.Booking
import com.stagepass.shared.model.Matatu
import com.stagepass.shared.model.PaymentMethod
import com.stagepass.shared.repository.BookingRepository
import com.stagepass.shared.repository.MatatuRepository
import com.stagepass.shared.repository.RouteRepository
import com.stagepass.shared.util.Resource
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

data class BookingUiState(
    val matatu: Matatu? = null,
    val fare: Double = 0.0,
    val routeName: String = "",
    val selectedPayment: PaymentMethod = PaymentMethod.MPESA,
    val isLoading: Boolean = true,
    val isBooking: Boolean = false,
    val bookedId: String? = null,
    val error: String? = null
)

@HiltViewModel
class BookingViewModel @Inject constructor(
    private val matatuRepository: MatatuRepository,
    private val bookingRepository: BookingRepository,
    private val routeRepository: RouteRepository,
    private val auth: FirebaseAuth
) : ViewModel() {

    private val _uiState = MutableStateFlow(BookingUiState())
    val uiState: StateFlow<BookingUiState> = _uiState.asStateFlow()

    fun loadMatatu(matatuId: String) {
        viewModelScope.launch {
            matatuRepository.observeOnlineMatatus().collect { matatus ->
                val matatu = matatus.find { it.id == matatuId }
                if (matatu != null && _uiState.value.matatu == null) {
                    // Load route details
                    var fare = 0.0
                    var routeName = ""
                    routeRepository.observeRoutes().collect { routes ->
                        val route = routes.find { it.id == matatu.routeId }
                        fare = route?.fare ?: 50.0
                        routeName = route?.name ?: "Unknown Route"
                        _uiState.value = _uiState.value.copy(
                            matatu = matatu,
                            fare = fare,
                            routeName = routeName,
                            isLoading = false
                        )
                        return@collect
                    }
                }
            }
        }
    }

    fun setPaymentMethod(method: PaymentMethod) {
        _uiState.value = _uiState.value.copy(selectedPayment = method)
    }

    fun confirmBooking() {
        val matatu = _uiState.value.matatu ?: return
        val uid = auth.currentUser?.uid ?: return
        _uiState.value = _uiState.value.copy(isBooking = true)

        viewModelScope.launch {
            val booking = Booking(
                passengerId = uid,
                matatuId = matatu.id,
                routeId = matatu.routeId,
                fare = _uiState.value.fare,
                paymentMethod = _uiState.value.selectedPayment,
                routeName = _uiState.value.routeName,
                plateNumber = matatu.plateNumber
            )
            when (val result = bookingRepository.createBooking(booking)) {
                is Resource.Success -> {
                    _uiState.value = _uiState.value.copy(
                        isBooking = false,
                        bookedId = result.data
                    )
                }
                is Resource.Error -> {
                    _uiState.value = _uiState.value.copy(
                        isBooking = false,
                        error = result.message
                    )
                }
                Resource.Loading -> Unit
            }
        }
    }
}
