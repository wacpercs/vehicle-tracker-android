package com.autometric.app.data.mapper

import com.autometric.app.data.local.CachedMakeEntity
import com.autometric.app.data.local.CachedModelEntity
import com.autometric.app.data.local.CachedRecallEntity
import com.autometric.app.data.local.CarNoteEntity
import com.autometric.app.data.local.MileageRecordEntity
import com.autometric.app.data.local.RefuelingEntity
import com.autometric.app.data.local.VehicleEntity
import com.autometric.app.data.remote.dto.MakeDto
import com.autometric.app.data.remote.dto.ModelDto
import com.autometric.app.data.remote.dto.RecallItemDto
import com.autometric.app.data.remote.dto.VinDecodedItemDto
import com.autometric.app.domain.model.CarNote
import com.autometric.app.domain.model.FuelType
import com.autometric.app.domain.model.MileageRecord
import com.autometric.app.domain.model.MileageSource
import com.autometric.app.domain.model.NoteCategory
import com.autometric.app.domain.model.Refueling
import com.autometric.app.domain.model.Vehicle
import com.autometric.app.domain.model.VehicleMake
import com.autometric.app.domain.model.VehicleModel
import com.autometric.app.domain.model.VehicleRecall
import com.autometric.app.domain.model.VinDecodedInfo
import java.util.Locale

private val ACRONYM_MAKES = setOf(
    "BMW", "GMC", "RAM", "MINI", "BYD", "MG", "JAC", "FAW", "GAC", "VW", "KTM", "DS"
)

fun formatMakeDisplayName(raw: String): String {
    val trimmed = raw.trim()
    if (trimmed.isEmpty()) return trimmed
    return trimmed.split(" ").joinToString(" ") { word ->
        val upper = word.uppercase(Locale.ROOT)
        if (upper in ACRONYM_MAKES || word.length <= 2) {
            upper
        } else {
            upper.lowercase(Locale.ROOT).replaceFirstChar { it.titlecase(Locale.ROOT) }
        }
    }
}

fun buildVehicleRecallKey(make: String, model: String, year: Int): String =
    "${year}_${make.trim().uppercase(Locale.ROOT)}_${model.trim().uppercase(Locale.ROOT)}"

fun VehicleEntity.toDomain(): Vehicle = Vehicle(
    id = id,
    make = make,
    model = model,
    year = year,
    nickname = nickname,
    licensePlate = licensePlate,
    vin = vin,
    fuelType = FuelType.fromStored(fuelType),
    tankCapacityLiters = tankCapacityLiters,
    initialOdometerKm = initialOdometerKm,
    currentOdometerKm = currentOdometerKm,
    bodyClass = bodyClass,
    engineInfo = engineInfo,
    driveType = driveType,
    transmission = transmission,
    createdAtEpochMs = createdAtEpochMs
)

fun Vehicle.toEntity(): VehicleEntity = VehicleEntity(
    id = id,
    make = make.trim(),
    model = model.trim(),
    year = year,
    nickname = nickname?.trim()?.takeIf { it.isNotEmpty() },
    licensePlate = licensePlate?.trim()?.takeIf { it.isNotEmpty() },
    vin = vin?.trim()?.uppercase(Locale.ROOT)?.takeIf { it.isNotEmpty() },
    fuelType = fuelType.name,
    tankCapacityLiters = tankCapacityLiters,
    initialOdometerKm = initialOdometerKm,
    currentOdometerKm = currentOdometerKm,
    bodyClass = bodyClass?.trim()?.takeIf { it.isNotEmpty() },
    engineInfo = engineInfo?.trim()?.takeIf { it.isNotEmpty() },
    driveType = driveType?.trim()?.takeIf { it.isNotEmpty() },
    transmission = transmission?.trim()?.takeIf { it.isNotEmpty() },
    createdAtEpochMs = createdAtEpochMs
)

fun MileageRecordEntity.toDomain(): MileageRecord = MileageRecord(
    id = id,
    vehicleId = vehicleId,
    odometerKm = odometerKm,
    recordedAtEpochMs = recordedAtEpochMs,
    comment = comment,
    source = MileageSource.fromStored(source)
)

fun MileageRecord.toEntity(): MileageRecordEntity = MileageRecordEntity(
    id = id,
    vehicleId = vehicleId,
    odometerKm = odometerKm,
    recordedAtEpochMs = recordedAtEpochMs,
    comment = comment?.trim()?.takeIf { it.isNotEmpty() },
    source = source.name
)

