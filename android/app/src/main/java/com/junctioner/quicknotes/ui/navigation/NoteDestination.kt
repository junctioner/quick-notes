package com.junctioner.quicknotes.ui.navigation

sealed class NoteDestination(val route: String) {
    data object Record : NoteDestination("record")
    data object List : NoteDestination("list")
    data object Settings : NoteDestination("settings")
    data object Detail : NoteDestination("note/{noteId}") {
        fun createRoute(noteId: String): String = "note/$noteId"
    }
}
