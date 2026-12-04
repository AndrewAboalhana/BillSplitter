package com.billsplitter.app.feature.settings.presentation

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.foundation.layout.offset
import androidx.compose.ui.unit.IntOffset
import kotlinx.coroutines.launch
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.billsplitter.app.core.base.CollectEffects
import com.billsplitter.app.core.ui.AppBackdrop
import com.billsplitter.app.core.ui.AppColors
import com.billsplitter.app.core.ui.AppField
import com.billsplitter.app.core.ui.AppTheme
import com.billsplitter.app.core.ui.CircleIconButton
import com.billsplitter.app.core.ui.GoldButton
import com.billsplitter.app.core.ui.GoldPanel
import com.billsplitter.app.core.ui.clickableNoRipple
import com.billsplitter.app.feature.settings.domain.model.AiProvider
import com.billsplitter.app.feature.settings.domain.model.AppSettings
import androidx.compose.ui.tooling.preview.Preview
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun SettingsScreen(
    onNavigateBack: () -> Unit,
    viewModel: SettingsViewModel = koinViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    CollectEffects(viewModel.effect) { effect ->
        when (effect) {
            SettingsUiEffect.Navigation.NavigateBack -> onNavigateBack()
            is SettingsUiEffect.Ui.ShowMessage -> Unit // shown by the screen we return to
        }
    }

    SettingsContent(uiState, viewModel::onIntent)
}

/** Bottom sheet over a dimmed backdrop — Figma "Screen / Settings" (web .modal-sheet). */
@Composable
private fun SettingsContent(uiState: SettingsUiState, onIntent: (SettingsIntent) -> Unit) {
    val form = uiState.form
    var reveal by remember { mutableStateOf(false) }
    val keyTransform = if (reveal) VisualTransformation.None else PasswordVisualTransformation()
    val gemini = form.provider == AiProvider.Gemini
    val scope = rememberCoroutineScope()
    val sheetOffsetY = remember { Animatable(0f) }

    Box(Modifier.fillMaxSize()) {
        AppBackdrop()
        Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.7f)).clickableNoRipple { onIntent(SettingsIntent.BackClicked) })
        Column(
            Modifier.align(Alignment.BottomCenter).widthIn(max = 460.dp).fillMaxWidth().fillMaxHeight(0.9f)
                .offset { IntOffset(0, sheetOffsetY.value.toInt()) }
                .pointerInput(Unit) {
                    detectVerticalDragGestures(
                        onVerticalDrag = { _, dragAmount ->
                            scope.launch {
                                sheetOffsetY.snapTo((sheetOffsetY.value + dragAmount).coerceAtLeast(0f))
                            }
                        },
                        onDragEnd = {
                            scope.launch {
                                if (sheetOffsetY.value > 300f) {
                                    onIntent(SettingsIntent.BackClicked)
                                    sheetOffsetY.snapTo(0f)
                                } else {
                                    sheetOffsetY.animateTo(0f, spring())
                                }
                            }
                        },
                        onDragCancel = {
                            scope.launch { sheetOffsetY.animateTo(0f, spring()) }
                        },
                    )
                }
                .clip(RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp))
                .background(AppColors.Bg2)
                .border(BorderStroke(1.dp, AppColors.Border2), RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp))
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .clickableNoRipple { },
        ) {
            Box(Modifier.padding(top = 12.dp).size(width = 38.dp, height = 4.dp).clip(RoundedCornerShape(4.dp)).background(AppColors.Border2).align(Alignment.CenterHorizontally))
            Row(Modifier.fillMaxWidth().padding(start = 18.dp, end = 18.dp, top = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                Text("🔑 إعداد الـ AI", style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f))
                CircleIconButton("✕", { onIntent(SettingsIntent.BackClicked) }, size = 30)
            }
            Column(
                Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 18.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                ProviderTabs(form.provider) { onIntent(SettingsIntent.ProviderChanged(it)) }
                if (gemini) GeminiInstructions() else OpenAiInstructions()
                GoldPanel {
                    Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                        Text(if (gemini) "🔑 Gemini API Key" else "🔑 OpenAI API Key", style = MaterialTheme.typography.bodySmall)
                        AppField(
                            value = if (gemini) form.geminiKey else form.openAiKey,
                            onValueChange = { if (gemini) onIntent(SettingsIntent.GeminiKeyChanged(it)) else onIntent(SettingsIntent.OpenAiKeyChanged(it)) },
                            placeholder = if (gemini) "AIza..." else "sk-...",
                            visualTransformation = keyTransform,
                            keyboardType = KeyboardType.Password,
                            trailing = { Text(if (reveal) "🙈" else "👁", modifier = Modifier.clickableNoRipple { reveal = !reveal }.padding(start = 8.dp)) },
                        )
                        Text("الموديل", style = MaterialTheme.typography.bodySmall)
                        AppField(
                            value = if (gemini) form.geminiModel else form.openAiModel,
                            onValueChange = { if (gemini) onIntent(SettingsIntent.GeminiModelChanged(it)) else onIntent(SettingsIntent.OpenAiModelChanged(it)) },
                            placeholder = if (gemini) AppSettings.DEFAULT_GEMINI_MODEL else AppSettings.DEFAULT_OPENAI_MODEL,
                        )
                    }
                }
                Text(
                    "🔒 الـ key محفوظ على جهازك بس، وبيتبعت مباشرة لـ ${if (gemini) "Google" else "OpenAI"} — مفيش سيرفر وسيط.",
                    style = MaterialTheme.typography.labelMedium,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            GoldButton("حفظ", { onIntent(SettingsIntent.SaveClicked) }, Modifier.fillMaxWidth().padding(start = 18.dp, end = 18.dp, top = 4.dp, bottom = 16.dp))
        }
    }
}

