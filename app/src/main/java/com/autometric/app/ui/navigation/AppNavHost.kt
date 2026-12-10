package com.autometric.app.ui.navigation

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import com.autometric.app.ui.addvehicle.AddEditVehicleScreen
import com.autometric.app.ui.detail.VehicleDetailScreen
import com.autometric.app.ui.garage.GarageScreen
import com.autometric.app.ui.settings.SettingsScreen

@Composable
fun AppNavHost(
    modifier: Modifier = Modifier,
    navController: NavHostController = rememberNavController()
) {
    NavHost(
        navController = navController,
        startDestination = GarageRoute,
        modifier = modifier
    ) {
        composable<GarageRoute> {
            GarageScreen(
                onAddVehicleClick = {
                    navController.navigate(AddEditVehicleRoute(vehicleId = null))
                },
                onEditVehicleClick = { vehicleId ->
                    navController.navigate(AddEditVehicleRoute(vehicleId = vehicleId))
                },
                onVehicleClick = { vehicleId ->
                    navController.navigate(VehicleDetailRoute(vehicleId = vehicleId))
                },
                onSettingsClick = {
                    navController.navigate(SettingsRoute)
                }
            )
        }

        composable<AddEditVehicleRoute> { backStackEntry ->
            val route = backStackEntry.toRoute<AddEditVehicleRoute>()
            AddEditVehicleScreen(
                vehicleId = route.vehicleId,
                onNavigateBack = { navController.popBackStack() }
            )
        }

        composable<VehicleDetailRoute> { backStackEntry ->
            val route = backStackEntry.toRoute<VehicleDetailRoute>()
            VehicleDetailScreen(
                vehicleId = route.vehicleId,
                onNavigateBack = { navController.popBackStack() },
                onEditVehicleClick = { vehicleId ->
                    navController.navigate(AddEditVehicleRoute(vehicleId = vehicleId))
                }
            )
        }

        composable<SettingsRoute> {
            SettingsScreen(
                onNavigateBack = { navController.popBackStack() }
            )
        }
    }
}
