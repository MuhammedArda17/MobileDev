package com.example.mobiledev.ui.navigation

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.example.mobiledev.data.model.UserRole
import com.example.mobiledev.ui.auth.*
import com.example.mobiledev.ui.merchant.AddBagScreen
import com.example.mobiledev.ui.merchant.CheckCodeScreen
import com.example.mobiledev.ui.merchant.MyBagsScreen
import com.example.mobiledev.ui.merchant.MerchantReviewsScreen
import com.example.mobiledev.ui.merchant.MyStoreScreen
import com.example.mobiledev.ui.profile.ProfileScreen
import com.example.mobiledev.ui.customer.CustomerHome
import androidx.navigation.NavType
import androidx.navigation.navArgument

/** Alle schermen (routes) van de app als constanten, zodat er nergens tikfouten in de tekst staan. */
object Routes {
    const val LOGIN = "login"
    const val REGISTER = "register"
    const val FORGOT = "forgot"
    const val CUSTOMER_HOME = "customer_home"
    const val MERCHANT_HOME = "merchant_home"
    const val ADD_BAG = "add_bag"
    const val MY_STORE = "my_store"
    const val CHECK_CODE = "check_code"
    const val PROFILE = "profile"
    const val MY_REVIEWS = "my_reviews"

    const val EDIT_BAG = "edit_bag/{bagId}"   // H7

    /** Route naar het scherm "pakket bewerken", met het id van het pakket. */
    fun editBag(bagId: String) = "edit_bag/$bagId"
}

/** De NavHost van de app: kiest het startscherm volgens de ingelogde rol en verbindt alle schermen met elkaar. */
@Composable
fun AppNavigation(authViewModel: AuthViewModel) {
    val navController = rememberNavController()
    val state by authViewModel.state.collectAsStateWithLifecycle()

    if (state.isCheckingSession) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator()
        }
        return
    }

    val startDestination = when (state.loggedInRole) {
        UserRole.CUSTOMER -> Routes.CUSTOMER_HOME
        UserRole.MERCHANT -> Routes.MERCHANT_HOME
        null -> Routes.LOGIN
    }

    // Na login/registratie of logout: naar het juiste scherm
    LaunchedEffect(state.loggedInRole) {
        val target = when (state.loggedInRole) {
            UserRole.CUSTOMER -> Routes.CUSTOMER_HOME
            UserRole.MERCHANT -> Routes.MERCHANT_HOME
            null -> Routes.LOGIN
        }
        if (navController.currentDestination?.route != target) {
            navController.navigate(target) {
                popUpTo(navController.graph.id) { inclusive = true }
            }
        }
    }

    NavHost(navController = navController, startDestination = startDestination) {
        composable(Routes.LOGIN) {
            LoginScreen(
                state = state,
                onLogin = authViewModel::login,
                onGoToRegister = { authViewModel.clearMessages(); navController.navigate(Routes.REGISTER) },
                onGoToForgot = { authViewModel.clearMessages(); navController.navigate(Routes.FORGOT) }
            )
        }
        composable(Routes.REGISTER) {
            RegisterScreen(
                state = state,
                onRegister = authViewModel::register,
                onGoToLogin = { authViewModel.clearMessages(); navController.popBackStack() }
            )
        }
        composable(Routes.FORGOT) {
            ForgotPasswordScreen(
                state = state,
                onSend = authViewModel::resetPassword,
                onBack = { authViewModel.clearMessages(); navController.popBackStack() }
            )
        }
        composable(Routes.CUSTOMER_HOME) {
            CustomerHome(onLogout = authViewModel::logout)
        }
        // Handelaar: startscherm = "Mijn pakketten" (H5)
        composable(Routes.MERCHANT_HOME) {
            MyBagsScreen(
                onAddBag = { navController.navigate(Routes.ADD_BAG) },
                onEditBag = { bagId -> navController.navigate(Routes.editBag(bagId)) },
                onOpenStore = { navController.navigate(Routes.MY_STORE) },
                onCheckCode = { navController.navigate(Routes.CHECK_CODE) },
                onOpenReviews = { navController.navigate(Routes.MY_REVIEWS) },
                onOpenProfile = { navController.navigate(Routes.PROFILE) }
            )
        }
        // Handelaar: ophaalcode controleren (H6)
        composable(Routes.CHECK_CODE) {
            CheckCodeScreen(onBack = { navController.popBackStack() })
        }
        // Handelaar: "Pakket aanmaken" (H3 + H4)
        composable(Routes.ADD_BAG) {
            AddBagScreen(onSaved = { navController.popBackStack() })
        }

        // Handelaar: pakket aanpassen (H7), zelfde scherm als "Pakket aanmaken"
        composable(
            route = Routes.EDIT_BAG,
            arguments = listOf(navArgument("bagId") { type = NavType.StringType })
        ) {
            AddBagScreen(onSaved = { navController.popBackStack() })
        }
        // Handelaar: "Mijn winkel" (H1 + H2)
        composable(Routes.MY_STORE) {
            MyStoreScreen(onSaved = { navController.popBackStack() })
        }
        // Handelaar: beoordelingen van klanten
        composable(Routes.MY_REVIEWS) {
            MerchantReviewsScreen(onBack = { navController.popBackStack() })
        }
        // Handelaar: profiel (gegevens, thema, uitloggen)
        composable(Routes.PROFILE) {
            ProfileScreen(
                onLogout = authViewModel::logout,
                onBack = { navController.popBackStack() }
            )
        }
    }
}
