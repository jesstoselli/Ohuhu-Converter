package com.jesstoselli.ohuhuconverter.domain

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonObject

@Serializable
data class Catalog(
    val metadata: CatalogMetadata,
    val markers: List<MarkerIdentity>,
    val ohuhuColors: List<OhuhuColor>,
    val matches: List<ColorMatch>,
    val markerSets: List<MarkerSet>,
    val setMemberships: List<MarkerSetMembership>,
)

@Serializable
data class CatalogMetadata(
    val schemaVersion: Int,
    val catalogVersion: String,
    val generatedAt: String,
    val sourceSummaries: List<JsonObject>,
)

@Serializable
enum class MarkerSystem {
    @SerialName("ohuhu_current")
    OhuhuCurrent,

    @SerialName("ohuhu_former")
    OhuhuFormer,

    @SerialName("copic")
    Copic,
}

@Serializable
enum class ReviewStatus {
    @SerialName("imported")
    Imported,

    @SerialName("verified")
    Verified,

    @SerialName("needs_review")
    NeedsReview,
}

@Serializable
enum class MatchQuality {
    @SerialName("unspecified")
    Unspecified,

    @SerialName("approximate")
    Approximate,
}

@Serializable
data class MarkerIdentity(
    val id: String,
    val system: MarkerSystem,
    val code: String,
    val name: String? = null,
    val reviewStatus: ReviewStatus,
    val sourceOnly: Boolean,
)

@Serializable
data class Rgb(
    val red: Int,
    val green: Int,
    val blue: Int,
)

@Serializable
data class Cmyk(
    val cyan: Int,
    val magenta: Int,
    val yellow: Int,
    val black: Int,
)

@Serializable
data class OhuhuColor(
    val id: String,
    val currentMarkerId: String,
    val formerMarkerId: String,
    val hex: String,
    val rgb: Rgb,
    val cmyk: Cmyk,
    val brightness: Double,
    val reviewStatus: ReviewStatus,
)

@Serializable
data class SourceLocator(
    val document: String,
    val page: Int? = null,
    val row: Int? = null,
)

@Serializable
data class ColorMatch(
    val id: String,
    val sourceMarkerId: String,
    val targetMarkerId: String,
    val quality: MatchQuality,
    val source: SourceLocator,
    val reviewStatus: ReviewStatus,
    val note: String? = null,
)

@Serializable
data class MarkerSet(
    val id: String,
    val name: String,
    val expectedSize: Int,
)

@Serializable
data class MarkerSetMembership(
    val markerId: String,
    val setId: String,
)
