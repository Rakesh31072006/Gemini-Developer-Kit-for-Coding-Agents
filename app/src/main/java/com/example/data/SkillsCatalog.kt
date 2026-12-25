package com.example.data

import com.example.data.model.AgentSkill
import com.example.data.model.McpClient
import com.example.data.model.McpToolSpec
import com.example.data.model.McpTransport
import com.example.data.model.SdkSnippet
import com.example.data.model.SkillCategory
import com.example.data.model.SnippetLanguage

object SkillsCatalog {

    const val OFFICIAL_MCP_URL = "https://gemini-api-docs-mcp.dev"
    const val OFFICIAL_REPO = "google-gemini/gemini-skills"
    const val PRIMARY_INSTALL_CMD = "npx skills add google-gemini/gemini-skills --skill gemini-api-dev --global"

    val skills: List<AgentSkill> = listOf(
        AgentSkill(
            id = "gemini-api-dev",
            slug = "gemini-api-dev",
            name = "Gemini API Dev",
            summary = "Core skill equipping agents with latest Gemini models, SDK syntax, and migration rules.",
            description = "Prevents agents from emitting deprecated SDK calls or retired model IDs. Provides canonical patterns for Google GenAI SDKs, streaming, thinking levels, and Firebase AI Logic on Android.",
            category = SkillCategory.SDK,
            sourceRepo = OFFICIAL_REPO,
            supportedAgents = listOf("Antigravity", "Gemini CLI", "Claude Code", "Cursor"),
            tags = listOf("official", "sdk", "models", "streaming"),
            skillMdPreview = """
                ---
                name: gemini-api-dev
                description: Build apps with the Gemini API and current Google GenAI SDKs.
                ---
                - Default to gemini-4-hydrogen (LOW thinking) or gemini-3.5-flash-lite (MINIMAL)
                - Prefer generateContentStream() for interactive chat and structured JSON
                - Avoid deprecated models and legacy SDK package names
                - Pair primary models with transient 429/503/timeout failover
            """.trimIndent(),
            snippets = listOf(
                SdkSnippet(
                    language = SnippetLanguage.KOTLIN,
                    title = "Firebase AI Logic Streaming",
                    code = """
                        val model = Firebase.ai.generativeModel(
                            modelName = "gemini-4-hydrogen",
                            generationConfig = generationConfig {
                                thinkingConfig = thinkingConfig {
                                    thinkingLevel = ThinkingLevel.LOW
                                }
                            }
                        )
                        model.generateContentStream("Explain MCP in 3 lines.")
                            .collect { chunk -> print(chunk.text.orEmpty()) }
                    """.trimIndent()
                ),
                SdkSnippet(
                    language = SnippetLanguage.PYTHON,
                    title = "google-genai Streaming",
                    code = """
                        from google import genai

                        client = genai.Client()
                        for chunk in client.models.generate_content_stream(
                            model="gemini-4-hydrogen",
                            contents="Explain MCP in 3 lines.",
                        ):
                            print(chunk.text, end="", flush=True)
                    """.trimIndent()
                ),
                SdkSnippet(
                    language = SnippetLanguage.TYPESCRIPT,
                    title = "@google/genai Streaming",
                    code = """
                        import { GoogleGenAI } from "@google/genai";

                        const ai = new GoogleGenAI({});
                        const stream = await ai.models.generateContentStream({
                          model: "gemini-4-hydrogen",
                          contents: "Explain MCP in 3 lines.",
                        });
                        for await (const chunk of stream) {
                          process.stdout.write(chunk.text ?? "");
                        }
                    """.trimIndent()
                )
            ),
            installNote = "Recommended first install for any workspace calling Gemini models.",
            recommendedPrompt = "Show me the recommended Gemini API setup and model choices using gemini-api-dev best practices.",
            isFeatured = true
        ),
        AgentSkill(
            id = "antigravity-gemini-plugin",
            slug = "gemini-api",
            name = "Antigravity Plugin",
            summary = "Bundled Antigravity plugin uniting Gemini API skills with Live Docs MCP automatically.",
            description = "Ships ready-configured agent skills alongside native MCP server wiring to https://gemini-api-docs-mcp.dev so your agent verifies model IDs and API signatures directly from live documentation.",
            category = SkillCategory.AGENTS,
            sourceRepo = OFFICIAL_REPO,
            isAntigravityPlugin = true,
            supportedAgents = listOf("Antigravity"),
            tags = listOf("plugin", "bundled", "mcp", "live-docs"),
            skillMdPreview = """
                # Bundled Antigravity Plugin: gemini-api
                Includes:
                - Skill: gemini-api-dev (core SDK & model guardrails)
                - MCP:   https://gemini-api-docs-mcp.dev
                - Mode:  Automatic live lookup on deprecated symbol checks
            """.trimIndent(),
            snippets = listOf(
                SdkSnippet(
                    language = SnippetLanguage.KOTLIN,
                    title = "Verify MCP Server Wiring",
                    code = """
                        // Add in .antigravity/mcp.json:
                        // {
                        //   "mcpServers": {
                        //     "gemini-docs": {
                        //       "serverUrl": "https://gemini-api-docs-mcp.dev"
                        //     }
                        //   }
                        // }
                    """.trimIndent()
                ),
                SdkSnippet(
                    language = SnippetLanguage.PYTHON,
                    title = "Inspect Active Plugin",
                    code = """
                        # Check installed plugins in Antigravity CLI
                        agy plugin list
                        agy mcp list
                    """.trimIndent()
                ),
                SdkSnippet(
                    language = SnippetLanguage.TYPESCRIPT,
                    title = "MCP Server Manifest",
                    code = """
                        {
                          "mcpServers": {
                            "gemini-docs": {
                              "url": "https://gemini-api-docs-mcp.dev",
                              "transport": "http"
                            }
                          }
                        }
                    """.trimIndent()
                )
            ),
            installNote = "Already bundled in Antigravity; use the CLI command to ensure the latest revision.",
            recommendedPrompt = "How do I verify that the bundled Antigravity Gemini plugin and Live Docs MCP server are active?",
            isFeatured = true
        ),
        AgentSkill(
            id = "gemini-docs-mcp",
            slug = "gemini-docs-mcp",
            name = "Live Docs MCP",
            summary = "Native Model Context Protocol bridge to query up-to-date Gemini API docs in real time.",
            description = "Hooks your coding agent straight into https://gemini-api-docs-mcp.dev over Streamable HTTP or SSE. Agents pull fresh signatures, parameter defaults, and model capabilities mid-generation.",
            category = SkillCategory.TOOLING,
            sourceRepo = OFFICIAL_REPO,
            supportedAgents = listOf("Antigravity", "Cursor", "Claude Code", "Gemini CLI", "VS Code"),
            tags = listOf("mcp", "live-docs", "http", "sse"),
            skillMdPreview = """
                ---
                name: gemini-docs-mcp
                endpoint: https://gemini-api-docs-mcp.dev
                ---
                Always query the Live Docs MCP server before writing:
                1. Model identifiers & release stages
                2. ThinkingConfig defaults per model
                3. ResponseSchema / structured JSON fields
                4. Live API session parameters
            """.trimIndent(),
            snippets = listOf(
                SdkSnippet(
                    language = SnippetLanguage.TYPESCRIPT,
                    title = "Cursor / VS Code Config",
                    code = """
                        {
                          "mcpServers": {
                            "gemini-api-docs": {
                              "url": "https://gemini-api-docs-mcp.dev"
                            }
                          }
                        }
                    """.trimIndent()
                ),
                SdkSnippet(
                    language = SnippetLanguage.PYTHON,
                    title = "Claude Code CLI Add",
                    code = """
                        claude mcp add --transport http gemini-api-docs \\
                          https://gemini-api-docs-mcp.dev
                    """.trimIndent()
                ),
                SdkSnippet(
                    language = SnippetLanguage.KOTLIN,
                    title = "OkHttp Endpoint Probe",
                    code = """
                        val req = Request.Builder()
                            .url("https://gemini-api-docs-mcp.dev")
                            .head()
                            .build()
                        val res = okHttpClient.newCall(req).execute()
                        println("Status: ${'$'}{res.code}")
                    """.trimIndent()
                )
            ),
            installNote = "Pairs cleanly with gemini-api-dev for zero-hallucination code generation.",
            recommendedPrompt = "Explain the best way to configure https://gemini-api-docs-mcp.dev across Cursor, Claude Code, and Gemini CLI.",
            isFeatured = true
        ),
        AgentSkill(
            id = "gemini-structured-output",
            slug = "gemini-structured-output",
            name = "Structured JSON",
            summary = "Strict responseSchema patterns for type-safe JSON lists, forms, and agent tool payloads.",
            description = "Teaches coding agents to construct valid Schema.obj(...) / JSON Schema definitions, budget maxOutputTokens alongside thinking tokens, and stream raw JSON directly without regex fence stripping.",
            category = SkillCategory.SDK,
            sourceRepo = OFFICIAL_REPO,
            supportedAgents = listOf("Antigravity", "Gemini CLI", "Claude Code", "Cursor"),
            tags = listOf("json", "schema", "typed", "parsing"),
            skillMdPreview = """
                ---
                name: gemini-structured-output
                description: Enforce strict typed JSON outputs using responseSchema.
                ---
                - Use Schema.obj(...) in Kotlin (never Schema.object)
                - Set responseMimeType = "application/json"
                - Budget maxOutputTokens >= 4096 (shared with thinking tokens)
                - Parse accumulated stream directly without markdown fence regex
            """.trimIndent(),
            snippets = listOf(
                SdkSnippet(
                    language = SnippetLanguage.KOTLIN,
                    title = "Schema.obj Definition",
                    code = """
                        val taskSchema = Schema.obj(
                            properties = mapOf(
                                "title" to Schema.string("Short task title"),
                                "priority" to Schema.enumeration(
                                    listOf("low", "medium", "high")
                                )
                            )
                        )
                        val config = generationConfig {
                            responseMimeType = "application/json"
                            responseSchema = taskSchema
                            maxOutputTokens = 4096
                            thinkingConfig = thinkingConfig {
                                thinkingLevel = ThinkingLevel.LOW
                            }
                        }
                    """.trimIndent()
                ),
                SdkSnippet(
                    language = SnippetLanguage.PYTHON,
                    title = "Pydantic Structured Output",
                    code = """
                        from pydantic import BaseModel
                        from google import genai

                        class Task(BaseModel):
                            title: str
                            priority: str

                        client = genai.Client()
                        resp = client.models.generate_content(
                            model="gemini-4-hydrogen",
                            contents="Extract: Ship MCP docs by Friday (high)",
                            config={
                                "response_mime_type": "application/json",
                                "response_schema": Task,
                            },
                        )
                        print(resp.text)
                    """.trimIndent()
                ),
                SdkSnippet(
                    language = SnippetLanguage.TYPESCRIPT,
                    title = "TypeScript JSON Schema",
                    code = """
                        const resp = await ai.models.generateContent({
                          model: "gemini-4-hydrogen",
                          contents: "List 3 MCP tools as JSON.",
                          config: {
                            responseMimeType: "application/json",
                            responseJsonSchema: {
                              type: "array",
                              items: { type: "string" }
                            }
                          }
                        });
                        console.log(JSON.parse(resp.text ?? "[]"));
                    """.trimIndent()
                )
            ),
            installNote = "Ideal for agents generating data parsers, API adapters, or UI extraction pipelines.",
            recommendedPrompt = "Give me a Kotlin Firebase AI Logic example using Schema.obj and streaming JSON output."
        ),
        AgentSkill(
            id = "gemini-multimodal-vision",
            slug = "gemini-multimodal-vision",
            name = "Multimodal Vision",
            summary = "Best practices for image, PDF, audio, and video inputs with inline payload guardrails.",
            description = "Covers attaching bitmaps, documents, and audio buffers safely under payload limits, combining interleaved text + media prompts, and tuning thinking latency for vision Q&A.",
            category = SkillCategory.MULTIMODAL,
            sourceRepo = OFFICIAL_REPO,
            supportedAgents = listOf("Antigravity", "Gemini CLI", "Cursor", "VS Code"),
            tags = listOf("vision", "images", "pdf", "audio"),
            skillMdPreview = """
                ---
                name: gemini-multimodal-vision
                description: Analyze images, PDFs, audio, and video with Gemini.
                ---
                - Keep inline payloads under 20 MB to avoid HTTP 413
                - Interleave text prompts with image/document parts clearly
                - Pair vision requests with 25s/35s failover timeouts
            """.trimIndent(),
            snippets = listOf(
                SdkSnippet(
                    language = SnippetLanguage.KOTLIN,
                    title = "Bitmap + Text Content",
                    code = """
                        val prompt = content {
                            text("Summarize the diagram architecture:")
                            image(diagramBitmap)
                        }
                        val response = model.generateContent(prompt)
                        println(response.text.orEmpty())
                    """.trimIndent()
                ),
                SdkSnippet(
                    language = SnippetLanguage.PYTHON,
                    title = "Image Understanding",
                    code = """
                        from google.genai import types

                        with open("arch.png", "rb") as f:
                            img_bytes = f.read()

                        res = client.models.generate_content(
                            model="gemini-4-hydrogen",
                            contents=[
                                types.Part.from_bytes(
                                    data=img_bytes,
                                    mime_type="image/png",
                                ),
                                "List the services shown in this diagram.",
                            ],
                        )
                        print(res.text)
                    """.trimIndent()
                ),
                SdkSnippet(
                    language = SnippetLanguage.TYPESCRIPT,
                    title = "Inline Media Part",
                    code = """
                        const response = await ai.models.generateContent({
                          model: "gemini-4-hydrogen",
                          contents: [
                            { inlineData: { data: base64Img, mimeType: "image/png" } },
                            "Summarize the UI layout.",
                          ],
                        });
                        console.log(response.text);
                    """.trimIndent()
                )
            ),
            installNote = "Keeps multimodal apps resilient against oversized media payloads and latency spikes.",
            recommendedPrompt = "What are the payload size limits and best practices for multimodal vision calls on Android?"
        ),
        AgentSkill(
            id = "gemini-function-calling",
            slug = "gemini-function-calling",
            name = "Function Calling",
            summary = "Tool declaration schemas, multi-step execution loops, and safe argument validation.",
            description = "Guides coding agents when implementing deterministic tool loops where Gemini requests structured function invocations and your app returns validated results back to the conversation.",
            category = SkillCategory.AGENTS,
            sourceRepo = OFFICIAL_REPO,
            supportedAgents = listOf("Antigravity", "Gemini CLI", "Claude Code", "Cursor"),
            tags = listOf("tools", "agents", "loop", "validation"),
            skillMdPreview = """
                ---
                name: gemini-function-calling
                description: Build reliable Gemini tool-use and agentic loops.
                ---
                - Write strict parameter descriptions and enums
                - Validate all model-provided arguments before side effects
                - Always append both model tool call and user function response
            """.trimIndent(),
            snippets = listOf(
                SdkSnippet(
                    language = SnippetLanguage.PYTHON,
                    title = "Tool Declaration",
                    code = """
                        def probe_mcp_status(endpoint: str) -> dict:
                            \"\"\"Check reachability of an MCP server URL.\"\"\"
                            return {"endpoint": endpoint, "ok": True}

                        response = client.models.generate_content(
                            model="gemini-4-hydrogen",
                            contents="Check https://gemini-api-docs-mcp.dev",
                            config={"tools": [probe_mcp_status]},
                        )
                        print(response.text)
                    """.trimIndent()
                ),
                SdkSnippet(
                    language = SnippetLanguage.TYPESCRIPT,
                    title = "Function Declaration Schema",
                    code = """
                        const checkTool = {
                          name: "probe_endpoint",
                          description: "Checks an MCP server URL health status.",
                          parameters: {
                            type: "OBJECT",
                            properties: { url: { type: "STRING" } },
                            required: ["url"],
                          },
                        };
                    """.trimIndent()
                ),
                SdkSnippet(
                    language = SnippetLanguage.KOTLIN,
                    title = "Validate Args Safely",
                    code = """
                        val urlArg = call.args["url"]?.toString()?.trim().orEmpty()
                        require(urlArg.startsWith("https://")) {
                            "Only HTTPS MCP endpoints are allowed."
                        }
                    """.trimIndent()
                )
            ),
            installNote = "Essential when building custom agentic workflows or MCP client bridges.",
            recommendedPrompt = "Explain the safest way to validate function calling arguments in a Gemini agent loop."
        ),
        AgentSkill(
            id = "gemini-image-nano-banana",
            slug = "gemini-image-gen",
            name = "Image Gen (Nano Banana)",
            summary = "Current image generation & editing patterns using gemini-nano-banana-2.1.",
            description = "Replaces deprecated image model IDs with gemini-nano-banana-2.1, gemini-3-pro-image, and gemini-3.1-flash-lite-image, documenting resolution tiers and valid thinking levels.",
            category = SkillCategory.MULTIMODAL,
            sourceRepo = OFFICIAL_REPO,
            supportedAgents = listOf("Antigravity", "Gemini CLI", "Claude Code"),
            tags = listOf("image", "editing", "nano-banana", "assets"),
            skillMdPreview = """
                ---
                name: gemini-image-gen
                description: Generate and edit images with Gemini Nano Banana models.
                ---
                - Default to gemini-nano-banana-2.1 (never deprecated 3.1-flash-image)
                - Do NOT pass ThinkingLevel.LOW (HTTP 400); omit or use MINIMAL
                - Supported output resolutions: 1K, 2K, 4K
            """.trimIndent(),
            snippets = listOf(
                SdkSnippet(
                    language = SnippetLanguage.KOTLIN,
                    title = "Supported Resolutions Note",
                    code = """
                        // Recommended default model:
                        //   "gemini-nano-banana-2.1"
                        // High-fidelity text & studio assets:
                        //   "gemini-3-pro-image"
                        // Ultra-low latency editing:
                        //   "gemini-3.1-flash-lite-image"
                        // Note: Avoid ThinkingLevel.LOW on Nano Banana 2.1
                    """.trimIndent()
                ),
                SdkSnippet(
                    language = SnippetLanguage.PYTHON,
                    title = "Generate Image Asset",
                    code = """
                        resp = client.models.generate_content(
                            model="gemini-nano-banana-2.1",
                            contents="Minimal dark cobalt glass prism icon",
                        )
                    """.trimIndent()
                ),
                SdkSnippet(
                    language = SnippetLanguage.TYPESCRIPT,
                    title = "Model Selection Map",
                    code = """
                        export const IMAGE_MODELS = {
                          default: "gemini-nano-banana-2.1",
                          studioPro: "gemini-3-pro-image",
                          flashLite: "gemini-3.1-flash-lite-image",
                        } as const;
                    """.trimIndent()
                )
            ),
            installNote = "Keeps agents from generating code targeting retired image generation model IDs.",
            recommendedPrompt = "Compare gemini-nano-banana-2.1, gemini-3-pro-image, and gemini-3.1-flash-lite-image."
        ),
        AgentSkill(
            id = "gemini-thinking-budgets",
            slug = "gemini-thinking-config",
            name = "Thinking & Latency",
            summary = "Model-matched ThinkingLevel matrix and split-timeout failover blueprints.",
            description = "Prevents HTTP 400 errors caused by mismatched ThinkingLevel values (e.g., MINIMAL on gemini-4-hydrogen) and provides tuned timeout budgets for mobile and server apps.",
            category = SkillCategory.TOOLING,
            sourceRepo = OFFICIAL_REPO,
            supportedAgents = listOf("Antigravity", "Gemini CLI", "Cursor", "Claude Code"),
            tags = listOf("latency", "thinking", "failover", "reliability"),
            skillMdPreview = """
                # ThinkingLevel Compatibility Matrix
                - gemini-4-hydrogen:    LOW (rec), MEDIUM, HIGH (NO MINIMAL!)
                - gemini-3.5-flash-lite: MINIMAL (rec), LOW, MEDIUM, HIGH
                - gemini-3.8-flash:     LOW (rec), MEDIUM, HIGH (NO MINIMAL!)
                - gemini-nano-banana-2.1: MINIMAL, MEDIUM, HIGH (NO LOW!)
            """.trimIndent(),
            snippets = listOf(
                SdkSnippet(
                    language = SnippetLanguage.KOTLIN,
                    title = "Split-Timeout Failover",
                    code = """
                        try {
                            withTimeout(25_000L) { block(hydrogenModel) }
                        } catch (e: TimeoutCancellationException) {
                            currentCoroutineContext().ensureActive()
                            withTimeout(35_000L) { block(flashLiteModel) }
                        }
                    """.trimIndent()
                ),
                SdkSnippet(
                    language = SnippetLanguage.PYTHON,
                    title = "Explicit Thinking Level",
                    code = """
                        from google.genai import types

                        config = types.GenerateContentConfig(
                            thinking_config=types.ThinkingConfig(
                                thinking_level="LOW"
                            )
                        )
                    """.trimIndent()
                ),
                SdkSnippet(
                    language = SnippetLanguage.TYPESCRIPT,
                    title = "Low-Latency Config",
                    code = """
                        const config = {
                          thinkingConfig: { thinkingLevel: "LOW" },
                        };
                    """.trimIndent()
                )
            ),
            installNote = "High impact for mobile apps needing predictable time-to-first-token.",
            recommendedPrompt = "Give me the exact ThinkingLevel compatibility matrix for Gemini 3.x and 4 models."
        ),
        AgentSkill(
            id = "gemini-tts-audio",
            slug = "gemini-audio-tts",
            name = "Flash TTS & Audio",
            summary = "Low-latency speech synthesis with gemini-3.1-flash-tts-preview and voice styling.",
            description = "Equips coding agents with up-to-date configuration syntax for Gemini native speech generation, PCM streaming, and natural tone steering prompts.",
            category = SkillCategory.MULTIMODAL,
            sourceRepo = OFFICIAL_REPO,
            supportedAgents = listOf("Antigravity", "Gemini CLI", "Cursor"),
            tags = listOf("tts", "audio", "voice", "streaming"),
            skillMdPreview = """
                ---
                name: gemini-audio-tts
                description: Generate low-latency natural speech with Gemini TTS.
                ---
                - Use gemini-3.1-flash-tts-preview for fast speech output
                - Request AUDIO response modality cleanly
                - Stream chunks where supported for responsive playback
            """.trimIndent(),
            snippets = listOf(
                SdkSnippet(
                    language = SnippetLanguage.PYTHON,
                    title = "Flash TTS Model Setup",
                    code = """
                        resp = client.models.generate_content(
                            model="gemini-3.1-flash-tts-preview",
                            contents="Welcome to SkillMCP developer toolkit.",
                            config={"response_modalities": ["AUDIO"]},
                        )
                    """.trimIndent()
                ),
                SdkSnippet(
                    language = SnippetLanguage.TYPESCRIPT,
                    title = "TTS Request Snippet",
                    code = """
                        const response = await ai.models.generateContent({
                          model: "gemini-3.1-flash-tts-preview",
                          contents: "Build faster with live Gemini docs.",
                          config: { responseModalities: ["AUDIO"] },
                        });
                    """.trimIndent()
                ),
                SdkSnippet(
                    language = SnippetLanguage.KOTLIN,
                    title = "Audio Model Reference",
                    code = """
                        // Recommended TTS model ID:
                        const val MODEL_FLASH_TTS = "gemini-3.1-flash-tts-preview"
                    """.trimIndent()
                )
            ),
            installNote = "Great companion for voice interfaces, accessibility readouts, and coaching apps.",
            recommendedPrompt = "How do I configure gemini-3.1-flash-tts-preview for low-latency audio output?"
        ),
        AgentSkill(
            id = "gemini-cli-workflows",
            slug = "gemini-skills-manager",
            name = "Skills CLI Manager",
            summary = "Manage global vs workspace Agent Skills across teams using npx skills commands.",
            description = "Documents installing, updating, scoping (--global vs project-local), and auditing Agent Skills across multi-agent development machines.",
            category = SkillCategory.TOOLING,
            sourceRepo = OFFICIAL_REPO,
            supportedAgents = listOf("Gemini CLI", "Antigravity", "Claude Code", "Cursor", "VS Code"),
            tags = listOf("cli", "npx", "team", "workflow"),
            skillMdPreview = """
                # Common npx skills Workflows
                # Install globally for every repo:
                npx skills add google-gemini/gemini-skills --skill gemini-api-dev --global

                # Install scoped to the current project only:
                npx skills add google-gemini/gemini-skills --skill gemini-api-dev

                # List available skills in the official repository:
                npx skills list google-gemini/gemini-skills
            """.trimIndent(),
            snippets = listOf(
                SdkSnippet(
                    language = SnippetLanguage.PYTHON,
                    title = "Install Global Skill",
                    code = """
                        npx skills add google-gemini/gemini-skills \\
                          --skill gemini-api-dev \\
                          --global
                    """.trimIndent()
                ),
                SdkSnippet(
                    language = SnippetLanguage.TYPESCRIPT,
                    title = "Project-Local Install",
                    code = """
                        npx skills add google-gemini/gemini-skills \\
                          --skill gemini-api-dev
                    """.trimIndent()
                ),
                SdkSnippet(
                    language = SnippetLanguage.KOTLIN,
                    title = "Verify Plugin Revision",
                    code = """
                        // Update bundled Antigravity plugin:
                        // agy plugin update gemini-api
                    """.trimIndent()
                )
            ),
            installNote = "Use --global for solo workstations or omit it to commit skills per repository.",
            recommendedPrompt = "When should I install gemini-skills with --global vs project-local scope?"
        )
    )

