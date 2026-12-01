package com.coachbiomedico.app.domain.usecase

import com.coachbiomedico.app.domain.model.MedicalHistoryStatus
import com.coachbiomedico.app.domain.model.MedicalHistoryType
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.util.UUID

sealed interface ChatSaveProposal {
    val key: String

    data class History(
        override val key: String = UUID.randomUUID().toString(),
        val type: MedicalHistoryType,
        val title: String,
        val dateLabel: String,
        val status: MedicalHistoryStatus,
        val impactNotes: String
    ) : ChatSaveProposal

    data class Symptom(
        override val key: String = UUID.randomUUID().toString(),
        val zoneOrTitle: String,
        val intensity: Int,
        val possibleTrigger: String,
        val notes: String
    ) : ChatSaveProposal
}

data class ParsedChatReply(
    val visibleText: String,
    val proposals: List<ChatSaveProposal>
)

@Serializable
private data class RawCoachSaveDto(
    val target: String = "HISTORY",
    val type: String? = null,
    val title: String? = null,
    val dateLabel: String? = null,
    val status: String? = null,
    val impactNotes: String? = null,
    val zoneOrTitle: String? = null,
    val intensity: Int? = null,
    val possibleTrigger: String? = null,
    val notes: String? = null
)

object ChatSaveProposalParser {
    private val blockRegex = Regex("```coach_save\\s*([\\s\\S]*?)```", RegexOption.IGNORE_CASE)
    private val json = Json { ignoreUnknownKeys = true; isLenient = true }

    fun parse(rawReply: String): ParsedChatReply {
        val matches = blockRegex.findAll(rawReply).toList()
        if (matches.isEmpty()) return ParsedChatReply(rawReply.trim(), emptyList())

        var visible = rawReply
        val proposals = mutableListOf<ChatSaveProposal>()

        for (match in matches) {
            visible = visible.replace(match.value, "")
            val jsonBody = match.groupValues[1].trim()
            val dto = runCatching { json.decodeFromString<RawCoachSaveDto>(jsonBody) }.getOrNull() ?: continue

            val proposal = if (dto.target.equals("SYMPTOM", ignoreCase = true)) {
                val zone = dto.zoneOrTitle?.trim().orEmpty()
                if (zone.isEmpty()) null else ChatSaveProposal.Symptom(
                    zoneOrTitle = zone,
                    intensity = (dto.intensity ?: 5).coerceIn(1, 10),
                    possibleTrigger = dto.possibleTrigger?.trim().orEmpty(),
                    notes = dto.notes?.trim().orEmpty()
                )
            } else {
                val title = dto.title?.trim().orEmpty()
                if (title.isEmpty()) null else ChatSaveProposal.History(
                    type = dto.type?.let { runCatching { MedicalHistoryType.valueOf(it.uppercase()) }.getOrNull() }
                        ?: MedicalHistoryType.OTHER,
                    title = title,
                    dateLabel = dto.dateLabel?.trim().orEmpty(),
                    status = dto.status?.let { runCatching { MedicalHistoryStatus.valueOf(it.uppercase()) }.getOrNull() }
                        ?: MedicalHistoryStatus.RESOLVED,
                    impactNotes = dto.impactNotes?.trim().orEmpty()
                )
            }
            if (proposal != null) proposals.add(proposal)
        }

        return ParsedChatReply(visibleText = visible.trim(), proposals = proposals)
    }
}
