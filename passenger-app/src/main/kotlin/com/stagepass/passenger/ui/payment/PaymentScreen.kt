package com.stagepass.passenger.ui.payment

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Error
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.stagepass.passenger.ui.theme.Green800
import com.stagepass.passenger.ui.theme.Red600

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PaymentScreen(
    bookingId: String,
    onSuccess: (String) -> Unit,
    onBack: () -> Unit,
    viewModel: PaymentViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()
    var phone by remember { mutableStateOf("+254") }

    LaunchedEffect(bookingId) { viewModel.loadBooking(bookingId) }

    LaunchedEffect(uiState.paymentState) {
        if (uiState.paymentState == PaymentState.SUCCESS) {
            kotlinx.coroutines.delay(1500)
            onSuccess(bookingId)
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Pay with M-Pesa") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.Filled.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            when (uiState.paymentState) {
                PaymentState.SUCCESS -> {
                    Icon(Icons.Filled.CheckCircle, contentDescription = null,
                        tint = Green800, modifier = Modifier.size(80.dp))
                    Spacer(modifier = Modifier.height(16.dp))
                    Text("Payment Successful!", style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold, color = Green800)
                }
                PaymentState.FAILED -> {
                    Icon(Icons.Filled.Error, contentDescription = null,
                        tint = Red600, modifier = Modifier.size(80.dp))
                    Spacer(modifier = Modifier.height(16.dp))
                    Text("Payment Failed", style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold, color = Red600)
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(uiState.message, textAlign = TextAlign.Center,
                        style = MaterialTheme.typography.bodyMedium)
                    Spacer(modifier = Modifier.height(24.dp))
                    Button(onClick = { viewModel.initiateMpesaPayment(phone) },
                        modifier = Modifier.fillMaxWidth().height(52.dp)) {
                        Text("Retry Payment")
                    }
                }
                PaymentState.AWAITING_PIN, PaymentState.PROCESSING -> {
                    CircularProgressIndicator(modifier = Modifier.size(64.dp))
                    Spacer(modifier = Modifier.height(24.dp))
                    Text(uiState.message, textAlign = TextAlign.Center,
                        style = MaterialTheme.typography.bodyLarge)
                }
                PaymentState.IDLE -> {
                    Text("KES ${uiState.booking?.fare?.toLong() ?: 0}",
                        style = MaterialTheme.typography.headlineLarge, fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary)
                    Spacer(modifier = Modifier.height(8.dp))
                    Text("Fare for your trip", style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f))
                    Spacer(modifier = Modifier.height(32.dp))
                    OutlinedTextField(
                        value = phone,
                        onValueChange = { if (it.length <= 13) phone = it },
                        label = { Text("M-Pesa Phone Number") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(24.dp))
                    Button(
                        onClick = { viewModel.initiateMpesaPayment(phone) },
                        modifier = Modifier.fillMaxWidth().height(52.dp),
                        enabled = phone.length >= 10
                    ) {
                        Text("Pay KES ${uiState.booking?.fare?.toLong() ?: 0} via M-Pesa",
                            style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }
    }
}
