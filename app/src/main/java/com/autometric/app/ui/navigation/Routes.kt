package com.autometric.app.ui.navigation

import kotlinx.serialization.Serializable

/**
 * Типизированные маршруты Navigation Compose.
 */
@Serializable
data object GarageRoute

@Serializable
data class AddEditVehicleRoute(val vehicleId: Long? = null)

@Serializable
data class VehicleDetailRoute(val vehicleId: Long)

@Serializable
data object SettingsRoute
