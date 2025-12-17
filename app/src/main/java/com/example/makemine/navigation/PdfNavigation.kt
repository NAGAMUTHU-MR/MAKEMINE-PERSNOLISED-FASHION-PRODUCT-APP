package com.example.makemine.navigation

import androidx.compose.runtime.Composable
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import com.example.makemine.ui.pdf.PdfViewerScreen

@Composable
fun PdfNavigation(navController: NavHostController) {
    NavHost(
        navController = navController,
        startDestination = "pdf_viewer/{pdfName}"
    ) {
        composable("pdf_viewer/{pdfName}") { backStackEntry ->
            val pdfName = backStackEntry.arguments?.getString("pdfName") ?: return@composable
            PdfViewerScreen(
                pdfName = pdfName,
                onBack = { navController.popBackStack() }
            )
        }
    }
}