    val mcpTools: List<McpToolSpec> = listOf(
        McpToolSpec(
            name = "search_docs",
            signature = "search_docs(query: string, limit?: number)",
            description = "Semantic & keyword search across official Gemini API guides, model cards, and SDK references.",
            exampleCall = """search_docs(query="structured output responseSchema kotlin", limit=5)"""
        ),
        McpToolSpec(
            name = "get_model_specs",
            signature = "get_model_specs(model_id: string)",
            description = "Fetches current supported capabilities, context window, thinking levels, and release stage.",
            exampleCall = """get_model_specs(model_id="gemini-4-hydrogen")"""
        ),
        McpToolSpec(
            name = "get_sdk_reference",
            signature = "get_sdk_reference(language: string, topic: string)",
            description = "Returns verified, non-deprecated SDK code snippets for Kotlin, Python, TypeScript, or Go.",
            exampleCall = """get_sdk_reference(language="kotlin", topic="generateContentStream")"""
        ),
        McpToolSpec(
            name = "check_deprecations",
            signature = "check_deprecations(symbol_or_model: string)",
            description = "Flags retired model IDs or legacy SDK imports and recommends their current replacements.",
            exampleCall = """check_deprecations(symbol_or_model="gemini-2.0-flash")"""
        )
    )

    fun buildMcpConfig(
        client: McpClient,
        transport: McpTransport,
        serverAlias: String,
        endpointUrl: String
    ): String {
        val alias = serverAlias.trim().ifBlank { "gemini-docs" }.replace(Regex("[^a-zA-Z0-9_-]"), "-")
        val url = endpointUrl.trim().ifBlank { OFFICIAL_MCP_URL }
        return when (client) {
            McpClient.ANTIGRAVITY -> """
                {
                  "mcpServers": {
                    "$alias": {
                      "serverUrl": "$url",
                      "transport": "${transport.protocolKey}"
                    }
                  }
                }
            """.trimIndent()

            McpClient.CURSOR -> """
                {
                  "mcpServers": {
                    "$alias": {
                      "url": "$url",
                      "type": "${transport.protocolKey}"
                    }
                  }
                }
            """.trimIndent()

            McpClient.CLAUDE_CODE -> {
                val transportFlag = if (transport == McpTransport.SSE) "sse" else "http"
                "claude mcp add --transport $transportFlag $alias $url"
            }

            McpClient.GEMINI_CLI -> """
                {
                  "mcpServers": {
                    "$alias": {
                      "httpUrl": "$url"
                    }
                  }
                }
            """.trimIndent()

            McpClient.VS_CODE -> """
                {
                  "servers": {
                    "$alias": {
                      "type": "${transport.protocolKey}",
                      "url": "$url"
                    }
                  }
                }
            """.trimIndent()
        }
    }

    val starterPrompts: List<String> = listOf(
        "Install gemini-api-dev skill & verify setup",
        "Connect gemini-api-docs-mcp.dev to Cursor",
        "Compare gemini-4-hydrogen vs gemini-3.5-flash-lite",
        "Kotlin streaming + Schema.obj example"
    )
}
