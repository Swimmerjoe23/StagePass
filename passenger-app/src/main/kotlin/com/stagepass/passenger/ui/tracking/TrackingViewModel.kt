package com.stagepass.passenger.ui.tracking

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.stagepass.shared.model.Booking
import com.stagepass.shared.model.BookingStatus
import com.stagepass.shared.model.Matatu
import com.stagepass.shared.repository.BookingRepository
import com.stagepass.shared.repository.MatatuRepository
import com.stagepass.shared.util.Resource
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

data class TrackingUiState(
    val booking: Booking? = null,
    val matatu: Matatu? = null,
    val isLoading: Boolean = true,
    val isTripComplete: Boolean = false
)

@HiltViewModel
class TrackingViewModel @Inject constructor(
    private val bookingRepository: BookingRepository,
    private val matatuRepository: MatatuRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(TrackingUiState())
    val uiState: StateFlow<TrackingUiState> = _uiState.asStateFlow()

    fun loadBooking(bookingId: String) {
        viewModelScope.launch {
            when (val result = bookingRepository.getBooking(bookingId)) {
                is Resource.Success -> {
                    val booking = result.data
                    _uiState.value = _uiState.value.copy(booking = booking, isLoading = false)
                    observeMatatu(booking.matatuId)
                }
                is Resource.Error -> _uiState.value = _uiState.value.copy(isLoading = false)
                Resource.Loading -> Unit
            }
        }
    }

    private fun observeMatatu(matatuId: String) {
        viewModelScope.launch {
            matatuRepository.observeAllMatatus().collect { matatus ->
                val matatu = matatus.find { it.id == matatuId }
                _uiState.value = _uiState.value.copy(matatu = matatu)
            }
        }
    }

    fun markAsBoarded() {
        val bookingId = _uiState.value.booking?.id ?: return
        viewModelScope.launch {
            bookingRepository.updateBookingStatus(bookingId, BookingStatus.BOARDED)
        }
    }

    fun completeTrip() {
        val bookingId = _uiState.value.booking?.id ?: return
        viewModelScope.launch {
            bookingRepository.updateBookingStatus(bookingId, BookingStatus.COMPLETED)
            _uiState.value = _uiState.value.copy(isTripComplete = true)
        }
    }
}
