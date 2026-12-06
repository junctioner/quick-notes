package com.junctioner.quicknotes.ui.navigation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.List
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.ui.graphics.Color
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.foundation.layout.height
import androidx.compose.ui.unit.dp
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import com.junctioner.quicknotes.ui.screen.NoteDetailScreen
import com.junctioner.quicknotes.ui.screen.NoteListScreen
import com.junctioner.quicknotes.ui.screen.RecordScreen
import com.junctioner.quicknotes.ui.screen.SettingsScreen
import com.junctioner.quicknotes.viewmodel.NotesViewModel

@Composable
fun QuickNotesNavHost(
    navController: NavHostController,
    viewModel: NotesViewModel,
    modifier: Modifier = Modifier,
    onSaved: () -> Unit,
    onError: (String) -> Unit
) {
    NavHost(
        navController = navController,
        startDestination = NoteDestination.Record.route,
        modifier = modifier
    ) {
        composable(NoteDestination.Record.route) {
            RecordScreen(
                viewModel = viewModel,
                onSaved = onSaved,
                onError = onError
            )
        }
        composable(NoteDestination.List.route) {
            NoteListScreen(
                viewModel = viewModel,
                onOpenNote = { noteId ->
                    navController.navigate(NoteDestination.Detail.createRoute(noteId))
                }
            )
        }
        composable(
            route = NoteDestination.Detail.route,
            arguments = listOf(navArgument("noteId") { type = NavType.StringType })
        ) { entry ->
            val noteId = entry.arguments?.getString("noteId").orEmpty()
            NoteDetailScreen(noteId = noteId, viewModel = viewModel)
        }
        composable(NoteDestination.Settings.route) {
            SettingsScreen(viewModel = viewModel)
        }
    }
}

@Composable
fun QuickNotesNavigationBar(
    currentRoute: String?,
    onNavigate: (String) -> Unit
) {
    NavigationBar(
        modifier = Modifier.height(56.dp),
        containerColor = Color.White,
        contentColor = Color(0xFF397FCB),
        tonalElevation = 0.dp
    ) {
        NavigationBarItem(
            selected = currentRoute == NoteDestination.Record.route,
            colors = NavigationBarItemDefaults.colors(
                selectedIconColor = Color(0xFF397FCB),
                selectedTextColor = Color(0xFF397FCB),
                indicatorColor = Color(0xFFE8F2FC),
                unselectedIconColor = Color(0xFF91A0B1),
                unselectedTextColor = Color(0xFF91A0B1)
            ),
            onClick = { onNavigate(NoteDestination.Record.route) },
            icon = {
                Icon(
                    imageVector = Icons.Outlined.Description,
                    contentDescription = null
                )
            },
            label = null,
            alwaysShowLabel = false
        )
        NavigationBarItem(
            selected = currentRoute == NoteDestination.List.route,
            colors = NavigationBarItemDefaults.colors(
                selectedIconColor = Color(0xFF397FCB),
                selectedTextColor = Color(0xFF397FCB),
                indicatorColor = Color(0xFFE8F2FC),
                unselectedIconColor = Color(0xFF91A0B1),
                unselectedTextColor = Color(0xFF91A0B1)
            ),
            onClick = { onNavigate(NoteDestination.List.route) },
            icon = {
                Icon(
                    imageVector = Icons.Outlined.List,
                    contentDescription = null
                )
            },
            label = null,
            alwaysShowLabel = false
        )
    }
}
