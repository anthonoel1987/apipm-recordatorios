package com.example.apipm.navigation

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.apipm.ui.create.CrearScreen
import com.example.apipm.ui.detail.DetalleScreen
import com.example.apipm.ui.list.ListaScreen
import com.example.apipm.ui.settings.AjustesScreen

// Grafo de navegación de la aplicación.
@Composable
fun AppNavHost(
    modifier: Modifier = Modifier,
    navController: NavHostController = rememberNavController()
) {
    NavHost(
        navController = navController,
        startDestination = Rutas.LISTA,
        modifier = modifier
    ) {
        composable(route = Rutas.LISTA) {
            ListaScreen(
                onCrearRecordatorio = {
                    navController.navigate(Rutas.CREAR) { launchSingleTop = true }
                },
                onAbrirDetalle = { id ->
                    navController.navigate(Rutas.detalle(id)) { launchSingleTop = true }
                },
                onAbrirAjustes = {
                    navController.navigate(Rutas.AJUSTES) { launchSingleTop = true }
                }
            )
        }

        composable(route = Rutas.CREAR) {
            CrearScreen(
                idEdicion = null,
                onGuardado = { navController.popBackStack() },
                onCancelar = { navController.popBackStack() }
            )
        }

        composable(
            route = Rutas.EDITAR,
            arguments = listOf(navArgument(Rutas.ARG_ID) { type = NavType.StringType })
        ) { entrada ->
            val id = entrada.arguments?.getString(Rutas.ARG_ID)
            CrearScreen(
                idEdicion = id,
                onGuardado = { navController.popBackStack() },
                onCancelar = { navController.popBackStack() }
            )
        }

        composable(
            route = Rutas.DETALLE,
            arguments = listOf(navArgument(Rutas.ARG_ID) { type = NavType.StringType })
        ) { entrada ->
            val id = entrada.arguments?.getString(Rutas.ARG_ID).orEmpty()
            DetalleScreen(
                id = id,
                onVolver = { navController.popBackStack() },
                onEditar = {
                    navController.navigate(Rutas.editar(id)) { launchSingleTop = true }
                }
            )
        }

        composable(route = Rutas.AJUSTES) {
            AjustesScreen(onVolver = { navController.popBackStack() })
        }
    }
}