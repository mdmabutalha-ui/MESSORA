package com.talha.messmanager.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.talha.messmanager.data.entity.Meal
import com.talha.messmanager.ui.MessViewModel
import com.talha.messmanager.ui.theme.GlassCard
import com.talha.messmanager.util.DateUtils
import com.talha.messmanager.util.count

private data class MealInput(
    val b: Double = 0.0,
    val l: Double = 0.0,
    val d: Double = 0.0,
    val g: Double = 0.0
)

@Composable
fun MealsScreen(vm: MessViewModel) {
    val members by vm.members.collectAsStateWithLifecycle()
    var date by rememberSaveable { mutableStateOf(DateUtils.today()) }
    val saved by remember(date) { vm.mealsFor(date) }.collectAsStateWithLifecycle(emptyList())

    val active = members.filter { it.isActive }
    val inputs = remember(date, saved) {
        mutableStateMapOf<Long, MealInput>().apply {
            saved.forEach {
                put(it.memberId, MealInput(it.breakfast, it.lunch, it.dinner, it.guestMeals))
            }
        }
    }
    val onSurface = MaterialTheme.colorScheme.onSurface
    val muted = MaterialTheme.colorScheme.onSurfaceVariant

    LazyColumn(
        modifier = Modifier.fillMaxSize().statusBarsPadding(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Text(
                "Meal Management",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground
            )
        }
        item {
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(onClick = { date -= 1 }) { Text("<") }
                Text(DateUtils.format(date), color = onSurface, fontWeight = FontWeight.SemiBold)
                TextButton(onClick = { date += 1 }) { Text(">") }
                TextButton(onClick = { date = DateUtils.today() }) { Text("Today") }
            }
        }

        if (active.isEmpty()) {
            item {
                GlassCard(Modifier.fillMaxWidth()) {
                    Text("Age Members tab e active member add koro.", color = muted)
                }
            }
        }

        items(active) { m ->
            val v = inputs[m.id] ?: MealInput()
            GlassCard(Modifier.fillMaxWidth()) {
                Text(m.name, color = onSurface, fontWeight = FontWeight.SemiBold)
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Stepper("Breakfast", v.b, Modifier.weight(1f)) { inputs[m.id] = v.copy(b = it) }
                    Stepper("Lunch", v.l, Modifier.weight(1f)) { inputs[m.id] = v.copy(l = it) }
                    Stepper("Dinner", v.d, Modifier.weight(1f)) { inputs[m.id] = v.copy(d = it) }
                }
                Stepper("Guest meal (optional)", v.g, Modifier.fillMaxWidth()) {
                    inputs[m.id] = v.copy(g = it)
                }
            }
        }

        if (active.isNotEmpty()) {
            item {
                Button(
                    modifier = Modifier.fillMaxWidth(),
                    onClick = {
                        val entries = active.filter { inputs.containsKey(it.id) }.map { m ->
                            val i = inputs.getValue(m.id)
                            val old = saved.firstOrNull { it.memberId == m.id }
                            old?.copy(
                                breakfast = i.b, lunch = i.l, dinner = i.d, guestMeals = i.g
                            ) ?: Meal(
                                memberId = m.id, date = date,
                                breakfast = i.b, lunch = i.l, dinner = i.d, guestMeals = i.g
                            )
                        }
                        vm.saveMeals(date, entries)
                    }
                ) { Text("Save Meals") }
            }
        }
    }
}

@Composable
private fun Stepper(label: String, value: Double, modifier: Modifier, onChange: (Double) -> Unit) {
    val onSurface = MaterialTheme.colorScheme.onSurface
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(
                onClick = { if (value >= 0.5) onChange(value - 0.5) },
                modifier = Modifier.size(32.dp)
            ) { Icon(Icons.Filled.Remove, contentDescription = "Less", tint = onSurface) }
            Text(
                value.count(),
                color = onSurface,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
                modifier = Modifier.widthIn(min = 24.dp)
            )
            IconButton(
                onClick = { onChange(value + 0.5) },
                modifier = Modifier.size(32.dp)
            ) { Icon(Icons.Filled.Add, contentDescription = "More", tint = onSurface) }
        }
    }
}
