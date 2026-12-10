package com.autometric.app.data.remote.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class MakeListResponseDto(
    @SerialName("Count") val count: Int = 0,
    @SerialName("Message") val message: String = "",
    @SerialName("Results") val results: List<MakeDto> = emptyList()
)

@Serializable
data class MakeDto(
    @SerialName("MakeId") val makeId: Int,
    @SerialName("MakeName") val makeName: String
)

@Serializable
data class ModelListResponseDto(
    @SerialName("Count") val count: Int = 0,
    @SerialName("Message") val message: String = "",
    @SerialName("Results") val results: List<ModelDto> = emptyList()
)

@Serializable
data class ModelDto(
    @SerialName("Model_ID") val modelId: Int,
    @SerialName("Make_Name") val makeName: String = "",
    @SerialName("Model_Name") val modelName: String
)

@Serializable
data class VinDecodeResponseDto(
    @SerialName("Count") val count: Int = 0,
    @SerialName("Message") val message: String = "",
    @SerialName("Results") val results: List<VinDecodedItemDto> = emptyList()
)

@Serializable
data class VinDecodedItemDto(
    @SerialName("Make") val make: String = "",
    @SerialName("Model") val model: String = "",
    @SerialName("ModelYear") val modelYear: String = "",
    @SerialName("BodyClass") val bodyClass: String = "",
    @SerialName("EngineCylinders") val engineCylinders: String = "",
    @SerialName("DisplacementL") val displacementL: String = "",
    @SerialName("FuelTypePrimary") val fuelTypePrimary: String = "",
    @SerialName("DriveType") val driveType: String = "",
    @SerialName("TransmissionStyle") val transmissionStyle: String = "",
    @SerialName("PlantCountry") val plantCountry: String = "",
    @SerialName("ErrorCode") val errorCode: String = "",
    @SerialName("ErrorText") val errorText: String = ""
)

@Serializable
data class RecallResponseDto(
    @SerialName("Count") val count: Int = 0,
    @SerialName("Message") val message: String = "",
    @SerialName("results") val results: List<RecallItemDto> = emptyList()
)

@Serializable
data class RecallItemDto(
    @SerialName("NHTSACampaignNumber") val campaignNumber: String = "",
    @SerialName("ReportReceivedDate") val reportReceivedDate: String = "",
    @SerialName("Component") val component: String = "",
    @SerialName("Summary") val summary: String = "",
    @SerialName("Consequence") val consequence: String = "",
    @SerialName("Remedy") val remedy: String = ""
)
