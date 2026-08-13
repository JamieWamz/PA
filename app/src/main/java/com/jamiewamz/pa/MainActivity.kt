package com.jamiewamz.pa

import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.fragment.app.FragmentActivity
import com.jamiewamz.pa.core.security.BiometricAuthenticator
import com.jamiewamz.pa.ui.MainViewModel
import com.jamiewamz.pa.ui.PaApp

class MainActivity : FragmentActivity() {
    private val container get() = (application as PaApplication).container
    private val viewModel by viewModels<MainViewModel> { MainViewModel.Factory(container) }
    private lateinit var biometricAuthenticator: BiometricAuthenticator

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        biometricAuthenticator = BiometricAuthenticator(
            activity = this,
            onAuthenticated = container.appLockController::unlock,
            onError = { /* The lock screen remains visible and offers an explicit retry. */ },
        )
        setContent {
            PaApp(
                viewModel = viewModel,
                lockController = container.appLockController,
                requestUnlock = {
                    if (biometricAuthenticator.canAuthenticate()) {
                        biometricAuthenticator.authenticate()
                    }
                },
            )
        }
    }

    override fun onStart() {
        super.onStart()
        container.appLockController.onForeground(viewModel.settings.value)
    }

    override fun onStop() {
        container.appLockController.onBackground(viewModel.settings.value)
        super.onStop()
    }
}
