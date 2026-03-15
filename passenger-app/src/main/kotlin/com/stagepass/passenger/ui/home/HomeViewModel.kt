package com.stagepass.passenger.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.stagepass.shared.model.Hotspot
import com.stagepass.shared.model.Matatu
import com.stagepass.shared.model.Booking
import com.stagepass.shared.repository.BookingRepository
import com.stagepass.shared.repository.HotspotRepository
import com.stagepass.shared.repository.MatatuRepository
import com.google.firebase.auth.FirebaseAuth
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

data class HomeUiState(
    val matatus: List<Matatu> = emptyList(),
    val hotspots: List<Hotspot> = emptyList(),
    val selectedMatatu: Matatu? = null,
    val activeBooking: Booking? = null,
    val isLoading: Boolean = false,
    val error: String? = null
)

@HiltViewModel
class HomeViewModel @Inject constructor(
    private val matatuRepository: MatatuRepository,
    private val hotspotRepository: HotspotRepository,
    private val bookingRepository: BookingRepository,
    private val auth: FirebaseAuth
) : ViewModel() {

    private val _uiState = MutableStateFlow(HomeUiState(isLoading = true))
    val uiState: StateFlow<HomeUiState> = _uiState.asStateFlow()

    init {
        observeMatatus()
        observeHotspots()
        observeActiveBooking()
    }

    private fun observeMatatus() {
        viewModelScope.launch {
            matatuRepository.observeOnlineMatatus().collect { matatus ->
                _uiState.value = _uiState.value.copy(matatus = matatus, isLoading = false)
            }
        }
    }

    private fun observeHotspots() {
        viewModelScope.launch {
            hotspotRepository.observeHotspots().collect { hotspots ->
                _uiState.value = _uiState.value.copy(hotspots = hotspots)
            }
        }
    }

    private fun observeActiveBooking() {
        val uid = auth.currentUser?.uid ?: return
        viewModelScope.launch {
            bookingRepository.observeActiveBookingForPassenger(uid).collect { booking ->
                _uiState.value = _uiState.value.copy(activeBooking = booking)
            }
        }
    }

    fun selectMatatu(matatu: Matatu?) {
        _uiState.value = _uiState.value.copy(selectedMatatu = matatu)
    }
}
