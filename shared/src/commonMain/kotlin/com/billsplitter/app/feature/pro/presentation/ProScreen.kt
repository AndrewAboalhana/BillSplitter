package com.billsplitter.app.feature.pro.presentation

import com.billsplitter.app.core.i18n.tr
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.billsplitter.app.core.base.CollectEffects
import com.billsplitter.app.core.ui.AppCard
import com.billsplitter.app.core.ui.GhostButton
import com.billsplitter.app.core.ui.GoldButton
import com.billsplitter.app.core.ui.Hint
import com.billsplitter.app.core.ui.InlineError
import com.billsplitter.app.core.ui.StepScaffold
import kotlinx.coroutines.launch
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun ProScreen(
    onNavigateBack: () -> Unit,
    onNavigateToAuth: () -> Unit,
    viewModel: ProViewModel = koinViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val uriHandler = LocalUriHandler.current

    CollectEffects(viewModel.effect) { effect ->
        when (effect) {
            ProUiEffect.Navigation.NavigateBack -> onNavigateBack()
            ProUiEffect.Navigation.ToAuth -> onNavigateToAuth()
            is ProUiEffect.Ui.ShowMessage -> scope.launch { snackbar.showSnackbar(effect.message) }
            is ProUiEffect.Ui.OpenUrl -> runCatching { uriHandler.openUri(effect.url) }
        }
    }

    ProContent(uiState, snackbar, viewModel::onIntent)
}

@Composable
private fun ProContent(uiState: ProUiState, snackbar: SnackbarHostState, onIntent: (ProIntent) -> Unit) {
    StepScaffold(snackbar = snackbar, title = "Pro 👑", topBack = { onIntent(ProIntent.BackClicked) }) {
        if (uiState.pro.isPro) ActiveSection(uiState, onIntent) else UpsellSection(uiState, onIntent)
        if (uiState.errorMessage != null) InlineError(uiState.errorMessage)
    }
}

@Composable
private fun ActiveSection(uiState: ProUiState, onIntent: (ProIntent) -> Unit) {
    AppCard {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(tr("أنت مشترك في Pro 💛", "You're subscribed to Pro 💛"), style = MaterialTheme.typography.titleLarge)
            uiState.pro.expiresDate?.let { Hint(if (uiState.pro.status == "canceled") tr("الاشتراك ملغي — شغّال لحد $it", "Subscription canceled — active until $it") else tr("بيتجدد في $it", "Renews on $it")) }
            Hint(tr("جروبات غير محدودة • أسماء محفوظة • فواتير روشة", "Unlimited groups • Saved names • Fancy receipts"))
        }
    }
    GhostButton(tr("إدارة الاشتراك في المتجر", "Manage subscription in the store"), { onIntent(ProIntent.ManageClicked) }, Modifier.fillMaxWidth())
    GhostButton(tr("استعادة المشتريات", "Restore purchases"), { onIntent(ProIntent.RestoreClicked) }, Modifier.fillMaxWidth())
    Hint(tr("الإلغاء بيتم من المتجر. لو لغيت، Pro بيفضل شغال لحد آخر فترة دفعتها.", "Cancellation is done from the store. If you cancel, Pro stays active until the end of the period you paid for."))
}

@Composable
private fun UpsellSection(uiState: ProUiState, onIntent: (ProIntent) -> Unit) {
    AppCard {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(tr("الخطة المجانية", "Free plan"), style = MaterialTheme.typography.titleLarge)
            Hint(tr("3 فواتير في اليوم • جروب واحد • أسماء الأشخاص مش بتتحفظ", "3 scans a day • One group • People's names aren't saved"))
        }
    }
    AppCard {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(tr("مع Pro", "With Pro"), style = MaterialTheme.typography.titleLarge)
            listOf(tr("جروبات غير محدودة", "Unlimited groups"), tr("احفظ أسماء صحابك من غير جروب", "Save your friends' names without a group"), tr("فواتير روشة بالأنيميشن والثيمات", "Fancy receipts with animation and themes"), tr("ذكريات وملخص السنة", "Memories and year recap")).forEach {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) { Text("✓"); Text(it, style = MaterialTheme.typography.bodyMedium) }
            }
        }
    }
    when {
        uiState.pending -> {
            AppCard {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(tr("⏳ الدفع لسه معلّق", "⏳ Payment is still pending"), style = MaterialTheme.typography.titleLarge)
                    Hint(tr("Pro هيشتغل أول ما المتجر يأكّد الدفع (ممكن لحد 48 ساعة لو دفعت من رصيد الموبايل).", "Pro will start as soon as the store confirms the payment (up to 48 hours if you paid with phone credit)."))
                }
            }
            GoldButton(tr("اتأكد من الدفع", "Check payment"), { onIntent(ProIntent.RestoreClicked) }, Modifier.fillMaxWidth(), enabled = !uiState.purchasing)
        }
        !uiState.signedIn -> {
            Hint(tr("سجّل دخول بحساب الأول عشان اشتراكك يتحفظ ويرجعلك على أي جهاز.", "Sign in with an account first so your subscription is saved and follows you to any device."))
            GoldButton(tr("سجّل دخول / اعمل حساب", "Sign in / create account"), { onIntent(ProIntent.SignInClicked) }, Modifier.fillMaxWidth())
        }
        uiState.product == null && uiState.productLoaded -> Hint(tr("الاشتراك مش متاح على جهازك دلوقتي.", "Subscriptions aren't available on your device right now."))
        else -> {
            val p = uiState.product
            val label = when {
                uiState.purchasing -> tr("جاري المعالجة...", "Processing...")
                p?.trialDays != null -> tr("جرّب ${p.trialDays} أيام مجاناً", "Try ${p.trialDays} days free")
                else -> tr("اشترك في Pro", "Subscribe to Pro")
            }
            GoldButton(label, { onIntent(ProIntent.SubscribeClicked) }, Modifier.fillMaxWidth(), enabled = !uiState.purchasing && p != null)
            if (p != null) Hint(tr("بعد التجربة ${p.price} / شهر. تقدر تلغي في أي وقت من المتجر.", "After the trial: ${p.price} / month. You can cancel anytime from the store."))
            GhostButton(tr("استعادة المشتريات", "Restore purchases"), { onIntent(ProIntent.RestoreClicked) }, Modifier.fillMaxWidth())
        }
    }
}
