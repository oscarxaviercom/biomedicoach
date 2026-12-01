package com.coachbiomedico.app.domain.usecase

import com.coachbiomedico.app.domain.model.MedicalHistoryStatus
import com.coachbiomedico.app.domain.model.MedicalHistoryType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ChatSaveProposalParserTest {

    @Test
    fun `parses multiple coach_save blocks and strips all of them from visible text`() {
        val raw = """
            Entendido, tendré en cuenta ambas molestias.

            ```coach_save
            {"target":"HISTORY","type":"SURGERY","title":"Operación de sinusitis","dateLabel":"Enero 2026","status":"RESOLVED","impactNotes":"Posible fatiga previa"}
            ```

            ```coach_save
            {"target":"SYMPTOM","zoneOrTitle":"Muñeca derecha","intensity":5,"possibleTrigger":"Bolos","notes":"Molestia recurrente"}
            ```
        """.trimIndent()

        val parsed = ChatSaveProposalParser.parse(raw)

        assertEquals("Entendido, tendré en cuenta ambas molestias.", parsed.visibleText)
        assertEquals(2, parsed.proposals.size)
        assertTrue(parsed.proposals[0] is ChatSaveProposal.History)
        assertTrue(parsed.proposals[1] is ChatSaveProposal.Symptom)
        val h = parsed.proposals[0] as ChatSaveProposal.History
        assertEquals(MedicalHistoryType.SURGERY, h.type)
        assertEquals("Operación de sinusitis", h.title)
        assertEquals(MedicalHistoryStatus.RESOLVED, h.status)
    }
}
