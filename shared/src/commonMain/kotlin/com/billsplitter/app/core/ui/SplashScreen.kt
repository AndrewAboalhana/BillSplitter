package com.billsplitter.app.core.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.tooling.preview.Preview

/** In-app splash (after the OS launch screen). Mirrors the "Screen / Splash" frame in Figma. */
@Composable
fun SplashScreen() {
    Box(Modifier.fillMaxSize()) {
        AppBackdrop()
        Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
            AppLogo(99.dp)
            Spacer(Modifier.height(14.dp))
            Text("قسّم الحساب", style = MaterialTheme.typography.headlineMedium.copy(brush = AppColors.GoldGradient))
            Spacer(Modifier.height(14.dp))
            Text("ارفع أي فاتورة وقسّمها على الجماعة", style = MaterialTheme.typography.bodySmall)
        }
    }
}

@Preview
@Composable
private fun SplashPreview() { AppTheme { SplashScreen() } }
