package com.example.todo_list

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.todo_list.features.tracker.data.repository.TrackerRepository
import com.example.todo_list.features.tracker.presentation.HabitViewModel
import com.example.todo_list.features.tracker.presentation.MainTrackerScreen
import com.example.todo_list.ui.theme.TodoRojoTheme

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val repository = TrackerRepository(applicationContext)
        val viewModelFactory = HabitViewModel.provideFactory(repository)

        setContent {
            TodoRojoTheme {
                val habitViewModel: HabitViewModel = viewModel(factory = viewModelFactory)
                MainTrackerScreen(viewModel = habitViewModel)
            }
        }
    }
}
