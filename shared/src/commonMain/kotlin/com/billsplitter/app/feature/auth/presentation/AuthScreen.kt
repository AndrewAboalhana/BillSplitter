package com.billsplitter.app.feature.auth.presentation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.billsplitter.app.core.base.CollectEffects
import com.billsplitter.app.core.ui.AppCard
import com.billsplitter.app.core.ui.AppField
import com.billsplitter.app.core.ui.AppLogo
import com.billsplitter.app.core.ui.AppTheme
import com.billsplitter.app.core.ui.Hint
import com.billsplitter.app.core.ui.InlineError
import com.billsplitter.app.core.ui.InlineSuccess
import com.billsplitter.app.core.ui.StepScaffold
import com.billsplitter.app.core.ui.clickableNoRipple
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun AuthScreen(
    onDone: () -> Unit,
    onNavigateBack: () -> Unit,
    viewModel: AuthViewModel = koinViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }

    CollectEffects(viewModel.effect) { effect ->
        when (effect) {
            AuthUiEffect.Navigation.Done -> onDone()
            AuthUiEffect.Navigation.NavigateBack -> onNavigateBack()
        }
    }

    AuthContent(uiState, snackbar, viewModel::onIntent)
}

@Composable
private fun AuthContent(uiState: AuthUiState, snackbar: SnackbarHostState, onIntent: (AuthIntent) -> Unit) {
    val signUp = uiState.mode == AuthMode.SignUp
    StepScaffold(
        snackbar = snackbar,
        onBack = { onIntent(AuthIntent.BackClicked) },
        bottomLabel = when {
            uiState.isLoading -> "جاري التحميل..."
            signUp -> "إنشاء الحساب"
            else -> "دخول"
        },
        bottomEnabled = !uiState.isLoading,
        onBottomClick = { onIntent(AuthIntent.SubmitClicked) },
    ) {
        AppCard {
            Column(Modifier.fillMaxWidth().padding(vertical = 6.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
                AppLogo(56.dp)
                Text(if (signUp) "اعمل حسابك" else "سجّل دخول", style = MaterialTheme.typography.titleLarge)
                Text(
                    "الحساب بيخليك تعمل جروبات وتدعو أصحابك وتمسح الفواتير بالـ AI من غير ما تحتاج أي API key.",
                    style = MaterialTheme.typography.bodySmall, textAlign = TextAlign.Center,
                )
            }
        }
        if (uiState.infoMessage != null) InlineSuccess(uiState.infoMessage)
        if (signUp) AppField(uiState.name, { onIntent(AuthIntent.NameChanged(it)) }, "اسمك (بيظهر لأصحابك)", Modifier.fillMaxWidth())
        AppField(uiState.email, { onIntent(AuthIntent.EmailChanged(it)) }, "الإيميل", Modifier.fillMaxWidth(), keyboardType = KeyboardType.Email)
        AppField(
            uiState.password, { onIntent(AuthIntent.PasswordChanged(it)) },
            if (signUp) "الباسورد (8 حروف على الأقل)" else "الباسورد",
            Modifier.fillMaxWidth(), keyboardType = KeyboardType.Password, visualTransformation = PasswordVisualTransformation(),
        )
        if (uiState.errorMessage != null) InlineError(uiState.errorMessage)
        Text(
            if (signUp) "عندك حساب؟ سجّل دخول" else "معندكش حساب؟ اعمل واحد",
            style = MaterialTheme.typography.labelLarge.copy(color = com.billsplitter.app.core.ui.AppColors.Gold),
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp).clickableNoRipple { onIntent(AuthIntent.ModeToggled) },
        )
        Hint("🔒 باسوردك بيتخزن مشفّر عند Supabase، ومنشوفوش.")
    }
}

@Preview
@Composable
private fun AuthPreview() {
    AppTheme { AuthContent(AuthUiState(mode = AuthMode.SignUp, errorMessage = "الإيميل ده مسجّل قبل كده"), remember { SnackbarHostState() }) {} }
}
