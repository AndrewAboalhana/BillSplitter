package com.billsplitter.app.feature.pro.presentation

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
            Text("أنت مشترك في Pro 💛", style = MaterialTheme.typography.titleLarge)
            uiState.pro.expiresDate?.let { Hint(if (uiState.pro.status == "canceled") "الاشتراك ملغي — شغّال لحد $it" else "بيتجدد في $it") }
            Hint("جروبات غير محدودة • أسماء محفوظة • فواتير روشة")
        }
    }
    GhostButton("إدارة الاشتراك في المتجر", { onIntent(ProIntent.ManageClicked) }, Modifier.fillMaxWidth())
    GhostButton("استعادة المشتريات", { onIntent(ProIntent.RestoreClicked) }, Modifier.fillMaxWidth())
    Hint("الإلغاء بيتم من المتجر. لو لغيت، Pro بيفضل شغال لحد آخر فترة دفعتها.")
}

@Composable
private fun UpsellSection(uiState: ProUiState, onIntent: (ProIntent) -> Unit) {
    AppCard {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("الخطة المجانية", style = MaterialTheme.typography.titleLarge)
            Hint("3 فواتير في اليوم • جروب واحد • أسماء الأشخاص مش بتتحفظ")
        }
    }
    AppCard {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("مع Pro", style = MaterialTheme.typography.titleLarge)
            listOf("جروبات غير محدودة", "احفظ أسماء صحابك من غير جروب", "فواتير روشة بالأنيميشن والثيمات", "ذكريات وملخص السنة").forEach {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) { Text("✓"); Text(it, style = MaterialTheme.typography.bodyMedium) }
            }
        }
    }
    when {
        uiState.pending -> {
            AppCard {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("⏳ الدفع لسه معلّق", style = MaterialTheme.typography.titleLarge)
                    Hint("Pro هيشتغل أول ما المتجر يأكّد الدفع (ممكن لحد 48 ساعة لو دفعت من رصيد الموبايل).")
                }
            }
            GoldButton("اتأكد من الدفع", { onIntent(ProIntent.RestoreClicked) }, Modifier.fillMaxWidth(), enabled = !uiState.purchasing)
        }
        !uiState.signedIn -> {
            Hint("سجّل دخول بحساب الأول عشان اشتراكك يتحفظ ويرجعلك على أي جهاز.")
            GoldButton("سجّل دخول / اعمل حساب", { onIntent(ProIntent.SignInClicked) }, Modifier.fillMaxWidth())
        }
        uiState.product == null && uiState.productLoaded -> Hint("الاشتراك مش متاح على جهازك دلوقتي.")
        else -> {
            val p = uiState.product
            val label = when {
                uiState.purchasing -> "جاري المعالجة..."
                p?.trialDays != null -> "جرّب ${p.trialDays} أيام مجاناً"
                else -> "اشترك في Pro"
            }
            GoldButton(label, { onIntent(ProIntent.SubscribeClicked) }, Modifier.fillMaxWidth(), enabled = !uiState.purchasing && p != null)
            if (p != null) Hint("بعد التجربة ${p.price} / شهر. تقدر تلغي في أي وقت من المتجر.")
            GhostButton("استعادة المشتريات", { onIntent(ProIntent.RestoreClicked) }, Modifier.fillMaxWidth())
        }
    }
}
