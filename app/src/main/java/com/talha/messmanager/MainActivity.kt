package com.talha.messmanager

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.talha.messmanager.ui.MessViewModel
import com.talha.messmanager.ui.navigation.MessManagerRoot
import com.talha.messmanager.ui.theme.MessTheme
import com.talha.messmanager.util.ReportPrefs

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT))

        val repo = (application as MessApplication).repository

        setContent {
            MessTheme(darkTheme = true) {
                val vm: MessViewModel = viewModel(
                    factory = viewModelFactory {
                        initializer {
                            MessViewModel(repo, ReportPrefs(applicationContext).fixedMeals)
                        }
                    }
                )
                MessManagerRoot(vm)
            }
        }
    }
}
