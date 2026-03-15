package com.stagepass.admin.ui.dashboard

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AirlineSeatReclineNormal
import androidx.compose.material.icons.filled.AttachMoney
import androidx.compose.material.icons.filled.DirectionsBus
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.stagepass.shared.model.Matatu
import com.stagepass.shared.model.MatatuStatus
import com.stagepass.shared.repository.MatatuRepository
import com.stagepass.shared.repository.TripRepository
import com.stagepass.shared.repository.UserRepository
import com.stagepass.shared.util.Resource
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.util.concurrent.TimeUnit
import javax.inject.Inject

data class DashboardState(
    val activeMatatus: Int = 0,
    val passengersBoarding: Int = 0,
    val totalDrivers: Int = 0,
    val todayRevenue: Double = 0.0,
    val onlineMatatus: List<Matatu> = emptyList()
)

@HiltViewModel
class DashboardViewModel @Inject constructor(
    private val matatuRepository: MatatuRepository,
    private val userRepository: UserRepository,
    private val tripRepository: TripRepository
) : ViewModel() {
    private val _state = MutableStateFlow(DashboardState())
    val state: StateFlow<DashboardState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            matatuRepository.observeAllMatatus().collect { matatus ->
                val online = matatus.filter { it.status != MatatuStatus.OFFLINE }
                _state.value = _state.value.copy(
                    activeMatatus = online.size,
                    passengersBoarding = online.sumOf { it.currentPassengers },
                    onlineMatatus = online
                )
            }
        }
        viewModelScope.launch {
            when (val result = userRepository.getAllDrivers()) {
                is Resource.Success -> _state.value = _state.value.copy(totalDrivers = result.data.size)
                else -> Unit
            }
        }
        viewModelScope.launch {
            when (val result = tripRepository.getAllTrips()) {
                is Resource.Success -> {
                    val now = System.currentTimeMillis()
                    val todayRevenue = result.data
                        .filter { it.startTime?.let { ts -> now - ts.toDate().time < TimeUnit.DAYS.toMillis(1) } ?: false }
                        .sumOf { it.revenue }
                    _state.value = _state.value.copy(todayRevenue = todayRevenue)
                }
                else -> Unit
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DashboardScreen(viewModel: DashboardViewModel = hiltViewModel()) {
    val state by viewModel.state.collectAsState()

    Scaffold(
        topBar = { TopAppBar(title = { Text("Dashboard") }) }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(16.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text("Overview", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                StatCard("Active Matatus", state.activeMatatus.toString(),
                    Icons.Filled.DirectionsBus, Modifier.weight(1f))
                StatCard("Passengers", state.passengersBoarding.toString(),
                    Icons.Filled.AirlineSeatReclineNormal, Modifier.weight(1f))
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                StatCard("Drivers", state.totalDrivers.toString(),
                    Icons.Filled.Person, Modifier.weight(1f))
                StatCard("Revenue Today", "KES ${state.todayRevenue.toLong()}",
                    Icons.Filled.AttachMoney, Modifier.weight(1f))
            }

            Spacer(modifier = Modifier.height(8.dp))
            Text("Active Matatus", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)

            if (state.onlineMatatus.isEmpty()) {
                Text("No active matatus right now",
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f),
                    style = MaterialTheme.typography.bodyMedium)
            } else {
                state.onlineMatatus.forEach { matatu ->
                    MatatuStatusRow(matatu)
                }
            }
        }
    }
}

@Composable
private fun StatCard(label: String, value: String, icon: ImageVector, modifier: Modifier = Modifier) {
    Card(modifier = modifier, elevation = CardDefaults.cardElevation(4.dp)) {
        Column(
            modifier = Modifier.padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(28.dp))
            Spacer(modifier = Modifier.height(8.dp))
            Text(value, fontSize = 24.sp, fontWeight = FontWeight.Bold)
            Text(label, style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f))
        }
    }
}

@Composable
private fun MatatuStatusRow(matatu: Matatu) {
    Card(modifier = Modifier.fillMaxWidth(), elevation = CardDefaults.cardElevation(1.dp)) {
        Row(
            modifier = Modifier.padding(12.dp).fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(matatu.plateNumber, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
            Text("${matatu.currentPassengers}/${matatu.capacity} pax",
                style = MaterialTheme.typography.bodySmall)
            Text(matatu.status.name, style = MaterialTheme.typography.bodySmall,
                color = if (matatu.status == MatatuStatus.FULL) MaterialTheme.colorScheme.error
                else MaterialTheme.colorScheme.secondary)
        }
    }
}
