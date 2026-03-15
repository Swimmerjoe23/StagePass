package com.stagepass.admin.ui.livemap

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Scaffold
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.google.android.gms.maps.model.BitmapDescriptorFactory
import com.google.android.gms.maps.model.CameraPosition
import com.google.android.gms.maps.model.LatLng
import com.google.maps.android.compose.GoogleMap
import com.google.maps.android.compose.Marker
import com.google.maps.android.compose.MarkerState
import com.google.maps.android.compose.rememberCameraPositionState
import com.stagepass.shared.model.Matatu
import com.stagepass.shared.model.MatatuStatus
import com.stagepass.shared.repository.MatatuRepository
import com.stagepass.shared.util.Constants
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class LiveMapViewModel @Inject constructor(
    private val matatuRepository: MatatuRepository
) : ViewModel() {
    private val _matatus = MutableStateFlow<List<Matatu>>(emptyList())
    val matatus: StateFlow<List<Matatu>> = _matatus.asStateFlow()

    init {
        viewModelScope.launch {
            matatuRepository.observeAllMatatus().collect { _matatus.value = it }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LiveMapScreen(viewModel: LiveMapViewModel = hiltViewModel()) {
    val matatus by viewModel.matatus.collectAsState()
    val cameraPositionState = rememberCameraPositionState {
        position = CameraPosition.fromLatLngZoom(
            LatLng(Constants.DEFAULT_LAT, Constants.DEFAULT_LNG), 12f
        )
    }

    Scaffold(topBar = { TopAppBar(title = { Text("Live Map — ${matatus.count { it.status != MatatuStatus.OFFLINE }} active") }) }) { padding ->
        Box(modifier = Modifier.fillMaxSize().padding(padding)) {
            GoogleMap(
                modifier = Modifier.fillMaxSize(),
                cameraPositionState = cameraPositionState
            ) {
                matatus.forEach { matatu ->
                    val loc = matatu.location ?: return@forEach
                    val color = when (matatu.status) {
                        MatatuStatus.ONLINE -> if (matatu.occupancyPercent > 0.8f)
                            BitmapDescriptorFactory.HUE_ORANGE else BitmapDescriptorFactory.HUE_GREEN
                        MatatuStatus.FULL -> BitmapDescriptorFactory.HUE_RED
                        MatatuStatus.OFFLINE -> BitmapDescriptorFactory.HUE_AZURE
                    }
                    Marker(
                        state = MarkerState(LatLng(loc.latitude, loc.longitude)),
                        title = matatu.plateNumber,
                        snippet = "${matatu.status.name} • ${matatu.currentPassengers}/${matatu.capacity}",
                        icon = BitmapDescriptorFactory.defaultMarker(color)
                    )
                }
            }
        }
    }
}
