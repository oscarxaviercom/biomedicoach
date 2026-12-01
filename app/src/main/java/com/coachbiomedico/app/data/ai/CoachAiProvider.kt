package com.coachbiomedico.app.data.ai

import com.coachbiomedico.app.domain.model.AiConfig
import com.coachbiomedico.app.domain.model.ChatMessage
import kotlinx.coroutines.flow.Flow

sealed interface AiStreamEvent {
    data class Delta(val text: String) : AiStreamEvent
    data object Done : AiStreamEvent
    data class Error(val message: String) : AiStreamEvent
}

interface CoachAiProvider {
    suspend fun testConnection(config: AiConfig): Result<String>

    suspend fun listModels(config: AiConfig): Result<List<String>>

    suspend fun analyzeImage(
        config: AiConfig,
        prompt: String,
        imageBase64: String,
        mimeType: String = "image/jpeg"
    ): Result<String>

    fun streamChat(
        config: AiConfig,
        systemPrompt: String,
        history: List<ChatMessage>
    ): Flow<AiStreamEvent>
}
