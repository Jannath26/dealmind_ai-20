package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.ai.LocalDealMindReasoningEngine
import com.example.data.export.ExportService
import com.example.data.hindsight.LocalHindsightEngine
import com.example.data.hindsight.RemoteHindsightClient
import com.example.data.local.db.DealMindDatabase
import com.example.data.preferences.SessionSettingsStore
import com.example.data.repository.DealMindRepository
import com.example.data.seed.SeedDataGenerator
import com.example.domain.model.ConnectionStatus
import com.example.domain.model.EngineType
import com.example.domain.model.SourceType
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class DealMindEngineRobolectricTest {

    private lateinit var context: Context
    private lateinit var db: DealMindDatabase
    private lateinit var settingsStore: SessionSettingsStore
    private lateinit var repo: DealMindRepository

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        db = Room.inMemoryDatabaseBuilder(context, DealMindDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        settingsStore = SessionSettingsStore(context)
        repo = DealMindRepository(
            dao = db.dealMindDao(),
            localEngine = LocalHindsightEngine(db.dealMindDao()),
            remoteClient = RemoteHindsightClient(),
            settingsStore = settingsStore,
            aiEngine = LocalDealMindReasoningEngine()
        )
        runBlocking {
            repo.ensureSeeded()
        }
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun `seed initializes three enterprise deals and acme has four historical calls`() = runBlocking {
        val deals = repo.dealsFlow.first()
        assertEquals(3, deals.size)
        val acme = deals.first { it.id == SeedDataGenerator.ACME_DEAL_ID }
        assertEquals(180_000, acme.arrUsd)

        val acmeMemories = repo.observeMemories(SeedDataGenerator.ACME_DEAL_ID).first()
        assertEquals(4, acmeMemories.size)

        val obs = repo.observeObservations(SeedDataGenerator.ACME_DEAL_ID).first()
        val rbacObs = obs.first { it.topicKey == "marcus_rbac_auditability" }
        assertEquals(2, rbacObs.proofCount)
    }

    @Test
    fun `ingesting sample call 5 consolidates observations increments proof count and blocks duplicates`() = runBlocking {
        val result = repo.ingestTranscript(
            dealId = SeedDataGenerator.ACME_DEAL_ID,
            title = SeedDataGenerator.SAMPLE_CALL_5_TITLE,
            sourceType = SourceType.CALL_TRANSCRIPT,
            interactionDateLabel = SeedDataGenerator.SAMPLE_CALL_5_DATE,
            participantsCsv = SeedDataGenerator.SAMPLE_CALL_5_PARTICIPANTS,
            transcript = SeedDataGenerator.SAMPLE_CALL_5_TRANSCRIPT
        )
        assertFalse(result.wasDuplicate)
        assertEquals(6, result.steps.size)

        val acmeMemories = repo.observeMemories(SeedDataGenerator.ACME_DEAL_ID).first()
        assertEquals(5, acmeMemories.size)

        val obsAfter = repo.observeObservations(SeedDataGenerator.ACME_DEAL_ID).first()
        val rbacObs = obsAfter.first { it.topicKey == "marcus_rbac_auditability" }
        assertEquals(3, rbacObs.proofCount)
        assertTrue(rbacObs.belief.contains("exportable RBAC audit logs", ignoreCase = true))

        // Retrying exact same transcript must deduplicate safely
        val dupResult = repo.ingestTranscript(
            dealId = SeedDataGenerator.ACME_DEAL_ID,
            title = SeedDataGenerator.SAMPLE_CALL_5_TITLE,
            sourceType = SourceType.CALL_TRANSCRIPT,
            interactionDateLabel = SeedDataGenerator.SAMPLE_CALL_5_DATE,
            participantsCsv = SeedDataGenerator.SAMPLE_CALL_5_PARTICIPANTS,
            transcript = SeedDataGenerator.SAMPLE_CALL_5_TRANSCRIPT
        )
        assertTrue(dupResult.wasDuplicate)
        assertEquals(5, repo.observeMemories(SeedDataGenerator.ACME_DEAL_ID).first().size)
    }

    @Test
    fun `memory banks remain strictly isolated across deals`() = runBlocking {
        val vanguardComparison = repo.runBeforeAfterComparison(
            dealId = SeedDataGenerator.VANGUARD_DEAL_ID,
            question = "What are the pricing and integration constraints?"
        )
        assertFalse(vanguardComparison.memoryAnswer.contains("DataFlow", ignoreCase = true))
        assertFalse(vanguardComparison.memoryAnswer.contains("Marcus Vance", ignoreCase = true))
        assertTrue(vanguardComparison.dealName.contains("Vanguard Logistics"))
    }

    @Test
    fun `before vs after comparison differentiates stateless vs memory backed answers`() = runBlocking {
        val res = repo.runBeforeAfterComparison(
            dealId = SeedDataGenerator.ACME_DEAL_ID,
            question = "How should I handle pricing and security objections on tomorrow's closing call with Acme Corp?"
        )
        assertTrue(res.statelessAnswer.contains("Generic AI Response"))
        assertTrue(res.memoryAnswer.contains("Marcus", ignoreCase = true))
        assertTrue(res.memoryAnswer.contains("Elena", ignoreCase = true))
        assertTrue(res.citedObservations.isNotEmpty())
    }

    @Test
    fun `multi agent collaboration produces battlecard markdown and credential free json export`() = runBlocking {
        repo.saveSettings(
            engineType = EngineType.LOCAL_DEMO,
            apiUrl = "https://api.hindsight.ai",
            bankIdOverride = "",
            token = "secret-demo-token-xyz",
            darkMode = false
        )

        val focus = "Pre-Call #5 battlecard prep"
        val (recall, scout) = repo.runDealScout(SeedDataGenerator.ACME_DEAL_ID, focus)
        val strategist = repo.runObjectionStrategist(SeedDataGenerator.ACME_DEAL_ID, recall, scout)
        val (closer, battlecard) = repo.runCloserBriefAndSave(
            dealId = SeedDataGenerator.ACME_DEAL_ID,
            focusPrompt = focus,
            targetStakeholder = "Marcus Vance",
            recall = recall,
            scoutOutput = scout,
            strategistOutput = strategist
        )

        assertEquals("Completed", closer.status)
        assertTrue(battlecard.evidenceReferences.isNotEmpty())
        val md = ExportService.formatBattlecardMarkdown(battlecard)
        assertTrue(md.contains("## 1. Deal Overview"))
        assertTrue(md.contains("## 12. Evidence & Confidence References"))

        val json = repo.exportDealMemoryJson(SeedDataGenerator.ACME_DEAL_ID)
        assertTrue(json.contains("Acme Corp"))
        assertFalse(json.contains("secret-demo-token-xyz"))
    }

    @Test
    fun `disposition update and demo reset behave reliably`() = runBlocking {
        val updatedModels = repo.updateBankDisposition(SeedDataGenerator.ACME_DEAL_ID, skepticism = 5, literalism = 4, empathy = 2)
        assertEquals(4, updatedModels.size)
        assertTrue(updatedModels.any { it.dispositionNote.contains("Skepticism=5") || it.summary.contains("Skepticism 5/5") })

        repo.resetDemoData()
        val acmeMemories = repo.observeMemories(SeedDataGenerator.ACME_DEAL_ID).first()
        assertEquals(4, acmeMemories.size)
    }

    @Test
    fun `remote hindsight connection test reports unavailable credentials honestly`() = runBlocking {
        val res = repo.testConnection(
            engineType = EngineType.HINDSIGHT_CLOUD,
            apiUrl = "https://api.hindsight.ai",
            bankId = "acme-corp-enterprise",
            token = ""
        )
        assertFalse(res.success)
        assertEquals(ConnectionStatus.DISCONNECTED, res.status)
    }
}
