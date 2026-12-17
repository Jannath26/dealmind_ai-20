# DealMind AI — Autonomous Deal Intelligence & Revenue Memory Agent

**From Every Conversation to a Winning Deal.**

DealMind AI is an Android (Kotlin + Jetpack Compose) enterprise sales intelligence application built for the **"AI Agents That Learn Using Hindsight"** hackathon. It demonstrates how persistent, evolving deal memory transforms AI from a stateless assistant into a context-aware revenue agent that remembers stakeholder concerns, tracks proof across weeks of interactions, and collaborates across specialized agents to close enterprise deals.

---

## 1. The Enterprise Sales Problem

Enterprise sales cycles span weeks of discovery calls, technical deep dives, security reviews, pricing negotiations, and Slack/email check-ins. Critical signals get buried:
- Individual stakeholder objections and buying-committee sentiment shifts
- Competitor disqualifications (e.g., why a security veto defeated a competitor discount)
- Pricing structures that unlocked procurement vs. structures that stalled deals
- Security/compliance gates (SOC 2 Type II, HIPAA, RBAC auditability)

**Stateless AI forgets** prior calls and gives generic sales advice. **DealMind AI remembers, consolidates evidence, evolves mental models, and cites proof.**

---

## 2. How Hindsight Memory Works in DealMind AI

DealMind AI implements Hindsight's biomimetic memory lifecycle across isolated per-deal memory banks:

1. **Retain (`POST /v1/default/banks/{bank_id}/memories`)**: Stores call transcripts, Slack notes, email threads, and meeting summaries with participants, timestamps, source metadata, and SHA-256 deduplication so retries never create duplicate memories.
2. **World & Experience Fact Extraction**: Separates objective **World Facts** (requirements, pricing constraints, competitor mentions, timelines) from **Experience Facts** (what rep tactics succeeded or failed and why).
3. **Entity & Relationship Graph**: Maps stakeholders, roles, competitors, compliance gates, and priorities into an inspectable graph and chronological timeline.
4. **Observations & Proof Counters (`GET /v1/default/banks/{bank_id}/observations`)**: Consolidates recurring evidence into standing buyer beliefs with live `[Proof: N]` counters and expandable source quotes—evolving beliefs when new calls arrive rather than overwriting history.
5. **Recall & Reflect (`POST .../memories/recall`, `POST .../reflect`)**: Retrieves isolated deal memories using semantic, temporal, and entity context and updates four living **Mental Models**:
   - *Stakeholder Map & Sentiment*
   - *Top Objections & Winning Counters*
   - *Competitor Vulnerabilities*
   - *Deal Risk & Momentum*
6. **Bank Disposition Controls**: Interactive **1–5 sliders** for **Skepticism**, **Literalism**, and **Empathy** adjust proof thresholds, quote adherence, and stakeholder risk framing during reflection and recall.

---

## 3. Execution Modes: Local Zero-Key Engine vs. Live Hindsight

DealMind AI works immediately with **zero external credentials** and supports switching engines at any time in **Settings**:

- **Instant Local Demo Engine (Default)**: Backed by **Room (SQLite + KSP)** and `LocalHindsightEngine`, persisting deals, transcripts, facts, entity relationships, proof counts, mental models, battlecards, and activity logs across app restarts.
- **Hindsight Cloud (`https://api.hindsight.ai`)**: Implemented via `RemoteHindsightClient` (OkHttp) using `POST /v1/default/banks/{bank_id}/memories`, `POST /v1/default/banks/{bank_id}/memories/recall`, `POST /v1/default/banks/{bank_id}/reflect`, and `GET /v1/default/banks/{bank_id}/observations`.
- **Self-Hosted Hindsight (e.g., `http://localhost:8888`)**: Uses the exact same `HindsightAdapter` contract; cleartext HTTP is restricted strictly to loopback/emulator-local hosts (`localhost`, `127.0.0.1`, `10.0.2.2`) via `network_security_config.xml`.
- **Session-Only Credential Handling**: User-entered Hindsight Bearer tokens are held strictly in process RAM (`SessionSettingsStore`), never written to disk, cleared with one tap via **Clear Session Keys**, and excluded from all JSON/Markdown exports. If remote sync fails, local Room retention is preserved without silent cloud spoofing.
- **AI Reasoning Status**: Because Firebase AI Logic was not enabled in this project, AI synthesis runs through `AiReasoningEngine` (`LocalDealMindReasoningEngine`), dynamically grounded in the active deal's Hindsight memories and honestly badged in the UI as **Local Demo Reasoning**.

---

## 4. Band AI-Inspired Multi-Agent Collaboration Room

The **Agent Collaboration** workspace orchestrates a sequential 3-agent pipeline with visible handoffs, context badges, and evidence citations:

