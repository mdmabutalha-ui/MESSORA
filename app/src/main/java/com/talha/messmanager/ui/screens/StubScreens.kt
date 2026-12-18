package com.talha.messmanager.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.talha.messmanager.ui.MessViewModel
import com.talha.messmanager.ui.theme.GlassCard
import com.talha.messmanager.util.count
import com.talha.messmanager.util.money

/** Temporary screen: Step 3-5 e asol UI diye replace hobe */
@Composable
fun StubScreen(title: String, lines: List<String> = emptyList()) {
    Column(
        modifier = Modifier.fillMaxSize().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            title,
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onBackground
        )
        GlassCard(Modifier.fillMaxWidth()) {
            if (lines.isEmpty()) {
                Text("UI porer step e ashbe", color = MaterialTheme.colorScheme.onSurfaceVariant)
            } else {
                lines.forEach { Text(it, color = MaterialTheme.colorScheme.onSurface) }
            }
        }
    }
}

/** Database + Calculation Engine + ViewModel connect hoyeche kina test korar jonno */
@Composable
fun HomeStub(vm: MessViewModel) {
    val summary by vm.summary.collectAsStateWithLifecycle()
    val s = summary
    StubScreen(
        title = "Mess Manager",
        lines = if (s == null) listOf("Loading...") else listOf(
            "Members: ${s.totalMembers}",
            "Total Meals: ${s.totalMeals.count()}",
            "Meal Rate: ${s.mealRate.money()}",
            "Total Bazar: ${s.totalBazar.money()}",
            "Total Deposits: ${s.totalDeposits.money()}",
            "Other Expenses: ${s.totalOtherExpenses.money()}"
        )
    )
}
