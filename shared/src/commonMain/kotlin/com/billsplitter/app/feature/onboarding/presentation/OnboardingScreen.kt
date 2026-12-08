/**
 * OnboardingScreen — first launch (canvas "Split — New Identity" › Onboarding).
 *
 * - A forest hero fills the screen (32dp radius): teal disc + rotated lime bar decorations, a tilted white
 *   "نصيب كريم · ٢١٠٫٥٠ ج.م · شامل الخدمة والضريبة" sample card, and at the bottom the logo + "split." wordmark,
 *   "قسّم الحساب، من غير وجع دماغ" (32sp), the one-line pitch and page dots.
 * - Under it: lime "يلا نبدأ" (→ Home) and the "عندي حساب" text link (→ Auth).
 *
 * Created by Andrew Abo Alhana — AA
 */
package com.billsplitter.app.feature.onboarding.presentation

import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.clickable
import com.billsplitter.app.core.i18n.tr
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.billsplitter.app.core.base.CollectEffects
import com.billsplitter.app.core.ui.AppColors
import com.billsplitter.app.core.ui.AppIcon
import com.billsplitter.app.core.ui.AppLogo
import com.billsplitter.app.core.ui.AppTheme
import com.billsplitter.app.core.ui.FeatureRow
import com.billsplitter.app.core.ui.GhostButton
import com.billsplitter.app.core.ui.GoldButton
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun OnboardingScreen(
    onStart: () -> Unit,
    onSignIn: () -> Unit,
    viewModel: OnboardingViewModel = koinViewModel(),
) {
    CollectEffects(viewModel.effect) { effect ->
        when (effect) {
            OnboardingUiEffect.Navigation.ToHome -> onStart()
            OnboardingUiEffect.Navigation.ToSignIn -> onSignIn()
        }
    }
    OnboardingContent(viewModel::onIntent)
}

@Composable
private fun OnboardingContent(onIntent: (OnboardingIntent) -> Unit) {
    Box(Modifier.fillMaxSize().background(AppColors.Bg).windowInsetsPadding(WindowInsets.safeDrawing), contentAlignment = Alignment.TopCenter) {
        Column(Modifier.fillMaxSize().widthIn(max = 560.dp).padding(start = 20.dp, end = 20.dp, top = 20.dp, bottom = 16.dp), verticalArrangement = Arrangement.spacedBy(18.dp)) {
            // 1. Forest hero filling the screen, content pinned to the bottom.
            Box(Modifier.weight(1f).fillMaxWidth().clip(RoundedCornerShape(32.dp)).background(AppColors.Hero)) {
                // Decorations: big teal disc (top end) + lime bar rotated 18°.
                Box(Modifier.align(Alignment.TopEnd).offset(x = 80.dp, y = (-60).dp).size(300.dp).clip(CircleShape).background(Color(0xFF1F8A70).copy(alpha = 0.6f)))
                Box(Modifier.align(Alignment.TopEnd).offset(x = (-120).dp, y = (-30).dp).rotate(18f).size(width = 36.dp, height = 360.dp).clip(RoundedCornerShape(18.dp)).background(AppColors.Action))
                // Floating share card ("نصيب كريم"), tilted −6°.
                Column(
                    Modifier.align(Alignment.TopStart).offset(x = 40.dp, y = 110.dp).rotate(-6f).width(180.dp)
                        .shadow(20.dp, RoundedCornerShape(20.dp)).clip(RoundedCornerShape(20.dp)).background(Color.White).padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(tr("نصيب كريم", "Karim's share"), style = MaterialTheme.typography.bodySmall.copy(color = Color(0xFF5E6B63)))
                    Text(tr("٢١٠٫٥٠ ج.م", "210.50 EGP"), style = MaterialTheme.typography.titleLarge.copy(color = Color(0xFF0E1A14), fontSize = 22.sp, fontWeight = FontWeight.Bold))
                    com.billsplitter.app.core.ui.StatusChip(tr("شامل الخدمة والضريبة", "Incl. service & VAT"), com.billsplitter.app.core.ui.ChipKind.Owed)
                }
                Column(Modifier.align(Alignment.BottomStart).fillMaxWidth().padding(24.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        AppLogo(48.dp, background = AppColors.Action, left = AppColors.OnAction, right = Color(0xFF1F8A70))
                        com.billsplitter.app.core.ui.Wordmark(34.sp, AppColors.OnHero, AppColors.Action)
                    }
                    Text(tr("قسّم الحساب، من غير وجع دماغ", "Split the bill, no headaches"), style = MaterialTheme.typography.headlineLarge.copy(color = AppColors.OnHero, fontSize = 32.sp, fontWeight = FontWeight.Bold, lineHeight = 40.sp))
                    Text(tr("صوّر الفاتورة، وزّع الأصناف، وكل واحد يعرف نصيبه بالخدمة والضريبة.", "Snap the receipt, assign the items, and everyone knows their share with service and VAT."), style = MaterialTheme.typography.bodyLarge.copy(color = AppColors.OnHero.copy(alpha = 0.85f), fontSize = 15.sp, lineHeight = 24.sp))
                    // Page dots (first active).
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Box(Modifier.size(width = 22.dp, height = 6.dp).clip(RoundedCornerShape(3.dp)).background(AppColors.Action))
                        repeat(2) { Box(Modifier.size(6.dp).clip(CircleShape).background(AppColors.OnHero.copy(alpha = 0.4f))) }
                    }
                }
            }
            // 2. Actions.
            GoldButton(tr("يلا نبدأ", "Let's start"), { onIntent(OnboardingIntent.StartClicked) }, Modifier.fillMaxWidth())
            Text(
                tr("عندي حساب", "I have an account"),
                style = MaterialTheme.typography.labelLarge.copy(color = AppColors.Gold, fontSize = 15.sp, fontWeight = FontWeight.SemiBold),
                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                modifier = Modifier.fillMaxWidth().clickable { onIntent(OnboardingIntent.SignInClicked) }.padding(6.dp),
            )
        }
    }
}

@Preview
@Composable
private fun OnboardingPreview() {
    AppTheme { OnboardingContent {} }
}
