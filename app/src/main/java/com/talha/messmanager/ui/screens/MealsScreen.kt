package com.talha.messmanager.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.talha.messmanager.data.entity.GuestMeal
import com.talha.messmanager.data.entity.Meal
import com.talha.messmanager.data.entity.MealSession
import com.talha.messmanager.data.entity.Member
import com.talha.messmanager.ui.MessViewModel
import com.talha.messmanager.ui.theme.GlassCard
import com.talha.messmanager.util.DateUtils
import com.talha.messmanager.util.MealRule
import com.talha.messmanager.util.MealRulesStore

// ---------- chhoto helper ----------

private fun Double.plain(): String =
    if (this % 1.0 == 0.0) this.toLong().toString() else this.toString()

private fun MealSession.label(): String = when (this) {
    MealSession.BREAKFAST -> "Breakfast"
    MealSession.LUNCH -> "Lunch"
    MealSession.DINNER -> "Dinner"
}

private fun Meal.valueOf(s: MealSession): Double = when (s) {
    MealSession.BREAKFAST -> breakfast
    MealSession.LUNCH -> lunch
    MealSession.DINNER -> dinner
}

/** Shudhu ei session er value bodlay, baki session ar purono guestMeals ager moto thake */
private fun Meal.withValue(s: MealSession, v: Double): Meal = when (s) {
    MealSession.BREAKFAST -> copy(breakfast = v)
    MealSession.LUNCH -> copy(lunch = v)
    MealSession.DINNER -> copy(dinner = v)
}

private fun MealRule.valueOf(s: MealSession): Double = when (s) {
    MealSession.BREAKFAST -> breakfast
    MealSession.LUNCH -> lunch
    MealSession.DINNER -> dinner
}

// ---------- Screen ----------

