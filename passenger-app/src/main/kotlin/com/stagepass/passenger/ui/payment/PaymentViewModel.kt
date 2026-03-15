package com.stagepass.passenger.ui.payment

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.google.firebase.auth.FirebaseAuth
import com.stagepass.shared.model.Booking
import com.stagepass.shared.model.BookingStatus
import com.stagepass.shared.model.PaymentStatus
import com.stagepass.shared.mpesa.MpesaRepository
import com.stagepass.shared.repository.BookingRepository
import com.stagepass.shared.repository.PaymentRepository
import com.stagepass.shared.model.Payment
import com.stagepass.shared.util.Resource
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

enum class PaymentState { IDLE, AWAITING_PIN, PROCESSING, SUCCESS, FAILED }

data class PaymentUiState(
    val booking: Booking? = null,
    val paymentState: PaymentState = PaymentState.IDLE,
    val message: String = "",
    val isLoading: Boolean = true
)

@HiltViewModel
class PaymentViewModel @Inject constructor(
    private val bookingRepository: BookingRepository,
    private val paymentRepository: PaymentRepository,
    private val mpesaRepository: MpesaRepository,
    private val auth: FirebaseAuth
) : ViewModel() {

    private val _uiState = MutableStateFlow(PaymentUiState())
    val uiState: StateFlow<PaymentUiState> = _uiState.asStateFlow()

    fun loadBooking(bookingId: String) {
        viewModelScope.launch {
            when (val result = bookingRepository.getBooking(bookingId)) {
                is Resource.Success -> _uiState.value = PaymentUiState(
                    booking = result.data,
                    isLoading = false
                )
                is Resource.Error -> _uiState.value = PaymentUiState(
                    isLoading = false,
                    message = result.message
                )
                Resource.Loading -> Unit
            }
        }
    }

    fun initiateMpesaPayment(phone: String) {
        val booking = _uiState.value.booking ?: return
        _uiState.value = _uiState.value.copy(
            paymentState = PaymentState.AWAITING_PIN,
            message = "Check your phone for the M-Pesa PIN prompt"
        )

        viewModelScope.launch {
            mpesaRepository.initiateStkPush(
                phoneNumber = phone,
                amount = booking.fare,
                accountRef = "StagePass-${booking.id.take(8)}"
            ).collect { resource ->
                when (resource) {
                    is Resource.Loading -> Unit
                    is Resource.Success -> {
                        _uiState.value = _uiState.value.copy(
                            paymentState = PaymentState.PROCESSING,
                            message = resource.data.customerMessage
                        )
                        // Create payment record
                        val uid = auth.currentUser?.uid ?: return@collect
                        paymentRepository.createPayment(
                            Payment(
                                bookingId = booking.id,
                                passengerId = uid,
                                amount = booking.fare,
                                checkoutRequestId = resource.data.checkoutRequestId,
                                status = PaymentStatus.PENDING
                            )
                        )
                        // Mark booking as confirmed after STK push initiated
                        bookingRepository.updateBookingStatus(booking.id, BookingStatus.CONFIRMED)
                        bookingRepository.updatePaymentStatus(booking.id, PaymentStatus.PAID)
                        _uiState.value = _uiState.value.copy(
                            paymentState = PaymentState.SUCCESS,
                            message = "Payment successful! Your trip is confirmed."
                        )
                    }
                    is Resource.Error -> {
                        _uiState.value = _uiState.value.copy(
                            paymentState = PaymentState.FAILED,
                            message = resource.message
                        )
                    }
                }
            }
        }
    }
}
