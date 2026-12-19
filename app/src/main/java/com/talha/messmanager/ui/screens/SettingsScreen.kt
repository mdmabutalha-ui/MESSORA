package com.talha.messmanager.ui.screens

import android.widget.Toast
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.talha.messmanager.ui.theme.GlassCard
import com.talha.messmanager.util.DateUtils
import com.talha.messmanager.util.MealRulesStore
import com.talha.messmanager.util.RuleScope

private fun Double.plain(): String =
    if (this % 1.0 == 0.0) this.toLong().toString() else this.toString()

@Composable
fun SettingsScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val store = remember { MealRulesStore(context) }
    val today = DateUtils.today()
    val initial = remember { store.ruleFor(today) }

    var rules by remember { mutableStateOf(store.all()) }
    var breakfast by remember { mutableStateOf(initial.breakfast.plain()) }
    var lunch by remember { mutableStateOf(initial.lunch.plain()) }
    var dinner by remember { mutableStateOf(initial.dinner.plain()) }
    var scope by remember { mutableStateOf(RuleScope.ENTIRE_MONTH) }
    var error by remember { mutableStateOf<String?>(null) }

    val onSurface = MaterialTheme.colorScheme.onSurface
    val muted = MaterialTheme.colorScheme.onSurfaceVariant

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            TextButton(onClick = onBack) { Text("< Back") }
        }
        Text(
            "Settings",
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onBackground
        )

        GlassCard(Modifier.fillMaxWidth()) {
            Text(
                "Meal Rules",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = onSurface
            )
            Text(
                "Bulk entry te prottek session er ei value auto boshbe. Saved meal purono record bodlabe na.",
                style = MaterialTheme.typography.bodySmall,
                color = muted
            )

            RuleField("Breakfast", breakfast) { breakfast = it }
            RuleField("Lunch", lunch) { lunch = it }
            RuleField("Dinner", dinner) { dinner = it }

            Text("Apply to", color = muted, style = MaterialTheme.typography.labelMedium)
            ScopeOption("Entire this month", scope == RuleScope.ENTIRE_MONTH) {
                scope = RuleScope.ENTIRE_MONTH
            }
            ScopeOption("From today onward", scope == RuleScope.FROM_TODAY) {
                scope = RuleScope.FROM_TODAY
            }

            error?.let { Text(it, color = MaterialTheme.colorScheme.error) }

            Button(
                modifier = Modifier.fillMaxWidth(),
                onClick = {
                    val b = breakfast.toDoubleOrNull()
                    val l = lunch.toDoubleOrNull()
                    val d = dinner.toDoubleOrNull()
                    if (b == null || l == null || d == null || b < 0 || l < 0 || d < 0) {
                        error = "Valid number dao (0 ba tar beshi)"
                    } else {
                        store.save(scope, today, b, l, d)
                        rules = store.all()
                        error = null
                        Toast.makeText(context, "Meal rules saved", Toast.LENGTH_SHORT).show()
                    }
                }
            ) { Text("Save Rules") }
        }

        if (rules.isNotEmpty()) {
            GlassCard(Modifier.fillMaxWidth()) {
                Text(
                    "Rule history",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = onSurface
                )
                rules.sortedByDescending { it.effectiveFrom }.forEach { r ->
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("From ${DateUtils.format(r.effectiveFrom)}", color = muted)
                        Text(
                            "B ${r.breakfast.plain()}  L ${r.lunch.plain()}  D ${r.dinner.plain()}",
                            color = onSurface,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun RuleField(label: String, value: String, onChange: (String) -> Unit) {
    OutlinedTextField(
        value = value,
        onValueChange = onChange,
        label = { Text(label) },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
        modifier = Modifier.fillMaxWidth()
    )
}

@Composable
private fun ScopeOption(label: String, selected: Boolean, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clickable(onClick = onClick),
        verticalAlignment = Alignment.CenterVertically
    ) {
        RadioButton(selected = selected, onClick = null)
        Text(label, modifier = Modifier.padding(start = 8.dp), color = MaterialTheme.colorScheme.onSurface)
    }
}
