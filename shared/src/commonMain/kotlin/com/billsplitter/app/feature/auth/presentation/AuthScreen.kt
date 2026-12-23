/**
 * AuthScreen — sign in / create account (canvas "Split — New Identity" › Auth).
 *
 * - Top bar: back circle only.
 * - Brand block: torn-receipt logo + "split." wordmark (teal dot), "أهلاً بيك" / "اعمل حسابك" 28sp,
 *   "ادخل علشان فواتيرك وجروباتك تتزامن على كل أجهزتك."
 * - Segmented دخول / حساب جديد; fields: الاسم (sign-up only), الإيميل, الباسورد (+ "٨ حروف على الأقل" on sign-up).
 * - Success / error banners from [AuthUiState].
 * - "أو" + "كمّل بـ Google" (white) / "كمّل بـ Apple" (black) when the platform supports them (SocialSignIn).
 * - Bottom: lime "دخول" / "إنشاء الحساب"; footer link "أو كمّل كضيف وصوّر من غير حساب" goes back.
 *
 * Created by Andrew Abo Alhana — AA
 */
package com.billsplitter.app.feature.auth.presentation

import androidx.compose.ui.draw.clip
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.height
import kotlinx.coroutines.launch
import com.billsplitter.app.core.ui.pressScale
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
        SocialButtons(uiState.isLoading, onIntent)
        // Guest path (canvas footer link): back to the app without an account.
        Text(
            tr("أو كمّل كضيف وصوّر من غير حساب", "Or continue as a guest and scan without an account"),
            style = MaterialTheme.typography.bodySmall.copy(color = AppColors.Text2, fontSize = 13.sp), textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth().clickable { onIntent(AuthIntent.BackClicked) }.padding(vertical = 6.dp),
        )
        // Terms, community rules and privacy policy live on one page (App Review 1.2 and 5.1.1).
        val uri = androidx.compose.ui.platform.LocalUriHandler.current
        Text(
            tr("بدخولك أنت موافق على الشروط وسياسة الخصوصية", "By signing in you agree to the terms and privacy policy"),
            style = MaterialTheme.typography.bodySmall.copy(color = AppColors.Text2, fontSize = 12.sp, textDecoration = androidx.compose.ui.text.style.TextDecoration.Underline), textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth().clickable { runCatching { uri.openUri("https://andrewaboalhana.github.io/BillSplitter/privacy-policy.html#rules") } }.padding(vertical = 4.dp),
        )
    }
}

@Preview
@Composable
private fun AuthPreview() {
    AppTheme { AuthContent(AuthUiState(mode = AuthMode.SignUp, errorMessage = tr("الإيميل ده مسجّل قبل كده", "This email is already registered")), remember { SnackbarHostState() }) {} }
}

/**
 * "أو" divider + native social buttons: white "كمّل بـ Google" (G mark) and black "كمّل بـ Apple".
 * Each opens the platform sheet; a token goes to the ViewModel, a real error shows inline, cancel stays quiet.
 * Hidden entirely when no provider is available on this platform/build.
 */
@Composable
private fun SocialButtons(busy: Boolean, onIntent: (AuthIntent) -> Unit) {
    val social = com.billsplitter.app.core.auth.rememberSocialSignIn()
    if (!social.googleAvailable && !social.appleAvailable) return
    val scope = androidx.compose.runtime.rememberCoroutineScope()
    fun launch(p: com.billsplitter.app.core.auth.SocialProvider) {
        if (busy) return
        scope.launch {
            social.signIn(p)
                .onSuccess { onIntent(AuthIntent.SocialTokenReceived(p, it)) }
                .onFailure { e ->
                    // The reason is shown (short) so setup problems (missing Android OAuth client / SHA-1) are visible.
                    if (e !is com.billsplitter.app.core.auth.SocialCancelled) onIntent(AuthIntent.SocialFailed(
                        tr("معرفناش ندخّلك، جرّب تاني", "Couldn't sign you in, try again") + (e.message?.take(120)?.let { "\n($it)" } ?: ""),
                    ))
                }
        }
    }
    Row(Modifier.fillMaxWidth(), verticalAlignment = androidx.compose.ui.Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        androidx.compose.foundation.layout.Box(Modifier.weight(1f).height(1.dp).background(AppColors.Border))
        Text(tr("أو", "or"), style = MaterialTheme.typography.bodySmall.copy(color = AppColors.Text2))
        androidx.compose.foundation.layout.Box(Modifier.weight(1f).height(1.dp).background(AppColors.Border))
    }
    if (social.googleAvailable) SocialPill(tr("كمّل بـ Google", "Continue with Google"), AppColors.Card, AppColors.Text, border = true, mark = {
        Text("G", style = MaterialTheme.typography.titleMedium.copy(color = androidx.compose.ui.graphics.Color(0xFF4285F4), fontWeight = androidx.compose.ui.text.font.FontWeight.Bold))
    }) { launch(com.billsplitter.app.core.auth.SocialProvider.Google) }
    if (social.appleAvailable) SocialPill(tr("كمّل بـ Apple", "Continue with Apple"), androidx.compose.ui.graphics.Color.Black, androidx.compose.ui.graphics.Color.White, border = false, mark = {
        // The Apple mark lives only in the iOS system font; our own font would draw an empty box.
        Text("\uF8FF", style = MaterialTheme.typography.titleMedium.copy(color = androidx.compose.ui.graphics.Color.White, fontFamily = androidx.compose.ui.text.font.FontFamily.Default))
    }) { launch(com.billsplitter.app.core.auth.SocialProvider.Apple) }
}

@Composable
private fun SocialPill(label: String, bg: androidx.compose.ui.graphics.Color, ink: androidx.compose.ui.graphics.Color, border: Boolean, mark: @Composable () -> Unit, onClick: () -> Unit) {
    val src = androidx.compose.runtime.remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
    val shape = androidx.compose.foundation.shape.RoundedCornerShape(999.dp)
    Row(
        Modifier.fillMaxWidth().pressScale(src).height(52.dp).clip(shape).background(bg)
            .then(if (border) Modifier.border(1.5.dp, AppColors.Border, shape) else Modifier)
            .clickable(interactionSource = src, indication = androidx.compose.material3.ripple(), onClick = onClick),
        horizontalArrangement = Arrangement.spacedBy(10.dp, androidx.compose.ui.Alignment.CenterHorizontally),
        verticalAlignment = androidx.compose.ui.Alignment.CenterVertically,
    ) {
        mark()
        Text(label, style = MaterialTheme.typography.labelLarge.copy(color = ink, fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold))
    }
}
