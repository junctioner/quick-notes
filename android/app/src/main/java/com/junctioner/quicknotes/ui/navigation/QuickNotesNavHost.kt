package com.junctioner.quicknotes.ui.navigation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.List
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import com.junctioner.quicknotes.ui.screen.NoteListScreen
import com.junctioner.quicknotes.ui.screen.RecordScreen
import com.junctioner.quicknotes.ui.screen.SettingsScreen

@Composable
fun QuickNotesNavHost(
    navController: NavHostController,
    modifier: Modifier = Modifier,
    onSavePlaceholder: () -> Unit
) {
    NavHost(
        navController = navController,
        startDestination = NoteDestination.Record.route,
        modifier = modifier
    ) {
        composable(NoteDestination.Record.route) {
            RecordScreen(onSave = onSavePlaceholder)
        }
        composable(NoteDestination.List.route) {
            NoteListScreen()
        }
        composable(NoteDestination.Settings.route) {
            SettingsScreen()
        }
    }
}

@Composable
fun QuickNotesNavigationBar(
    currentRoute: String?,
    onNavigate: (String) -> Unit
) {
    NavigationBar {
        NavigationBarItem(
            selected = currentRoute == NoteDestination.Record.route,
            onClick = { onNavigate(NoteDestination.Record.route) },
            icon = {
                Icon(
                    imageVector = Icons.Outlined.Description,
                    contentDescription = null
                )
            },
            label = { Text("记录") }
        )
        NavigationBarItem(
            selected = currentRoute == NoteDestination.List.route,
            onClick = { onNavigate(NoteDestination.List.route) },
            icon = {
                Icon(
                    imageVector = Icons.Outlined.List,
                    contentDescription = null
                )
            },
            label = { Text("列表") }
        )
    }
}
