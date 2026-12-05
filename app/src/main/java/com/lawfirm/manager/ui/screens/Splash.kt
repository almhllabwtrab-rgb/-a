package com.lawfirm.manager.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.lawfirm.manager.R
import com.lawfirm.manager.ui.theme.Gold
import com.lawfirm.manager.ui.theme.Navy
import kotlinx.coroutines.delay

@Composable
fun SplashScreen(onDone: () -> Unit) {
    val alpha = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        alpha.animateTo(1f, androidx.compose.animation.core.tween(700))
        delay(900)
        onDone()
    }
    Column(
        Modifier.fillMaxSize().background(Navy).alpha(alpha.value),
        Arrangement.Center, Alignment.CenterHorizontally
    ) {
        Image(painterResource(R.drawable.ic_scale), null, Modifier.size(140.dp))
        Spacer(Modifier.height(12.dp))
        Text("مكتب المحاماة", style = MaterialTheme.typography.headlineMedium, color = Color.White)
        Text("إدارة القضايا والجلسات", color = Gold, style = MaterialTheme.typography.bodyLarge)
    }
}
