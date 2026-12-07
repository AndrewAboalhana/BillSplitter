package com.billsplitter.app.feature.auth.presentation

import com.billsplitter.app.core.i18n.tr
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
import com.billsplitter.app.core.ui.Banner
import com.billsplitter.app.core.ui.BannerKind
import com.billsplitter.app.core.ui.LabeledField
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
        title = if (signUp) tr("اعمل حسابك", "Create your account") else tr("أهلاً بيك", "Welcome"),
        subtitle = tr("سجّل دخولك عشان فواتيرك وجروباتك تتزامن.", "Sign in so your bills and groups sync."),
        onBack = { onIntent(AuthIntent.BackClicked) },
        bottomLabel = when {
            uiState.isLoading -> tr("جاري التحميل...", "Loading...")
            signUp -> tr("إنشاء الحساب", "Create account")
            else -> tr("دخول", "Sign in")
        },
        bottomEnabled = !uiState.isLoading,
        onBottomClick = { onIntent(AuthIntent.SubmitClicked) },
    ) {
        if (uiState.infoMessage != null) InlineSuccess(uiState.infoMessage)
        if (signUp) LabeledField(tr("الاسم", "Name")) { AppField(uiState.name, { onIntent(AuthIntent.NameChanged(it)) }, tr("اسمك (بيظهر لأصحابك)", "Your name (shown to your friends)"), Modifier.fillMaxWidth()) }
        LabeledField(tr("الإيميل", "Email")) { AppField(uiState.email, { onIntent(AuthIntent.EmailChanged(it)) }, tr("اكتب هنا", "Type here"), Modifier.fillMaxWidth(), keyboardType = KeyboardType.Email) }
        LabeledField(tr("الباسورد", "Password")) {
            AppField(
                uiState.password, { onIntent(AuthIntent.PasswordChanged(it)) },
                if (signUp) tr("8 حروف على الأقل", "At least 8 characters") else tr("اكتب هنا", "Type here"),
                Modifier.fillMaxWidth(), keyboardType = KeyboardType.Password, visualTransformation = PasswordVisualTransformation(),
            )
        }
        if (uiState.errorMessage != null) InlineError(uiState.errorMessage)
        Text(
            if (signUp) tr("عندك حساب؟ سجّل دخول", "Have an account? Sign in") else tr("معندكش حساب؟ اعمل واحد", "No account? Create one"),
            style = MaterialTheme.typography.labelLarge.copy(color = com.billsplitter.app.core.ui.AppColors.Gold),
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp).clickableNoRipple { onIntent(AuthIntent.ModeToggled) },
        )
        Banner(BannerKind.Info, tr("الحساب بيخلّي فواتيرك وجروباتك تتزامن على كل أجهزتك.", "An account keeps your bills and groups synced across all your devices."))
    }
}

@Preview
@Composable
private fun AuthPreview() {
    AppTheme { AuthContent(AuthUiState(mode = AuthMode.SignUp, errorMessage = tr("الإيميل ده مسجّل قبل كده", "This email is already registered")), remember { SnackbarHostState() }) {} }
}