1. **Deal Scout**: Scans the active deal's isolated memory bank, surfaces temporal changes, stakeholder priorities, and open information gaps.
2. **Objection Strategist**: Evaluates pricing, security, and competitor objections against historical winning and failed tactics under the active Bank Disposition.
3. **Closer Brief**: Synthesizes both upstream handoffs into a persistent **12-section Pre-Call Battlecard** and a personalized **Follow-Up Email**, exportable as **Markdown**.

---

## 5. 60-Second Demo Guide & Acme Corp 5-Call Story

The app launches directly into **Acme Corp — Enterprise Data Platform ($180,000 ARR, Negotiation / Closing)** alongside two additional isolated deal banks (**Vanguard Logistics — $95,000 ARR** and **FinPulse Health — $240,000 ARR**):

- **Calls #1–#4 (Preloaded)**:
  - *Call #1 (3w ago)*: Sarah Jenkins (VP Eng) flags Snowflake ETL bottlenecks and Q3 zero-downtime migration needs.
  - *Call #2 (2w ago)*: Marcus Vance (CISO) demands SOC 2 Type II, HIPAA, and granular RBAC auditability; benchmarks vs. Databricks.
  - *Call #3 (1w ago)*: Elena Rostova (CFO) rejects $180K annual upfront billing but responds positively to phased quarterly milestones.
  - *Call #4 (2d ago)*: Sarah reports competitor DataFlow offered a 20% discount, but Marcus disqualified DataFlow due to weak RBAC audit logs (`Proof: 2`).
- **60-Second Judge Flow**:
  1. In **Command Center**, compare **Without Hindsight Memory (Stateless AI)** vs. **With Hindsight Memory (DealMind AI)** on *"How should I handle pricing and security objections on tomorrow's closing call with Acme Corp?"*
  2. Open **Memory Explorer** to inspect Consolidated Observations (`Proof: 2`), Mental Models, the Entity Relationship Canvas, and Disposition sliders.
  3. Open **Ingest & Retain**, tap **Load Sample Call #5**, and tap **Retain & Learn** to watch the 6-step pipeline evolve Marcus's RBAC observation from **`Proof: 2` → `Proof: 3`** (adding mandatory SIEM-ready exportable audit logs) and refresh all 4 mental models.
  4. Tap **Pre-Call #5 Battlecard Prep** (or open **Agent Collaboration**) to watch **Deal Scout → Objection Strategist → Closer Brief** generate and save the final Call #5 Battlecard & follow-up email.
  5. Export Battlecard **Markdown** or Deal Memory Bank **JSON** (credential-free), and use **Reset Demo Data** in Settings between pitches.

---

## 6. Architecture & Verification Status

### Project Structure
```text
app/src/main/java/com/example/
├── MainActivity.kt
├── domain/model/Models.kt               # Deals, Stakeholders, Facts, Observations, Mental Models, Battlecards
├── data/
│   ├── local/db/                        # Room Entities, DAO, Database, Mappers
│   ├── seed/SeedDataGenerator.kt        # 3 isolated enterprise deals + Sample Call #5
│   ├── preferences/SessionSettingsStore.kt # DataStore prefs + RAM-only session token
│   ├── hindsight/                       # HindsightAdapter, RemoteHindsightClient, LocalHindsightEngine
│   ├── ai/AiReasoningEngine.kt          # Stateless vs. Memory comparison & 3-agent orchestration
│   ├── export/ExportService.kt          # XSS-safe Markdown & credential-free JSON export
│   └── repository/DealMindRepository.kt
└── ui/
    ├── DealMindViewModel.kt             # MVVM StateFlow orchestration
    ├── DealMindApp.kt                   # Adaptive NavigationRail / NavigationBar shell
    ├── theme/                           # Linear/Stripe-inspired colors + bundled Google Fonts
    ├── components/                      # TopBar, Settings & 60s Demo Guide dialogs, ShareUtils
    └── screens/                         # CommandCenter, DealPipeline, IngestRetain, MemoryExplorer,
                                         # AgentCollaboration, Battlecards, ActivityHistory
```

### Build & Test Verification
- **Android Build**: `compile_applet` passes cleanly.
- **Automated Unit & Robolectric Tests** (`12/12` passing via `./gradlew :app:testDebugUnitTest`):
  - `DealMindEngineRobolectricTest` (7 tests): 3-deal seeding, Acme 4-call history, Sample Call #5 consolidation (`Proof: 2 -> 3`) and duplicate protection, strict cross-deal bank isolation, Stateless vs. Memory comparison, 3-agent Battlecard + Markdown + credential-free JSON export, disposition reflection, demo reset, and honest remote credential error handling.
  - `DealMindUiRobolectricTest` (3 tests): Command Center rendering, Settings dialog & Test Connection UI, and Ingest Sample Call #5 navigation flow.
  - `ExampleRobolectricTest` & `ExampleUnitTest` (2 tests): App resource & baseline JVM checks.
