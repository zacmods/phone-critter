package com.google.ai.edge.litertlm
// Stand-in for LiteRT-LM 0.19.1 (com.google.ai.edge.litertlm:litertlm-android:0.19.1).
// Signatures copied from the real source at the v0.19.1 tag on GitHub, so a wrong name,
// parameter or type in the critter's code fails here too. Bodies are fake.

sealed class Backend(val name: String) {
    data class CPU(
        val threadCount: Int? = null,
        @Deprecated("Use threadCount instead", ReplaceWith("threadCount")) val numOfThreads: Int? = null,
    ) : Backend("CPU")
    class GPU : Backend("GPU")
    data class NPU(val nativeLibraryDir: String = "") : Backend("NPU")
}

data class EngineConfig @JvmOverloads constructor(
    val modelPath: String,
    val backend: Backend = Backend.CPU(),
    val visionBackend: Backend? = null,
    val audioBackend: Backend? = null,
    val maxNumTokens: Int? = null,
    val maxNumImages: Int? = null,
    val cacheDir: String? = null,
    val activationDataType: ActivationDataType? = null,
    val speculativeDecodingConfig: SpeculativeDecodingConfig? = null,
)

enum class ActivationDataType(val value: Int) { FLOAT32(0), FLOAT16(1) }
enum class SpeculativeDecodingMode(val value: Int) { OFF(0), ON(1), ADAPTIVE(2) }
data class SpeculativeDecodingConfig @JvmOverloads constructor(val mode: SpeculativeDecodingMode? = null)
data class Channel(val channelName: String, val start: String, val end: String)
data class LoraConfig(val loraPath: String? = null, val audioLoraPath: String? = null)
class ThinkingConfig
class ResponseFormat
data class RepetitionPenaltyConfig(val repetitionPenalty: Float? = null)
data class NoRepeatNgramConfig(val noRepeatNgramSize: Int? = null)
data class SuppressTokensConfig(val suppressTokens: Collection<Int>)

data class SamplerConfig(val topK: Int, val topP: Double, val temperature: Double, val seed: Int = 0)

data class ConversationConfig @JvmOverloads constructor(
    val systemInstruction: Contents? = null,
    val initialMessages: List<Message> = listOf(),
    val tools: List<ToolProvider> = listOf(),
    val samplerConfig: SamplerConfig? = null,
    val automaticToolCalling: Boolean = true,
    val channels: List<Channel>? = null,
    val extraContext: Map<String, Any> = emptyMap(),
    val loraConfig: LoraConfig? = null,
    val prefillPrefaceOnInit: Boolean = false,
    val maxOutputToken: Int? = null,
    val thinkingConfig: ThinkingConfig? = null,
    val enableResponseFormat: Boolean = false,
    @Deprecated("Use speculativeDecodingConfig (mode ON or OFF) instead.")
    val enableSpeculativeDecoding: Boolean? = null,
    val chatTemplate: String? = null,
    val speculativeDecodingConfig: SpeculativeDecodingConfig? = null,
)

class Engine(val engineConfig: EngineConfig) : AutoCloseable {
    fun isInitialized(): Boolean = TODO()
    fun initialize() {}
    override fun close() {}
    fun createConversation(conversationConfig: ConversationConfig = ConversationConfig()): Conversation = TODO()
}

class Conversation : AutoCloseable {
    val isAlive: Boolean get() = TODO()
    @JvmOverloads fun sendMessage(
        message: Message, extraContext: Map<String, Any> = emptyMap(),
        repetitionPenaltyConfig: RepetitionPenaltyConfig? = null, noRepeatNgramConfig: NoRepeatNgramConfig? = null,
        suppressTokensConfig: SuppressTokensConfig? = null, maxOutputToken: Int? = null,
        thinkingConfig: ThinkingConfig? = null, responseFormat: ResponseFormat? = null,
    ): Message = TODO()
    @JvmOverloads fun sendMessage(
        contents: Contents, extraContext: Map<String, Any> = emptyMap(),
        repetitionPenaltyConfig: RepetitionPenaltyConfig? = null, noRepeatNgramConfig: NoRepeatNgramConfig? = null,
        suppressTokensConfig: SuppressTokensConfig? = null, maxOutputToken: Int? = null,
        thinkingConfig: ThinkingConfig? = null, responseFormat: ResponseFormat? = null,
    ): Message = TODO()
    @JvmOverloads fun sendMessage(
        text: String, extraContext: Map<String, Any> = emptyMap(),
        repetitionPenaltyConfig: RepetitionPenaltyConfig? = null, noRepeatNgramConfig: NoRepeatNgramConfig? = null,
        suppressTokensConfig: SuppressTokensConfig? = null, maxOutputToken: Int? = null,
        thinkingConfig: ThinkingConfig? = null, responseFormat: ResponseFormat? = null,
    ): Message = TODO()
    fun cancelProcess() {}
    /** Number of tokens in the conversation's memory (read plus written). */
    fun getTokenCount(): Int = TODO()
    /** New in 0.19: a copy sharing what this conversation has read so far. */
    fun clone(): Conversation = TODO()
    @ExperimentalApi fun renderMessageIntoString(message: Message, extraContext: Map<String, Any> = emptyMap()): String = TODO()
    @ExperimentalApi fun renderPrefaceIntoString(): String = TODO()
    override fun close() {}
}

@RequiresOptIn(level = RequiresOptIn.Level.ERROR)
@Retention(AnnotationRetention.BINARY)
@Target(AnnotationTarget.CLASS, AnnotationTarget.FUNCTION)
annotation class ExperimentalApi

enum class Role(val value: String) { SYSTEM("system"), USER("user"), MODEL("assistant"), TOOL("tool") }

class Message internal constructor(
    val role: Role,
    val contents: Contents = Contents.of(emptyList()),
    val toolCalls: List<ToolCall> = emptyList(),
    val channels: Map<String, String> = emptyMap(),
) {
    override fun toString() = contents.toString()
    companion object {
        fun user(text: String): Message = TODO()
        fun model(text: String): Message = TODO()
        fun tool(contents: Contents): Message = TODO()
    }
}

class Contents private constructor(val contents: List<Content>) {
    override fun toString() = contents.joinToString("")
    companion object {
        fun of(text: String): Contents = TODO()
        fun of(vararg contents: Content): Contents = TODO()
        fun of(contents: List<Content>): Contents = Contents(contents)
    }
}

data class ToolCall(val name: String, val arguments: Map<String, Any?>)

sealed class Content {
    data class Text(val text: String) : Content()
    data class ToolResponse(val name: String, val response: Any?) : Content()
}

@Target(AnnotationTarget.FUNCTION) @Retention(AnnotationRetention.RUNTIME) annotation class Tool(val description: String)
@Target(AnnotationTarget.VALUE_PARAMETER) @Retention(AnnotationRetention.RUNTIME) annotation class ToolParam(val description: String)
abstract class ToolProvider
interface ToolSet
interface OpenApiTool {
    fun getToolDescriptionJsonString(): String
    fun execute(paramsJsonString: String): String
}
fun tool(toolSet: ToolSet): ToolProvider = TODO()
fun tool(openApiTool: OpenApiTool): ToolProvider = TODO()

class LiteRtLmJniException(message: String) : Exception(message)