@Composable
fun MealsScreen(vm: MessViewModel) {
    val context = LocalContext.current
    val rulesStore = remember { MealRulesStore(context) }
    val members by vm.members.collectAsStateWithLifecycle()

    var date by remember { mutableStateOf(DateUtils.today()) }
    var session by remember { mutableStateOf(MealSession.BREAKFAST) }

    val mealsFlow = remember(date) { vm.mealsFor(date) }
    val guestFlow = remember(date) { vm.guestMealsFor(date) }
    val meals by mealsFlow.collectAsStateWithLifecycle(initialValue = emptyList<Meal>())
    val guests by guestFlow.collectAsStateWithLifecycle(initialValue = emptyList<GuestMeal>())

    val ruleValue = rulesStore.ruleFor(date).valueOf(session)

    // Je member er ei session e age theke meal ache tader ke inactive hole o dekhabo
    val visible = members.filter { m ->
        m.isActive || (meals.firstOrNull { it.memberId == m.id }?.valueOf(session) ?: 0.0) > 0
    }

    var checked by remember(date, session, meals, members) {
        mutableStateOf(
            visible.filter { m ->
                (meals.firstOrNull { it.memberId == m.id }?.valueOf(session) ?: 0.0) > 0
            }.map { it.id }.toSet()
        )
    }

    var showAdd by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf<GuestMeal?>(null) }
    var deleting by remember { mutableStateOf<GuestMeal?>(null) }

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
        Text(
            "Meals",
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onBackground
        )

        // ----- Date -----
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            TextButton(onClick = { date -= 1 }) { Text("<") }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    DateUtils.format(date),
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onBackground
                )
                if (date != DateUtils.today()) {
                    TextButton(onClick = { date = DateUtils.today() }) { Text("Today") }
                }
            }
            TextButton(onClick = { date += 1 }) { Text(">") }
        }

        // ----- Session tabs -----
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            MealSession.values().forEach { s ->
                SessionChip(s.label(), session == s, Modifier.weight(1f)) { session = s }
            }
        }

        // ----- Bulk entry -----
        GlassCard(Modifier.fillMaxWidth()) {
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        session.label(),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = onSurface
                    )
                    Text(
                        "Rule value: ${ruleValue.plain()}",
                        style = MaterialTheme.typography.bodySmall,
                        color = muted
                    )
                }
                val allSelected = visible.isNotEmpty() && visible.all { it.id in checked }
                TextButton(onClick = {
                    checked = if (allSelected) emptySet() else visible.map { it.id }.toSet()
                }) { Text(if (allSelected) "Clear All" else "Select All") }
            }

            if (visible.isEmpty()) {
                Text("Kono active member nai. Age Members tab e member add koro.", color = muted)
            }

            visible.forEach { m ->
                val existing = meals.firstOrNull { it.memberId == m.id }?.valueOf(session) ?: 0.0
                val on = m.id in checked
                val shown = if (!on) "-" else (if (existing > 0) existing else ruleValue).plain()
                Row(
                    Modifier
                        .fillMaxWidth()
                        .clickable {
                            checked = if (on) checked - m.id else checked + m.id
                        },
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Checkbox(checked = on, onCheckedChange = null)
                    Text(
                        m.name,
                        modifier = Modifier
                            .padding(start = 10.dp)
                            .weight(1f),
                        color = onSurface
                    )
                    Text(shown, fontWeight = FontWeight.SemiBold, color = onSurface)
                }
            }

            Button(
                modifier = Modifier.fillMaxWidth(),
                enabled = visible.isNotEmpty(),
                onClick = {
                    val entries = visible.mapNotNull { m ->
                        val ex = meals.firstOrNull { it.memberId == m.id }
                        val on = m.id in checked
                        if (ex == null && !on) return@mapNotNull null
                        val old = ex?.valueOf(session) ?: 0.0
                        // Age save kora value thakle seta-i thakbe, rule shudhu notun entry te
                        val v = if (!on) 0.0 else if (old > 0) old else ruleValue
                        (ex ?: Meal(memberId = m.id, date = date)).withValue(session, v)
                    }
                    if (entries.isNotEmpty()) vm.saveMeals(date, entries)
                }
            ) { Text("Save ${session.label()}") }
        }

        // ----- Guest meals (member er nijosho) -----
        GlassCard(Modifier.fillMaxWidth()) {
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    "Guest meals",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = onSurface
                )
                TextButton(onClick = { showAdd = true }) { Text("+ Add") }
            }
            Text(
                "Je member guest enechhe tar hishabe jog hobe.",
                style = MaterialTheme.typography.bodySmall,
                color = muted
            )

            if (guests.isEmpty()) {
                Text("Ei tarikhe kono guest meal nai.", color = muted)
            }
            guests.forEach { g ->
                val name = members.firstOrNull { it.id == g.memberId }?.name ?: "Unknown"
                Column(Modifier.fillMaxWidth()) {
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(name, fontWeight = FontWeight.SemiBold, color = onSurface)
                        Text(g.total.plain(), fontWeight = FontWeight.SemiBold, color = onSurface)
                    }
                    Text(
                        "${g.session.label()} - ${g.guestCount} guest x ${g.quantity.plain()}",
                        style = MaterialTheme.typography.bodySmall,
                        color = muted
                    )
                    Row {
                        TextButton(onClick = { editing = g }) { Text("Edit") }
                        TextButton(onClick = { deleting = g }) {
                            Text("Delete", color = MaterialTheme.colorScheme.error)
                        }
                    }
                }
            }
        }

        // ----- Daily total -----
        GlassCard(Modifier.fillMaxWidth()) {
            Text(
                "Daily total",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = onSurface
            )
            val sessions = MealSession.values().toList()
            val memberSums = sessions.map { s -> meals.sumOf { it.valueOf(s) } }
            val guestSums = sessions.map { s -> guests.filter { it.session == s }.sumOf { it.total } }
            val totals = memberSums.indices.map { memberSums[it] + guestSums[it] }

            TotalRow("", listOf("B", "L", "D", "Total"), muted, false)
            TotalRow(
                "Members",
                memberSums.map { it.plain() } + memberSums.sum().plain(),
                onSurface, false
            )
            TotalRow(
                "Guests",
                guestSums.map { it.plain() } + guestSums.sum().plain(),
                onSurface, false
            )
            TotalRow(
                "Total",
                totals.map { it.plain() } + totals.sum().plain(),
                onSurface, true
            )
        }
    }

    // ----- Dialogs -----
    if (showAdd || editing != null) {
        val ed = editing
        GuestDialog(
            members = members,
            initial = ed,
            defaultSession = session,
            defaultQty = ruleValue,
            onDismiss = { showAdd = false; editing = null },
            onSave = { memberId, s, count, qty ->
                if (ed == null) {
                    vm.addGuestMeal(memberId, date, s, count, qty)
                } else {
                    vm.updateGuestMeal(
                        ed.copy(memberId = memberId, session = s, guestCount = count, quantity = qty)
                    )
                }
                showAdd = false
                editing = null
            }
        )
    }

    deleting?.let { g ->
        AlertDialog(
            onDismissRequest = { deleting = null },
            title = { Text("Delete guest meal?") },
            text = { Text("${g.session.label()} - ${g.total.plain()} meal muche jabe.") },
            confirmButton = {
                TextButton(onClick = { vm.deleteGuestMeal(g); deleting = null }) {
                    Text("Delete", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = { TextButton(onClick = { deleting = null }) { Text("Cancel") } }
        )
    }
}

// ---------- Guest add/edit dialog ----------

@Composable
private fun GuestDialog(
    members: List<Member>,
    initial: GuestMeal?,
    defaultSession: MealSession,
    defaultQty: Double,
    onDismiss: () -> Unit,
    onSave: (Long, MealSession, Int, Double) -> Unit
) {
    var memberId by remember { mutableStateOf<Long?>(initial?.memberId) }
    var sess by remember { mutableStateOf(initial?.session ?: defaultSession) }
    var count by remember { mutableStateOf(initial?.guestCount?.toString() ?: "1") }
    var qty by remember { mutableStateOf((initial?.quantity ?: defaultQty).plain()) }
    var expanded by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }

    val choices = members.filter { it.isActive || it.id == initial?.memberId }
    val selectedName = members.firstOrNull { it.id == memberId }?.name ?: "Select member"

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "Add guest meal" else "Edit guest meal") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Box {
                    OutlinedButton(
                        onClick = { expanded = true },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text(selectedName) }
                    DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                        choices.forEach { m ->
                            DropdownMenuItem(
                                text = { Text(m.name) },
                                onClick = { memberId = m.id; expanded = false }
                            )
                        }
                    }
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    MealSession.values().forEach { s ->
                        SessionChip(s.label(), sess == s, Modifier.weight(1f)) { sess = s }
                    }
                }
                OutlinedTextField(
                    value = count,
                    onValueChange = { count = it },
                    label = { Text("Guest count") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = qty,
                    onValueChange = { qty = it },
                    label = { Text("Meal per guest (0.5, 1 ...)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.fillMaxWidth()
                )
                error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                val c = count.toIntOrNull()
                val q = qty.toDoubleOrNull()
                val id = memberId
                when {
                    id == null -> error = "Member select koro"
                    c == null || c <= 0 -> error = "Guest count kom pokkhe 1 hote hobe"
                    q == null || !q.isFinite() || q <= 0 -> error = "Meal value 0 er beshi hote hobe"
                    else -> onSave(id, sess, c, q)
                }
            }) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

// ---------- Small UI pieces ----------

@Composable
private fun TotalRow(label: String, cells: List<String>, color: Color, bold: Boolean) {
    val w = if (bold) FontWeight.Bold else FontWeight.Normal
    Row(Modifier.fillMaxWidth()) {
        Text(label, modifier = Modifier.weight(1.5f), color = color, fontWeight = w)
        cells.forEach {
            Text(it, modifier = Modifier.weight(1f), color = color, fontWeight = w)
        }
    }
}

@Composable
private fun SessionChip(label: String, selected: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val primary = MaterialTheme.colorScheme.primary
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(50))
            .background(if (selected) primary else primary.copy(alpha = 0.15f))
            .clickable(onClick = onClick)
            .padding(vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            label,
            fontWeight = FontWeight.SemiBold,
            color = if (selected) Color.White else MaterialTheme.colorScheme.onSurface
        )
    }
}
