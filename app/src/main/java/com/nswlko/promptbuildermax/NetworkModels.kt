package com.nswlko.promptbuildermax

// Create a new file, e.g., NetworkModels.kt, and add these classes

import com.google.gson.annotations.SerializedName

// 1. The main request body
data class GeminiRequest(
    val contents: List<Content>
)// 2. The content container (usually just one)
data class Content(
    val parts: List<Part>
)

// 3. The part containing the actual prompt text
data class Part(
    val text: String
)

// --- Response Classes ---
// You will also need classes to handle the API's response

// 4. The top-level response object
data class GeminiResponse(
    val candidates: List<Candidate>?,
    val promptFeedback: PromptFeedback?
)

// 5. The candidate containing the generated data
data class Candidate(
    val content: ContentResponse?,
    val finishReason: String?,
    val index: Int?,
    val safetyRatings: List<SafetyRating>?
)

// 6. The content part of the response
data class ContentResponse(
    val parts: List<PartResponse>?,
    val role: String?
)

// 7. The response part containing the image data
data class PartResponse(
    @SerializedName("inline_data") // Use this if your JSON key is "inline_data"
    val inlineData: InlineData?
)

// 8. The actual base64 image data
data class InlineData(
    @SerializedName("mime_type")
    val mimeType: String?,
    val data: String?
)

// --- Optional but recommended safety/feedback classes ---

data class PromptFeedback(
    val safetyRatings: List<SafetyRating>?
)

data class SafetyRating(
    val category: String?,
    val probability: String?
)
