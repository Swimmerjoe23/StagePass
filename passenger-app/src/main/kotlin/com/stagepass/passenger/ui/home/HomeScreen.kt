package com.stagepass.passenger.ui.home

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.google.android.gms.maps.model.BitmapDescriptorFactory
import com.google.android.gms.maps.model.CameraPosition
import com.google.android.gms.maps.model.LatLng
import com.google.maps.android.compose.GoogleMap
import com.google.maps.android.compose.MapProperties
import com.google.maps.android.compose.MapUiSettings
import com.google.maps.android.compose.Marker
import com.google.maps.android.compose.MarkerState
import com.google.maps.android.compose.rememberCameraPositionState
import com.stagepass.shared.model.MatatuStatus
import com.stagepass.shared.util.Constants

@Composable
fun HomeScreen(
    onBookMatatu: (String) -> Unit,
    onViewActiveTrip: (String) -> Unit,
    viewModel: HomeViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()
    val cameraPositionState = rememberCameraPositionState {
        position = CameraPosition.fromLatLngZoom(
            LatLng(Constants.DEFAULT_LAT, Constants.DEFAULT_LNG),
            Constants.DEFAULT_ZOOM
        )
    }

    Box(modifier = Modifier.fillMaxSize()) {
        GoogleMap(
            modifier = Modifier.fillMaxSize(),
            cameraPositionState = cameraPositionState,
            properties = MapProperties(isMyLocationEnabled = false),
            uiSettings = MapUiSettings(zoomControlsEnabled = false)
        ) {
            // Matatu markers
            uiState.matatus.forEach { matatu ->
                val location = matatu.location ?: return@forEach
                val color = when (matatu.status) {
                    MatatuStatus.ONLINE -> if (matatu.occupancyPercent > 0.8f)
                        BitmapDescriptorFactory.HUE_ORANGE
                    else
                        BitmapDescriptorFactory.HUE_GREEN
                    MatatuStatus.FULL -> BitmapDescriptorFactory.HUE_RED
                    else -> BitmapDescriptorFactory.HUE_AZURE
                }
                Marker(
                    state = MarkerState(position = LatLng(location.latitude, location.longitude)),
                    title = matatu.plateNumber,
                    snippet = "${matatu.availableSeats} seats • KES ${
                        uiState.hotspots.firstOrNull()?.let { "—" } ?: "—"
                    }",
                    icon = BitmapDescriptorFactory.defaultMarker(color),
                    onClick = {
                        viewModel.selectMatatu(matatu)
                        false
                    }
                )
            }

            // Hotspot markers
            uiState.hotspots.forEach { hotspot ->
                val location = hotspot.location ?: return@forEach
                Marker(
                    state = MarkerState(position = LatLng(location.latitude, location.longitude)),
                    title = hotspot.name,
                    snippet = "Boarding hotspot",
                    icon = BitmapDescriptorFactory.defaultMarker(BitmapDescriptorFactory.HUE_BLUE)
                )
            }
        }

        // Active trip banner
        uiState.activeBooking?.let { booking ->
            Button(
                onClick = { onViewActiveTrip(booking.id) },
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 16.dp),
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
            ) {
                Text("Track Active Trip →", color = Color.White)
            }
        }

        // Matatu detail bottom sheet
        uiState.selectedMatatu?.let { matatu ->
            MatatuBottomSheet(
                matatu = matatu,
                onBook = { onBookMatatu(matatu.id) },
                onDismiss = { viewModel.selectMatatu(null) }
            )
        }
    }
}
