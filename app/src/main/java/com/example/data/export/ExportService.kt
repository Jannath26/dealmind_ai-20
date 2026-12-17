package com.example.data.export

import com.example.domain.model.*
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object ExportService {

    fun sanitizePlainText(input: String): String {
        return input
            .replace(Regex("<script[^>]*>.*?</script>", setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL)), "")
            .replace(Regex("<[^>]+>"), "")
            .replace(Regex("[\\u0000-\\u0008\\u000B\\u000C\\u000E-\\u001F]"), "")
            .trim()
    }

    fun formatBattlecardMarkdown(card: Battlecard): String {
        val dateStr = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US).format(Date(card.createdAtMillis))
        val sb = StringBuilder()
        sb.appendLine("# ${sanitizePlainText(card.title)}")
        sb.appendLine()
        sb.appendLine("> Generated: $dateStr | Engine: ${sanitizePlainText(card.engineLabel)}")
        sb.appendLine("> Note: Strategic recommendations are clearly labeled and grounded strictly in verified deal evidence.")
        sb.appendLine()
        sb.appendLine("## 1. Deal Overview")
        sb.appendLine(sanitizePlainText(card.dealOverview))
        sb.appendLine()
        sb.appendLine("## 2. Stakeholder Map")
        sb.appendLine(sanitizePlainText(card.stakeholderMap))
        sb.appendLine()
        sb.appendLine("## 3. Buyer Priorities (Confirmed)")
        card.buyerPriorities.forEach { sb.appendLine("- ${sanitizePlainText(it)}") }
        sb.appendLine()
        sb.appendLine("## 4. Known Objections (Confirmed)")
        card.knownObjections.forEach { sb.appendLine("- ${sanitizePlainText(it)}") }
        sb.appendLine()
        sb.appendLine("## 5. Winning Objection Responses (Recommended)")
        card.winningResponses.forEach { sb.appendLine("- ${sanitizePlainText(it)}") }
        sb.appendLine()
        sb.appendLine("## 6. Competitor Intelligence")
        sb.appendLine(sanitizePlainText(card.competitorIntel))
        sb.appendLine()
        sb.appendLine("## 7. Pricing Strategy (Recommended)")
        sb.appendLine(sanitizePlainText(card.pricingStrategy))
        sb.appendLine()
        sb.appendLine("## 8. Recommended Call Agenda")
        card.recommendedAgenda.forEach { sb.appendLine("- ${sanitizePlainText(it)}") }
        sb.appendLine()
        sb.appendLine("## 9. Personalized Talking Points (Recommended)")
        card.talkingPoints.forEach { sb.appendLine("- ${sanitizePlainText(it)}") }
        sb.appendLine()
        sb.appendLine("## 10. Risks & Unresolved Questions")
        card.risksAndOpenQuestions.forEach { sb.appendLine("- ${sanitizePlainText(it)}") }
        sb.appendLine()
        sb.appendLine("## 11. Suggested Next Actions")
        card.nextActions.forEach { sb.appendLine("- ${sanitizePlainText(it)}") }
        sb.appendLine()
        sb.appendLine("## 12. Evidence & Confidence References")
        card.evidenceReferences.forEach { sb.appendLine("- ${sanitizePlainText(it)}") }
        sb.appendLine()
        sb.appendLine("---")
        sb.appendLine("## Draft Follow-Up Email")
        sb.appendLine("```")
        sb.appendLine(sanitizePlainText(card.followUpEmail))
        sb.appendLine("```")
        return sb.toString()
    }

    /**
     * Exports the active deal's complete isolated memory bank as readable JSON.
     * Strictly excludes API keys, tokens, or user credentials.
     */
    fun exportDealMemoryBankJson(
        deal: Deal,
        stakeholders: List<Stakeholder>,
        memories: List<InteractionMemory>,
        facts: List<ExtractedFact>,
        relationships: List<EntityRelationship>,
        observations: List<ConsolidatedObservation>,
        mentalModels: List<MentalModel>,
        disposition: BankDisposition
    ): String {
        val root = JSONObject()
        root.put("schemaVersion", "dealmind-hindsight-export-v1")
        root.put("exportedAtIso", SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US).format(Date()))
        root.put("securityNotice", "API keys and authentication tokens are strictly excluded from exports.")

        root.put("deal", JSONObject().apply {
            put("id", deal.id)
            put("bankId", deal.bankId)
            put("companyName", deal.companyName)
            put("productName", deal.productName)
            put("arrUsd", deal.arrUsd)
            put("stage", deal.stage.label)
            put("owner", deal.owner)
            put("nextActivity", deal.nextActivity)
            put("healthScore", deal.healthScore)
            put("summary", deal.summary)
        })

        root.put("bankDisposition", JSONObject().apply {
            put("skepticism", disposition.skepticism)
            put("literalism", disposition.literalism)
            put("empathy", disposition.empathy)
            put("effect", disposition.describeEffect())
        })

        root.put("stakeholders", JSONArray().apply {
            stakeholders.forEach { st ->
                put(JSONObject().apply {
                    put("name", st.name)
                    put("roleTitle", st.roleTitle)
                    put("influence", st.influence)
                    put("sentiment", st.sentiment.label)
                    put("priorities", JSONArray(st.priorities))
                    put("lastActive", st.lastActiveLabel)
                })
            }
        })

        root.put("transcriptsAndTimeline", JSONArray().apply {
            memories.forEach { m ->
                put(JSONObject().apply {
                    put("id", m.id)
                    put("title", m.title)
                    put("sourceType", m.sourceType.label)
                    put("interactionDate", m.interactionDateLabel)
                    put("participants", JSONArray(m.participants))
                    put("content", m.rawTranscript)
                })
            }
        })

        root.put("worldFacts", JSONArray().apply {
            facts.filter { it.category == FactCategory.WORLD }.forEach { f ->
                put(JSONObject().apply {
                    put("type", f.factType)
                    put("content", f.content)
                    put("evidenceQuote", f.evidenceQuote)
                    put("stakeholder", f.stakeholderName)
                    put("competitor", f.competitorName)
                })
            }
        })

        root.put("experienceFacts", JSONArray().apply {
            facts.filter { it.category == FactCategory.EXPERIENCE }.forEach { f ->
                put(JSONObject().apply {
                    put("type", f.factType)
                    put("content", f.content)
                    put("outcome", f.outcome)
                    put("evidenceQuote", f.evidenceQuote)
                    put("stakeholder", f.stakeholderName)
                })
            }
        })

        root.put("entitiesAndRelationships", JSONArray().apply {
            relationships.forEach { r ->
                put(JSONObject().apply {
                    put("source", r.sourceEntity)
                    put("sourceType", r.sourceType)
                    put("relation", r.relation)
                    put("target", r.targetEntity)
                    put("targetType", r.targetType)
                    put("confidence", r.confidence)
                })
            }
        })

        root.put("consolidatedObservations", JSONArray().apply {
            observations.forEach { o ->
                put(JSONObject().apply {
                    put("title", o.title)
                    put("belief", o.belief)
                    put("proofCount", o.proofCount)
                    put("confidence", o.confidence)
                    put("supportingEvidence", JSONArray(o.evidenceRefs))
                    put("relatedStakeholders", JSONArray(o.relatedStakeholders))
                    put("relatedCalls", JSONArray(o.relatedCalls))
                    put("lastUpdated", o.lastUpdatedLabel)
                })
            }
        })

        root.put("mentalModels", JSONArray().apply {
            mentalModels.forEach { mm ->
                put(JSONObject().apply {
                    put("type", mm.type.title)
                    put("summary", mm.summary)
                    put("keyPoints", JSONArray(mm.keyPoints))
                    put("dispositionNote", mm.dispositionNote)
                    put("lastUpdated", mm.lastUpdatedLabel)
                })
            }
        })

        return root.toString(2)
    }
}
