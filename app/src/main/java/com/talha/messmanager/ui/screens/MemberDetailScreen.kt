package com.talha.messmanager.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.talha.messmanager.ui.MessViewModel
import com.talha.messmanager.ui.theme.GlassCard
import com.talha.messmanager.util.DateUtils
import com.talha.messmanager.util.count
import com.talha.messmanager.util.money

@Composable
fun MemberDetailScreen(vm: MessViewModel, memberId: Long, onBack: () -> Unit) {
    val members by vm.members.collectAsStateWithLifecycle()
    val deposits by remember(memberId) { vm.depositsOfMember(memberId) }
        .collectAsStateWithLifecycle(emptyList())
    val meals by remember(memberId) { vm.mealsOfMember(memberId) }
        .collectAsStateWithLifecycle(emptyList())
    var showEdit by remember { mutableStateOf(false) }

    val member = members.firstOrNull { it.id == memberId }
    val onSurface = MaterialTheme.colorScheme.onSurface
    val muted = MaterialTheme.colorScheme.onSurfaceVariant

    LazyColumn(
        modifier = Modifier.fillMaxSize().statusBarsPadding(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                TextButton(onClick = onBack) { Text("< Back") }
                if (member != null) TextButton(onClick = { showEdit = true }) { Text("Edit") }
            }
        }

        if (member == null) {
            item { Text("Member not found", color = muted) }
        } else {
            item {
                Text(
                    member.name,
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground
                )
            }
            item {
                GlassCard(Modifier.fillMaxWidth()) {
                    Text("Phone: ${member.phone ?: "-"}", color = onSurface)
                    Text("Joined: ${DateUtils.format(member.joinDate)}", color = onSurface)
                    Text("Initial balance: ${member.initialBalance.money()}", color = onSurface)
                    Text(
                        "Status: ${if (member.isActive) "Active" else "Inactive"}",
                        color = onSurface
                    )
                }
            }
            item {
                val totalMeals = meals.sumOf { it.breakfast + it.lunch + it.dinner }
                val totalDeposit = deposits.sumOf { it.amount }
                GlassCard(Modifier.fillMaxWidth()) {
                    Text("Total meals: ${totalMeals.count()}", color = onSurface, fontWeight = FontWeight.SemiBold)
                    Text("Total deposits: ${totalDeposit.money()}", color = onSurface, fontWeight = FontWeight.SemiBold)
                }
            }

            item { SectionTitle("Deposits") }
            if (deposits.isEmpty()) item { Text("Kono deposit nai", color = muted) }
            items(deposits) { d ->
                GlassCard(Modifier.fillMaxWidth()) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(DateUtils.format(d.date), color = muted)
                        Text(d.amount.money(), color = onSurface, fontWeight = FontWeight.Bold)
                    }
                    if (d.description.isNotBlank()) Text(d.description, color = muted)
                }
            }

            item { SectionTitle("Meals") }
            if (meals.isEmpty()) item { Text("Kono meal nai", color = muted) }
            items(meals) { m ->
                GlassCard(Modifier.fillMaxWidth()) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(DateUtils.format(m.date), color = muted)
                        Text(
                            "B ${m.breakfast.count()}  L ${m.lunch.count()}  D ${m.dinner.count()}",
                            color = onSurface
                        )
                    }
                }
            }
        }
    }

    if (showEdit && member != null) {
        MemberDialog(
            initial = member,
            onDismiss = { showEdit = false },
            onSave = { name, phone, balance ->
                vm.updateMember(member.copy(name = name, phone = phone, initialBalance = balance))
            }
        )
    }
}

@Composable
private fun SectionTitle(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.titleLarge,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.onBackground
    )
}
