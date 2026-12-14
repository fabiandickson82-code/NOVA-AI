# NOVA AI — Android Cosmic Aurora Workspace

NOVA AI is a native Android intelligent workspace built with **Kotlin**, **Jetpack Compose**, **Material Design 3**, **Firebase Authentication (Google Sign-In)**, **Cloud Firestore**, and **Firebase AI Logic (Gemini + App Check)**.

## Cosmic Aurora Visual Identity
- **Color Palette**: Deep Space Navy (`#091426`), Nebula Navy (`#142746`), Electric Cyan (`#19C9E8`), Cosmic Violet (`#875BFA`), Aurora Mint (`#48DDB5`), Stellar White (`#EAF1FA`).
- **Typography**: Bundled `Space Grotesk`, `DM Sans`, and `JetBrains Mono`.
- **Editorial Photography**: Real astronomical and wildlife photography (Honey Badger, Saturn, Milky Way Galaxy, and Tanzanite) integrated as curated editorial banners and discovery cards with attribution.

## Core Workspace Studios
1. **Overview Dashboard**: Welcome briefing, quick launch prompt bar, Saturn editorial hero card, tool grid, 4-subject Universe discovery gallery, and recent conversations.
2. **AI Chat**: Multi-turn persistent conversations in Firestore, streaming Gemini responses (`gemini-4-hydrogen` with automatic `gemini-3.5-flash-lite` failover), Memory context injection, voice input (`RecognizerIntent`), and read-aloud (`TextToSpeech`).
3. **Workbench**: Unified tool hub with live workspace telemetry.
4. **Documents**: Zero-permission `OpenDocument` upload (`.txt`, `.md`, `.csv`, `.json`, `.pdf`, `.docx`, `.xlsx`, up to 1 MiB), summarization, single-doc Q&A, and cross-document Q&A (up to 10 files).
5. **Code Studio**: Cloud-persisted code editor (`JetBrains Mono`), static syntax & indentation verification, and AI `Explain`, `Review`, and `Fix`.
6. **Research**: Live web research (Wikipedia API or custom HTTPS SearXNG endpoint) with external links and Gemini cited synthesis.
7. **Image Studio**: Runtime image generation (`gemini-nano-banana-2.1`) across `1:1`, `16:9`, `4:3`, and `9:16` aspect ratios with generation history.
8. **Memory**: Full CRUD, category filters, keyword search, tags, and priority pinning injected into AI Chat.
9. **Settings**: Google account management, DataStore preferences (English `en-US` / Kiswahili `sw-TZ` voice locale, memory toggle, custom SearXNG URL), and token usage summary.
10. **Admin Center**: Role-gated governance for workspace users, AI model registry, TZS pricing rates, subscription plans, and audit logs.