/** Figma "ProvTab" row (web .prov-tabs). */
@Composable
private fun ProviderTabs(selected: AiProvider, onSelect: (AiProvider) -> Unit) {
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(AppColors.Bg3).padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        ProviderTab("✨", "Gemini", "مجاني", selected == AiProvider.Gemini, true, Modifier.weight(1f)) { onSelect(AiProvider.Gemini) }
        ProviderTab("🤖", "OpenAI", "مدفوع", selected == AiProvider.OpenAi, false, Modifier.weight(1f)) { onSelect(AiProvider.OpenAi) }
    }
}

@Composable
private fun ProviderTab(emoji: String, name: String, badge: String, active: Boolean, free: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val shape = RoundedCornerShape(9.dp)
    Column(
        modifier.clip(shape)
            .then(if (active) Modifier.background(Brush.linearGradient(listOf(AppColors.Gold.copy(alpha = 0.18f), AppColors.Gold.copy(alpha = 0.08f)))).border(BorderStroke(1.dp, AppColors.Gold.copy(alpha = 0.25f)), shape) else Modifier)
            .clickable(onClick = onClick)
            .padding(horizontal = 4.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Text(emoji, fontSize = 18.sp)
        Text(name, style = MaterialTheme.typography.labelLarge.copy(fontSize = 12.sp, color = if (active) AppColors.Gold else AppColors.Text2))
        Text(badge, style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, color = if (free) AppColors.Green else AppColors.Text2))
    }
}

@Composable
private fun GeminiInstructions() = InstructionBox(
    title = "🚀 إزاي تجيب Gemini API Key مجاناً",
    steps = listOf(
        "افتح aistudio.google.com ↗\nوسجل دخول بـ Google Account بتاعك",
        "اضغط على زرار \"Get API key\" في الشمال فوق",
        "اضغط \"Create API key\" ← اختار أي project (أو اعمل جديد)",
        "انسخ الـ API Key اللي ظهرلك\n⚠️ مش هيتبانلك تاني — انسخه دلوقتي!",
        "الصقه في الحقل اللي تحت وحفظ ✅",
    ),
    linkUrl = "https://aistudio.google.com",
    limit = "✅ مجاني تماماً • 15 طلب/دقيقة • 1,500 طلب/يوم • بدون كريدت كارد",
    limitColor = AppColors.Green,
)

@Composable
private fun OpenAiInstructions() = InstructionBox(
    title = "🤖 إزاي تجيب OpenAI API Key",
    steps = listOf(
        "افتح platform.openai.com/api-keys ↗\nوسجل أكونت جديد",
        "اشحن رصيد من Billing (محتاج كريدت كارد)",
        "اضغط \"Create new secret key\" وانسخه",
        "الصقه في الحقل اللي تحت وحفظ ✅",
    ),
    linkUrl = "https://platform.openai.com/api-keys",
    limit = "💳 الافتراضي gpt-4o-mini — أرخص نموذج بيقرأ الصور",
    limitColor = AppColors.Blue,
)

/** Figma "InstrBox" (web .instr-box). First step is a tappable link when [linkUrl] is set. */
@Composable
private fun InstructionBox(title: String, steps: List<String>, limit: String, limitColor: Color, linkUrl: String? = null) {
    val uriHandler = LocalUriHandler.current
    val shape = RoundedCornerShape(14.dp)
    Column(
        Modifier.fillMaxWidth().clip(shape).background(AppColors.Bg3).border(BorderStroke(1.dp, AppColors.Border), shape).padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(9.dp),
    ) {
        Text(title, style = MaterialTheme.typography.labelLarge.copy(color = AppColors.Text))
        steps.forEachIndexed { i, text ->
            val isLink = i == 0 && linkUrl != null
            Row(
                modifier = Modifier
                    .then(if (isLink) Modifier.clip(RoundedCornerShape(8.dp)).clickable { uriHandler.openUri(linkUrl!!) } else Modifier)
                    .then(if (isLink) Modifier.background(AppColors.Gold.copy(alpha = 0.06f)).padding(4.dp) else Modifier),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.Top,
            ) {
                Box(Modifier.size(22.dp).clip(CircleShape).background(AppColors.GoldGradient), contentAlignment = Alignment.Center) {
                    Text("${i + 1}", style = MaterialTheme.typography.labelLarge.copy(fontSize = 11.sp, color = AppColors.Bg))
                }
                Text(
                    text,
                    style = MaterialTheme.typography.bodySmall.copy(
                        color = if (isLink) AppColors.Gold else AppColors.Text,
                        lineHeight = 20.sp,
                    ),
                    modifier = Modifier.weight(1f),
                )
            }
        }
        Text(
            limit,
            style = MaterialTheme.typography.labelMedium.copy(color = limitColor),
            modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(9.dp)).background(limitColor.copy(alpha = 0.06f))
                .border(BorderStroke(1.dp, limitColor.copy(alpha = 0.2f)), RoundedCornerShape(9.dp)).padding(horizontal = 10.dp, vertical = 8.dp),
        )
    }
}

@Preview
@Composable
private fun SettingsGeminiPreview() {
    AppTheme { SettingsContent(SettingsUiState(form = AppSettings(geminiKey = "AIzaSyExampleKey123")), {}) }
}

@Preview
@Composable
private fun SettingsOpenAiPreview() {
    AppTheme { SettingsContent(SettingsUiState(form = AppSettings(provider = AiProvider.OpenAi)), {}) }
}
