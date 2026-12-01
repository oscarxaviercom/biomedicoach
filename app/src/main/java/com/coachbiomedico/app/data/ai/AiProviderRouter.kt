package com.coachbiomedico.app.data.ai

import com.coachbiomedico.app.domain.model.AiConfig
import com.coachbiomedico.app.domain.model.AiProviderType
import com.coachbiomedico.app.domain.model.ChatMessage
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class AiProviderRouter @Inject constructor(
    private val geminiAiProvider: GeminiAiProvider,
    private val openAiCompatibleProvider: OpenAiCompatibleProvider,
    private val anthropicAiProvider: AnthropicAiProvider
) : CoachAiProvider {

    private fun select(provider: AiProviderType): CoachAiProvider = when (provider) {
        AiProviderType.GEMINI -> geminiAiProvider
        AiProviderType.ANTHROPIC -> anthropicAiProvider
        AiProviderType.OPENAI, AiProviderType.OPENAI_COMPATIBLE -> openAiCompatibleProvider
    }

    override suspend fun testConnection(config: AiConfig): Result<String> {
        return select(config.provider).testConnection(config)
    }

    override suspend fun listModels(config: AiConfig): Result<List<String>> {
        return select(config.provider).listModels(config)
    }

    override suspend fun analyzeImage(
        config: AiConfig,
        prompt: String,
        imageBase64: String,
        mimeType: String
    ): Result<String> {
        return select(config.provider).analyzeImage(config, prompt, imageBase64, mimeType)
    }

    override fun streamChat(
        config: AiConfig,
        systemPrompt: String,
        history: List<ChatMessage>
    ): Flow<AiStreamEvent> {
        return select(config.provider).streamChat(config, systemPrompt, history)
    }
}
