package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.ai.configureAppCheck
import com.example.auth.GoogleAuthHelper
import com.example.auth.authStateFlow
import com.example.data.DirectPayoutRepository
import com.example.data.SponsoredAdRepository
import com.example.ui.theme.Asi03Theme
import com.example.viewmodel.AdViewModel
import com.example.viewmodel.AsiViewModel
import com.example.viewmodel.PaymentViewModel
import com.google.firebase.auth.FirebaseUser
import kotlinx.coroutines.flow.flowOf

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        configureAppCheck(this, intent)
        enableEdgeToEdge()
        setContent {
            Asi03Theme {
                val auth = remember { GoogleAuthHelper.getFirebaseAuthOrNull(applicationContext) }
                val authFlow = remember(auth) { auth?.authStateFlow() ?: flowOf<FirebaseUser?>(null) }
                val currentUser by authFlow.collectAsState(initial = auth?.currentUser)
                val user = currentUser

                val asiViewModel: AsiViewModel = viewModel(key = "asi_main")
                val adViewModel: AdViewModel = viewModel(
                    key = "ads_${user?.uid ?: "guest"}",
                    factory = viewModelFactory {
                        initializer {
                            val app = checkNotNull(this[APPLICATION_KEY]) {
                                "APPLICATION_KEY missing from CreationExtras"
                            }
                            val repo = if (user != null) {
                                runCatching { SponsoredAdRepository.create(app) }.getOrNull()
                            } else {
                                null
                            }
                            AdViewModel(
                                repository = repo,
                                currentUserId = user?.uid,
                                userEmail = user?.email,
                                isEmailVerified = user?.isEmailVerified == true
                            )
                        }
                    }
                )
                val paymentViewModel: PaymentViewModel = viewModel(
                    key = "pay_${user?.uid ?: "guest"}",
                    factory = viewModelFactory {
                        initializer {
                            val app = checkNotNull(this[APPLICATION_KEY]) {
                                "APPLICATION_KEY missing from CreationExtras"
                            }
                            val repo = runCatching { DirectPayoutRepository.create(app) }.getOrNull()
                            PaymentViewModel(
                                repository = repo,
                                currentUserId = user?.uid,
                                userEmail = user?.email,
                                isEmailVerified = user?.isEmailVerified == true,
                                appContext = app.applicationContext
                            )
                        }
                    }
                )
                val verifiedUpiTier by paymentViewModel.highestVerifiedVipTier.collectAsState()
                androidx.compose.runtime.LaunchedEffect(verifiedUpiTier) {
                    asiViewModel.syncDirectUpiTier(verifiedUpiTier)
                }

                MainApp(
                    viewModel = asiViewModel,
                    adViewModel = adViewModel,
                    paymentViewModel = paymentViewModel
                )
            }
        }
    }
}
