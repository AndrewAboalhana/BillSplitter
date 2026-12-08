/**
 * AuthScreen — sign in / create account (canvas "Split — New Identity" › Auth).
 *
 * - Top bar: back circle only.
 * - Brand block: torn-receipt logo + "split." wordmark (teal dot), "أهلاً بيك" / "اعمل حسابك" 28sp,
 *   "ادخل علشان فواتيرك وجروباتك تتزامن على كل أجهزتك."
 * - Segmented دخول / حساب جديد; fields: الاسم (sign-up only), الإيميل, الباسورد (+ "٨ حروف على الأقل" on sign-up).
 * - Success / error banners from [AuthUiState].
 * - Bottom: lime "دخول" / "إنشاء الحساب"; footer link "أو كمّل كضيف وصوّر من غير حساب" goes back.
 *
 * Created by Andrew Abo Alhana — AA
 */
package com.billsplitter.app.feature.auth.presentation

import com.billsplitter.app.core.ui.AppColors
import androidx.compose.foundation.clickable
import androidx.compose.ui.unit.sp
import com.billsplitter.app.core.i18n.tr
import androidx.compose.foundation.layout.Row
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
        topBack = { onIntent(AuthIntent.BackClicked) },
        bottomLabel = when {
            uiState.isLoading -> tr("جاري التحميل...", "Loading...")
            signUp -> tr("إنشاء الحساب", "Create account")
            else -> tr("دخول", "Sign in")
        },
        bottomEnabled = !uiState.isLoading,
        onBottomClick = { onIntent(AuthIntent.SubmitClicked) },
    ) {
        // Brand block: logo + wordmark (teal dot), big greeting, one-line why.
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                com.billsplitter.app.core.ui.AppLogo(40.dp)
                com.billsplitter.app.core.ui.Wordmark(28.sp, AppColors.Text, androidx.compose.ui.graphics.Color(0xFF1F8A70))
            }
            Text(if (signUp) tr("اعمل حسابك", "Create your account") else tr("أهلاً بيك", "Welcome"), style = MaterialTheme.typography.headlineMedium.copy(fontSize = 28.sp, fontWeight = androidx.compose.ui.text.font.FontWeight.Bold))
            Text(tr("ادخل علشان فواتيرك وجروباتك تتزامن على كل أجهزتك.", "Sign in so your bills and groups sync across all your devices."), style = MaterialTheme.typography.bodyLarge.copy(color = AppColors.Text2, fontSize = 15.sp, lineHeight = 24.sp))
        }
        com.billsplitter.app.core.ui.SegmentedControl(listOf(tr("دخول", "Sign in"), tr("حساب جديد", "New account")), if (signUp) 1 else 0, Modifier.fillMaxWidth()) { if ((it == 1) != signUp) onIntent(AuthIntent.ModeToggled) }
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
        if (signUp) Text(tr("٨ حروف على الأقل", "At least 8 characters"), style = MaterialTheme.typography.bodySmall.copy(color = AppColors.Text2))
        // Guest path (canvas footer link): back to the app without an account.
        Text(
            tr("أو كمّل كضيف وصوّر من غير حساب", "Or continue as a guest and scan without an account"),
            style = MaterialTheme.typography.bodySmall.copy(color = AppColors.Text2, fontSize = 13.sp), textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth().clickable { onIntent(AuthIntent.BackClicked) }.padding(vertical = 6.dp),
        )
    }
}

@Preview
@Composable
private fun AuthPreview() {
    AppTheme { AuthContent(AuthUiState(mode = AuthMode.SignUp, errorMessage = tr("الإيميل ده مسجّل قبل كده", "This email is already registered")), remember { SnackbarHostState() }) {} }
}
