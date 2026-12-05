package com.lawfirm.manager.ui

import androidx.compose.runtime.Composable
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.lawfirm.manager.ui.screens.*

object Routes {
    const val SPLASH = "splash"
    const val DASHBOARD = "dashboard"
    const val SCHEDULE = "schedule"
    const val CASES = "cases?mode={mode}"
    fun cases(mode: String = "details") = "cases?mode=$mode"
    const val CASE_EDIT = "caseEdit/{id}"
    fun caseEdit(id: Long = 0) = "caseEdit/$id"
    const val CASE = "case/{id}"
    fun case(id: Long) = "case/$id"
    const val SESSIONS = "sessions/{id}"
    fun sessions(id: Long) = "sessions/$id"
    const val DOCS = "docs/{id}"
    fun docs(id: Long) = "docs/$id"
    const val LEDGER = "ledger"
    const val CASE_LEDGER = "ledger/{id}"
    fun caseLedger(id: Long) = "ledger/$id"
    const val INHERITANCE = "inheritance"
    const val DEADLINES = "deadlines"
    const val SETTINGS = "settings"
}

private val idArg = listOf(navArgument("id") { type = NavType.LongType })

@Composable
fun AppNav(onLockSettingChanged: () -> Unit) {
    val nav = rememberNavController()
    val back: () -> Unit = { nav.popBackStack() }
    NavHost(nav, startDestination = Routes.SPLASH) {
        composable(Routes.SPLASH) {
            SplashScreen { nav.navigate(Routes.DASHBOARD) { popUpTo(Routes.SPLASH) { inclusive = true } } }
        }
        composable(Routes.DASHBOARD) { DashboardScreen(nav) }
        composable(Routes.SCHEDULE) { ScheduleScreen(onBack = back, onOpenCase = { nav.navigate(Routes.case(it)) }) }
        composable(Routes.CASES, arguments = listOf(navArgument("mode") { type = NavType.StringType; defaultValue = "details" })) {
            CasesListScreen(it.arguments?.getString("mode") ?: "details", nav)
        }
        composable(Routes.CASE_EDIT, arguments = idArg) {
            CaseEditScreen(it.arguments!!.getLong("id"), onBack = back)
        }
        composable(Routes.CASE, arguments = idArg) { CaseDetailsScreen(it.arguments!!.getLong("id"), nav) }
        composable(Routes.SESSIONS, arguments = idArg) { SessionLogScreen(it.arguments!!.getLong("id"), back) }
        composable(Routes.DOCS, arguments = idArg) { DocumentsScreen(it.arguments!!.getLong("id"), back) }
        composable(Routes.LEDGER) { LedgerOverviewScreen(back) { id -> nav.navigate(Routes.caseLedger(id)) } }
        composable(Routes.CASE_LEDGER, arguments = idArg) { CaseLedgerScreen(it.arguments!!.getLong("id"), back) }
        composable(Routes.INHERITANCE) { InheritanceScreen(back) }
        composable(Routes.DEADLINES) { DeadlineScreen(back) }
        composable(Routes.SETTINGS) { SettingsScreen(back, onLockSettingChanged) }
    }
}
