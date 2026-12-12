package com.nctb.learn.admin.screens

import androidx.activity.compose.BackHandler
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue

sealed interface Screen {
    data object Dashboard : Screen
    data object Users : Screen
    data object Questions : Screen
    data class QuestionEditor(val id: Long?) : Screen
    data object Cqs : Screen
    data class CqEditor(val id: Long?) : Screen
}

@Composable
fun Console(onSignOut: () -> Unit) {
    var screen by remember { mutableStateOf<Screen>(Screen.Dashboard) }

    BackHandler(enabled = screen != Screen.Dashboard) { screen = Screen.Dashboard }

    when (val current = screen) {
        Screen.Dashboard -> DashboardScreen(
            onOpenUsers = { screen = Screen.Users },
            onOpenQuestions = { screen = Screen.Questions },
            onOpenCqs = { screen = Screen.Cqs },
            onNewQuestion = { screen = Screen.QuestionEditor(null) },
            onNewCq = { screen = Screen.CqEditor(null) },
            onSignOut = onSignOut
        )

        Screen.Users -> UsersScreen(onBack = { screen = Screen.Dashboard })

        Screen.Questions -> QuestionsScreen(
            onBack = { screen = Screen.Dashboard },
            onEdit = { screen = Screen.QuestionEditor(it) },
            onNew = { screen = Screen.QuestionEditor(null) }
        )

        is Screen.QuestionEditor -> QuestionEditorScreen(
            questionId = current.id,
            onBack = { screen = Screen.Questions },
            onDone = { screen = Screen.Questions }
        )

        Screen.Cqs -> CqsScreen(
            onBack = { screen = Screen.Dashboard },
            onEdit = { screen = Screen.CqEditor(it) },
            onNew = { screen = Screen.CqEditor(null) }
        )

        is Screen.CqEditor -> CqEditorScreen(
            cqId = current.id,
            onBack = { screen = Screen.Cqs },
            onDone = { screen = Screen.Cqs }
        )
    }
}
