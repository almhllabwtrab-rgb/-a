package com.lawfirm.manager

import android.os.Bundle
import android.os.SystemClock
import android.view.WindowManager
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.foundation.Image
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.fragment.app.FragmentActivity
import com.lawfirm.manager.ui.AppNav
import com.lawfirm.manager.ui.theme.LawFirmTheme
import com.lawfirm.manager.util.Biometrics

class MainActivity : FragmentActivity() {
    private var locked by mutableStateOf(false)
    private var authenticating = false
    private var stoppedAt = 0L
    private val prefs get() = (application as LawFirmApp).container.prefs

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        locked = prefs.lockEnabled
        updateSecureFlag()
        setContent {
            val mode by prefs.theme.collectAsState()
            LawFirmTheme(mode) {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    if (locked) LockScreen(onUnlock = { authenticate() }) else AppNav(onLockSettingChanged = { updateSecureFlag() })
                }
            }
        }
    }

    override fun onStop() {
        super.onStop()
        stoppedAt = SystemClock.elapsedRealtime()
    }

    override fun onStart() {
        super.onStart()
        // Re-lock if the app stayed in background > 60 s (so camera / file pickers don't re-lock immediately).
        if (prefs.lockEnabled && stoppedAt > 0 && SystemClock.elapsedRealtime() - stoppedAt > 60_000) locked = true
    }

    override fun onResume() {
        super.onResume()
        if (locked && prefs.lockEnabled) authenticate()
    }

    private fun authenticate() {
        if (authenticating) return
        authenticating = true
        Biometrics.authenticate(this,
            onSuccess = { authenticating = false; locked = false },
            onFailure = { authenticating = false })
    }

    private fun updateSecureFlag() {
        if (prefs.lockEnabled) window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
        else window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
    }
}

@androidx.compose.runtime.Composable
private fun LockScreen(onUnlock: () -> Unit) {
    Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.primaryContainer) {
        Column(Modifier.fillMaxSize(), Arrangement.Center, Alignment.CenterHorizontally) {
            Image(painterResource(R.drawable.ic_scale), null, Modifier.size(120.dp))
            Spacer(Modifier.height(12.dp))
            Text("التطبيق مقفل", style = MaterialTheme.typography.headlineSmall, color = MaterialTheme.colorScheme.onPrimaryContainer)
            Spacer(Modifier.height(20.dp))
            Button(onClick = onUnlock) { Text("فتح القفل") }
        }
    }
}