fun RefuelingEntity.toDomain(): Refueling = Refueling(
    id = id,
    vehicleId = vehicleId,
    odometerKm = odometerKm,
    liters = liters,
    pricePerLiter = pricePerLiter,
    totalCost = totalCost,
    isFullTank = isFullTank,
    stationName = stationName,
    fuelGrade = fuelGrade,
    refueledAtEpochMs = refueledAtEpochMs
)

fun Refueling.toEntity(): RefuelingEntity = RefuelingEntity(
    id = id,
    vehicleId = vehicleId,
    odometerKm = odometerKm,
    liters = liters,
    pricePerLiter = pricePerLiter,
    totalCost = totalCost,
    isFullTank = isFullTank,
    stationName = stationName?.trim()?.takeIf { it.isNotEmpty() },
    fuelGrade = fuelGrade,
    refueledAtEpochMs = refueledAtEpochMs
)

fun CarNoteEntity.toDomain(): CarNote = CarNote(
    id = id,
    vehicleId = vehicleId,
    category = NoteCategory.fromStored(category),
    title = title,
    content = content,
    odometerKm = odometerKm,
    cost = cost,
    isPinned = isPinned,
    createdAtEpochMs = createdAtEpochMs
)

fun CarNote.toEntity(): CarNoteEntity = CarNoteEntity(
    id = id,
    vehicleId = vehicleId,
    category = category.name,
    title = title.trim(),
    content = content.trim(),
    odometerKm = odometerKm,
    cost = cost,
    isPinned = isPinned,
    createdAtEpochMs = createdAtEpochMs
)

fun MakeDto.toCachedEntity(cachedAtEpochMs: Long): CachedMakeEntity = CachedMakeEntity(
    makeId = makeId,
    makeName = formatMakeDisplayName(makeName),
    cachedAtEpochMs = cachedAtEpochMs
)

fun CachedMakeEntity.toDomain(): VehicleMake = VehicleMake(
    id = makeId,
    name = makeName
)

fun ModelDto.toCachedEntity(makeNameKey: String, cachedAtEpochMs: Long): CachedModelEntity =
    CachedModelEntity(
        makeNameKey = makeNameKey,
        modelId = modelId,
        modelName = modelName.trim(),
        cachedAtEpochMs = cachedAtEpochMs
    )

fun CachedModelEntity.toDomain(): VehicleModel = VehicleModel(
    id = modelId,
    makeName = makeNameKey,
    name = modelName
)

fun VinDecodedItemDto.toDomain(vin: String): VinDecodedInfo {
    val engineParts = buildList {
        displacementL.trim().takeIf { it.isNotEmpty() }?.let { add("$it л") }
        engineCylinders.trim().takeIf { it.isNotEmpty() }?.let { add("$it цил.") }
    }
    return VinDecodedInfo(
        vin = vin.trim().uppercase(Locale.ROOT),
        make = formatMakeDisplayName(make),
        model = model.trim(),
        year = modelYear.trim().toIntOrNull(),
        bodyClass = bodyClass.trim().takeIf { it.isNotEmpty() },
        engineInfo = engineParts.joinToString(" • ").takeIf { it.isNotEmpty() },
        fuelType = FuelType.fromNhtsaFuel(fuelTypePrimary),
        driveType = driveType.trim().takeIf { it.isNotEmpty() },
        transmission = transmissionStyle.trim().takeIf { it.isNotEmpty() },
        plantCountry = plantCountry.trim().takeIf { it.isNotEmpty() }
    )
}

fun RecallItemDto.toCachedEntity(
    vehicleKey: String,
    cachedAtEpochMs: Long
): CachedRecallEntity = CachedRecallEntity(
    vehicleKey = vehicleKey,
    campaignNumber = campaignNumber.trim(),
    reportDate = reportReceivedDate.trim(),
    component = component.trim(),
    summary = summary.trim(),
    consequence = consequence.trim(),
    remedy = remedy.trim(),
    cachedAtEpochMs = cachedAtEpochMs
)

fun CachedRecallEntity.toDomain(): VehicleRecall = VehicleRecall(
    id = id,
    campaignNumber = campaignNumber,
    reportDate = reportDate,
    component = component,
    summary = summary,
    consequence = consequence,
    remedy = remedy
)
