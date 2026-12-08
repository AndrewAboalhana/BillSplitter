/**
 * SplashScreen — in-app splash after the OS launch screen (canvas › Splash): full forest background,
 * centred torn-receipt logo (lime tile), "split." wordmark (lime dot, 44sp) and the tagline at 70% opacity.
 *
 * Created by Andrew Abo Alhana — AA
 */
package com.billsplitter.app.core.ui

import com.billsplitter.app.core.i18n.tr
import androidx.compose.foundation.background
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.tooling.preview.Preview

/** In-app splash (after the OS launch screen): logo, name, one calm line. */
@Composable
fun SplashScreen() {
    Box(Modifier.fillMaxSize().background(AppColors.Hero)) {
        Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
            AppLogo(112.dp, background = AppColors.Action, left = AppColors.OnAction, right = Color(0xFF1F8A70))
            Spacer(Modifier.height(18.dp))
            Wordmark(44.sp, AppColors.OnHero, AppColors.Action)
            Spacer(Modifier.height(10.dp))
            Text(tr("قسّم الحساب، من غير وجع دماغ", "Split the bill, no headaches"), style = MaterialTheme.typography.bodyMedium.copy(color = AppColors.OnHero.copy(alpha = 0.7f), fontSize = 14.sp))
        }
    }
}

@Preview
@Composable
private fun SplashPreview() { AppTheme { SplashScreen() } }
