package com.billsplitter.app.feature.settings.domain.model

enum class AiProvider { Gemini, OpenAi }

data class AppSettings(
    val provider: AiProvider = AiProvider.Gemini,
    val geminiKey: String = "",
    val openAiKey: String = "",
    val geminiModel: String = DEFAULT_GEMINI_MODEL,
    val openAiModel: String = DEFAULT_OPENAI_MODEL,
    /** Apple 5.1.2(i) / Play: explicit consent before sending receipt photos to a third-party AI. */
    val aiConsentGiven: Boolean = false,
) {
    val activeKey: String get() = if (provider == AiProvider.Gemini) geminiKey else openAiKey
    val activeModel: String get() = if (provider == AiProvider.Gemini) geminiModel else openAiModel
    val hasKey: Boolean get() = activeKey.isNotBlank()

    companion object {
        // Google retires Gemini models regularly. Users can override in Settings; bump this default per release.
        const val DEFAULT_GEMINI_MODEL = "gemini-2.5-flash"
        const val DEFAULT_OPENAI_MODEL = "gpt-4o-mini"
    }
}
