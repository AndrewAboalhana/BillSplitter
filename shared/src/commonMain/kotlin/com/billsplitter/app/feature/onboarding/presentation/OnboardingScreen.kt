/**
 * OnboardingScreen
 *
 * Created by Andrew Abo Alhana — AA
 */
package com.billsplitter.app.feature.onboarding.presentation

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

/** Figma "AR/01 Onboarding": logo 96, Title/L, Body/L, "how it works" + 3 FeatureRows, primary + secondary pill buttons pinned at the bottom. */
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
        Column(Modifier.fillMaxSize().widthIn(max = 560.dp)) {
            Column(
                Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp).padding(top = 32.dp, bottom = 16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                com.billsplitter.app.core.ui.HeroCard {
                    AppLogo(64.dp, background = AppColors.Action, left = AppColors.OnAction, right = androidx.compose.ui.graphics.Color(0xFF1F8A70))
                    Text(tr("قسّم الحساب، من غير وجع دماغ", "Split the bill, no headaches"), style = MaterialTheme.typography.headlineMedium.copy(color = AppColors.OnHero))
                    Text(tr("صوّر الفاتورة، وزّع الأصناف، وكل واحد يعرف حسابه.", "Snap the receipt, assign the items, and everyone knows their share."), style = MaterialTheme.typography.bodyLarge.copy(color = AppColors.OnHero.copy(alpha = 0.85f), fontSize = 16.sp, lineHeight = 26.sp))
                }
                Text(tr("إزاي بتشتغل؟", "How does it work?"), style = MaterialTheme.typography.titleMedium, modifier = Modifier.fillMaxWidth().padding(top = 8.dp))
                FeatureRow(AppIcon.Camera, tr("صوّر الفاتورة", "Snap the receipt"), tr("بنقرأ الأصناف والأسعار لوحدنا", "We read the items and prices for you"))
                FeatureRow(AppIcon.Users, tr("ضيف صحابك", "Add your friends"), tr("وكل واحد يختار اللي أكله", "and everyone picks what they ate"))
                FeatureRow(AppIcon.Receipt, tr("شوف حساب كل واحد", "See each person's share"), tr("شامل الخدمة والضريبة", "Including service and VAT"))
            }
            Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp).padding(bottom = 16.dp, top = 8.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                GoldButton(tr("ابدأ", "Start"), { onIntent(OnboardingIntent.StartClicked) }, Modifier.fillMaxWidth())
                GhostButton(tr("عندي حساب", "I have an account"), { onIntent(OnboardingIntent.SignInClicked) }, Modifier.fillMaxWidth())
            }
        }
    }
}

@Preview
@Composable
private fun OnboardingPreview() {
    AppTheme { OnboardingContent {} }
}
