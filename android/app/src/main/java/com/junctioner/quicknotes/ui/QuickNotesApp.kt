package com.junctioner.quicknotes.ui

import android.app.Application
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.junctioner.quicknotes.ui.navigation.NoteDestination
import com.junctioner.quicknotes.ui.navigation.QuickNotesNavHost
import com.junctioner.quicknotes.ui.navigation.QuickNotesNavigationBar
import com.junctioner.quicknotes.viewmodel.NotesViewModel
import com.junctioner.quicknotes.viewmodel.NotesViewModelFactory
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QuickNotesApp() {
    val navController = rememberNavController()
    val backStackEntry = navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry.value?.destination?.route
    val context = LocalContext.current
    val application = context.applicationContext as Application
    val notesViewModel: NotesViewModel = viewModel(
        factory = NotesViewModelFactory(application)
    )
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val isRecordPage = currentRoute == NoteDestination.Record.route
    val isMainTab = isRecordPage || currentRoute == NoteDestination.List.route

    Scaffold(
        topBar = {
            if (!isRecordPage) {
                TopAppBar(
                    title = {
                        Text(
                            when (currentRoute) {
                                NoteDestination.List.route -> "记录列表"
                                NoteDestination.Settings.route -> "配置"
                                NoteDestination.Detail.route -> "记录详情"
                                else -> "随手记"
                            }
                        )
                    },
                    navigationIcon = {
                        if (currentRoute == NoteDestination.Detail.route) {
                            IconButton(onClick = { navController.popBackStack() }) {
                                Icon(
                                    imageVector = Icons.Outlined.ArrowBack,
                                    contentDescription = "返回列表"
                                )
                            }
                        }
                    },
                    actions = {
                        if (isMainTab) {
                            IconButton(
                                onClick = {
                                    navController.navigate(NoteDestination.Settings.route)
                                }
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Settings,
                                    contentDescription = "打开配置"
                                )
                            }
                        }
                    }
                )
            }
        },
        bottomBar = {
            if (isMainTab) {
                QuickNotesNavigationBar(
                    currentRoute = currentRoute,
                    onNavigate = { route ->
                        navController.navigate(route) {
                            popUpTo(NoteDestination.Record.route) {
                                saveState = true
                            }
                            launchSingleTop = true
                            restoreState = true
                        }
                    }
                )
            }
        },
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { innerPadding ->
        QuickNotesNavHost(
            navController = navController,
            viewModel = notesViewModel,
            modifier = Modifier.padding(innerPadding),
            onSaved = {
                scope.launch {
                    snackbarHostState.showSnackbar("已保存到本机")
                }
            },
            onError = { message ->
                scope.launch {
                    snackbarHostState.showSnackbar(message)
                }
            }
        )
    }
}
