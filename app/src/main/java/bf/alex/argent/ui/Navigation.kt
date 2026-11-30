package bf.alex.argent.ui

import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument

private object Routes {
    const val ACCUEIL = "accueil"
    const val ENVELOPPE = "enveloppe/{id}"
    const val DEPENSE = "depense/{id}"
    const val DEPLACER = "deplacer/{id}"
    const val HISTORIQUE = "historique/{id}"
    const val ARBITRAGE = "arbitrage/{id}/{compte}/{montant}/{manque}"
    const val RENTREE = "rentree"
    const val REGLAGE = "reglage"
    const val A_CLASSER = "aclasser"

    fun enveloppe(id: Long) = "enveloppe/$id"
    fun depense(id: Long) = "depense/$id"
    fun deplacer(id: Long) = "deplacer/$id"
    fun historique(id: Long) = "historique/$id"
    fun arbitrage(id: Long, compte: Long, montant: Long, manque: Long) =
        "arbitrage/$id/$compte/$montant/$manque"
}

@Composable
fun NavigationMonArgent(vm: ArgentViewModel) {
    val navController = rememberNavController()
    val etatSnackbar = remember { SnackbarHostState() }
    val message by vm.message.collectAsState()

    LaunchedEffect(message) {
        val texte = message ?: return@LaunchedEffect
        etatSnackbar.showSnackbar(texte)
        vm.messageLu()
    }

    Scaffold(
        snackbarHost = { SnackbarHost(etatSnackbar) }
    ) { marges ->
        NavHost(
            navController = navController,
            startDestination = Routes.ACCUEIL,
            modifier = Modifier.padding(marges)
        ) {

            composable(Routes.ACCUEIL) {
                AccueilEcran(
                    vm = vm,
                    onEnveloppe = { id -> navController.navigate(Routes.enveloppe(id)) },
                    onRentree = { navController.navigate(Routes.RENTREE) },
                    onReglage = { navController.navigate(Routes.REGLAGE) },
                    onAClasser = { navController.navigate(Routes.A_CLASSER) }
                )
            }

            composable(
                Routes.ENVELOPPE,
                arguments = listOf(navArgument("id") { type = NavType.LongType })
            ) { entree ->
                val id = entree.arguments?.getLong("id") ?: 0L
                DetailEnveloppeEcran(
                    vm = vm,
                    enveloppeId = id,
                    onRetour = { navController.popBackStack() },
                    onDepense = { navController.navigate(Routes.depense(id)) },
                    onRemplir = { navController.navigate(Routes.deplacer(id)) },
                    onHistorique = { navController.navigate(Routes.historique(id)) },
                    onReglage = { navController.navigate(Routes.REGLAGE) }
                )
            }

            composable(
                Routes.DEPENSE,
                arguments = listOf(navArgument("id") { type = NavType.LongType })
            ) { entree ->
                val id = entree.arguments?.getLong("id") ?: 0L
                DepenseEcran(
                    vm = vm,
                    enveloppeId = id,
                    onRetour = { navController.popBackStack() },
                    onChanger = {
                        navController.popBackStack(Routes.ACCUEIL, inclusive = false)
                    },
                    onArbitrage = { envId, compteId, montant, manque ->
                        navController.navigate(Routes.arbitrage(envId, compteId, montant, manque))
                    },
                    onTermine = {
                        navController.popBackStack(Routes.ACCUEIL, inclusive = false)
                    }
                )
            }

            composable(
                Routes.ARBITRAGE,
                arguments = listOf(
                    navArgument("id") { type = NavType.LongType },
                    navArgument("compte") { type = NavType.LongType },
                    navArgument("montant") { type = NavType.LongType },
                    navArgument("manque") { type = NavType.LongType }
                )
            ) { entree ->
                val arguments = entree.arguments
                ArbitrageEcran(
                    vm = vm,
                    enveloppeId = arguments?.getLong("id") ?: 0L,
                    compteId = arguments?.getLong("compte") ?: 0L,
                    montant = arguments?.getLong("montant") ?: 0L,
                    manque = arguments?.getLong("manque") ?: 0L,
                    onRetour = { navController.popBackStack() },
                    onTermine = {
                        navController.popBackStack(Routes.ACCUEIL, inclusive = false)
                    }
                )
            }

            composable(
                Routes.DEPLACER,
                arguments = listOf(navArgument("id") { type = NavType.LongType })
            ) { entree ->
                DeplacerEcran(
                    vm = vm,
                    enveloppeCibleId = entree.arguments?.getLong("id") ?: 0L,
                    onRetour = { navController.popBackStack() },
                    onTermine = { navController.popBackStack() }
                )
            }

            composable(
                Routes.HISTORIQUE,
                arguments = listOf(navArgument("id") { type = NavType.LongType })
            ) { entree ->
                HistoriqueEcran(
                    vm = vm,
                    enveloppeId = entree.arguments?.getLong("id") ?: 0L,
                    onRetour = { navController.popBackStack() }
                )
            }

            composable(Routes.RENTREE) {
                RentreeEcran(
                    vm = vm,
                    onRetour = { navController.popBackStack() },
                    onTermine = {
                        navController.popBackStack(Routes.ACCUEIL, inclusive = false)
                    }
                )
            }

            composable(Routes.REGLAGE) {
                ReglageEcran(vm = vm, onRetour = { navController.popBackStack() })
            }

            composable(Routes.A_CLASSER) {
                AClasserEcran(vm = vm, onRetour = { navController.popBackStack() })
            }
        }
    }
}
