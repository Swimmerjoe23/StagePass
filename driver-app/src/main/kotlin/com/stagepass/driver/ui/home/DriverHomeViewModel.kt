package com.stagepass.driver.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.GeoPoint
import com.stagepass.shared.model.Booking
import com.stagepass.shared.model.Matatu
import com.stagepass.shared.model.MatatuStatus
import com.stagepass.shared.repository.BookingRepository
import com.stagepass.shared.repository.MatatuRepository
import com.stagepass.shared.util.Resource
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

data class DriverHomeState(
    val matatu: Matatu? = null,
    val isOnline: Boolean = false,
    val pendingBookings: List<Booking> = emptyList(),
    val currentPassengers: Int = 0,
    val isLoading: Boolean = true,
    val error: String? = null
)

@HiltViewModel
class DriverHomeViewModel @Inject constructor(
    private val matatuRepository: MatatuRepository,
    private val bookingRepository: BookingRepository,
    private val auth: FirebaseAuth
) : ViewModel() {

    private val _state = MutableStateFlow(DriverHomeState())
    val state: StateFlow<DriverHomeState> = _state.asStateFlow()

    init {
        loadMatatu()
    }

    private fun loadMatatu() {
        val uid = auth.currentUser?.uid ?: return
        viewModelScope.launch {
            when (val result = matatuRepository.getMatatuByDriver(uid)) {
                is Resource.Success -> {
                    val matatu = result.data
                    _state.value = _state.value.copy(
                        matatu = matatu,
                        isOnline = matatu?.status != MatatuStatus.OFFLINE,
                        currentPassengers = matatu?.currentPassengers ?: 0,
                        isLoading = false
                    )
                    matatu?.id?.let { matatuId ->
                        observeBookings(matatuId)
                    }
                }
                is Resource.Error -> _state.value = _state.value.copy(isLoading = false, error = result.message)
                Resource.Loading -> Unit
            }
        }
    }

    private fun observeBookings(matatuId: String) {
        viewModelScope.launch {
            bookingRepository.observeMatatuBookings(matatuId).collect { bookings ->
                _state.value = _state.value.copy(pendingBookings = bookings)
            }
        }
    }

    fun toggleOnlineStatus() {
        val matatu = _state.value.matatu ?: return
        val newStatus = if (_state.value.isOnline) MatatuStatus.OFFLINE else MatatuStatus.ONLINE
        viewModelScope.launch {
            matatuRepository.updateStatus(matatu.id, newStatus)
            _state.value = _state.value.copy(isOnline = newStatus == MatatuStatus.ONLINE)
        }
    }

    fun incrementPassengers() {
        val matatu = _state.value.matatu ?: return
        val newCount = (_state.value.currentPassengers + 1).coerceAtMost(matatu.capacity)
        updatePassengerCount(matatu.id, newCount, matatu.capacity)
    }

    fun decrementPassengers() {
        val matatu = _state.value.matatu ?: return
        val newCount = (_state.value.currentPassengers - 1).coerceAtLeast(0)
        updatePassengerCount(matatu.id, newCount, matatu.capacity)
    }

    private fun updatePassengerCount(matatuId: String, count: Int, capacity: Int) {
        viewModelScope.launch {
            matatuRepository.updatePassengerCount(matatuId, count, capacity)
            _state.value = _state.value.copy(currentPassengers = count)
        }
    }

    fun updateLocation(lat: Double, lng: Double) {
        val matatuId = _state.value.matatu?.id ?: return
        viewModelScope.launch {
            matatuRepository.updateLocation(matatuId, GeoPoint(lat, lng))
        }
    }
}
