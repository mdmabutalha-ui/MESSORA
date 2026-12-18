package com.talha.messmanager.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.talha.messmanager.data.entity.*
import com.talha.messmanager.ui.MessViewModel
import com.talha.messmanager.ui.theme.GlassCard
import com.talha.messmanager.util.DateUtils
import com.talha.messmanager.util.money

private sealed interface TxDialog {
    data object AddBazar : TxDialog
    data class EditBazar(val item: Bazar) : TxDialog
    data object AddDeposit : TxDialog
    data class EditDeposit(val item: Deposit) : TxDialog
    data object AddExpense : TxDialog
    data class EditExpense(val item: Expense) : TxDialog
}

@Composable
fun TransactionsScreen(vm: MessViewModel) {
    val members by vm.members.collectAsStateWithLifecycle()
    val bazars by vm.bazars.collectAsStateWithLifecycle()
    val deposits by vm.deposits.collectAsStateWithLifecycle()
    val expenses by vm.expenses.collectAsStateWithLifecycle()

    var tab by rememberSaveable { mutableStateOf(0) }
    var dialog by remember { mutableStateOf<TxDialog?>(null) }
    val titles = listOf("Bazar", "Deposit", "Expense")
    val muted = MaterialTheme.colorScheme.onSurfaceVariant

    fun memberName(id: Long?) = members.firstOrNull { it.id == id }?.name ?: "Unknown"

    Box(Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.fillMaxSize().statusBarsPadding(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item {
                Text(
                    "Transactions",
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground
                )
            }
            item {
                TabRow(
                    selectedTabIndex = tab,
                    containerColor = Color.Transparent,
                    contentColor = MaterialTheme.colorScheme.onBackground
                ) {
                    titles.forEachIndexed { i, t ->
                        Tab(selected = tab == i, onClick = { tab = i }, text = { Text(t) })
                    }
                }
            }

            when (tab) {
                0 -> {
                    item { TotalCard("Total Bazar", bazars.sumOf { it.amount }) }
                    if (bazars.isEmpty()) item { Text("Kono bazar nai", color = muted) }
                    items(bazars.sortedByDescending { it.date }) { b ->
                        TxRow(
                            title = b.description.ifBlank { "Bazar" },
                            subtitle = DateUtils.format(b.date),
                            amount = b.amount
                        ) { dialog = TxDialog.EditBazar(b) }
                    }
                }
                1 -> {
                    item { TotalCard("Total Deposits", deposits.sumOf { it.amount }) }
                    if (deposits.isEmpty()) item { Text("Kono deposit nai", color = muted) }
                    items(deposits.sortedByDescending { it.date }) { d ->
                        TxRow(
                            title = memberName(d.memberId),
                            subtitle = DateUtils.format(d.date) +
                                if (d.description.isNotBlank()) "  -  ${d.description}" else "",
                            amount = d.amount
                        ) { dialog = TxDialog.EditDeposit(d) }
                    }
                }
                else -> {
                    item { TotalCard("Total Expenses", expenses.sumOf { it.amount }) }
                    if (expenses.isEmpty()) item { Text("Kono expense nai", color = muted) }
                    items(expenses.sortedByDescending { it.date }) { e ->
                        val who = if (e.allocation == AllocationMethod.INDIVIDUAL)
                            "  -  ${memberName(e.memberId)}" else ""
                        TxRow(
                            title = e.title,
                            subtitle = DateUtils.format(e.date) + "  -  " + e.allocation.name + who,
                            amount = e.amount
                        ) { dialog = TxDialog.EditExpense(e) }
                    }
                }
            }
        }

        FloatingActionButton(
            onClick = {
                dialog = when (tab) {
                    0 -> TxDialog.AddBazar
                    1 -> TxDialog.AddDeposit
                    else -> TxDialog.AddExpense
                }
            },
            modifier = Modifier.align(Alignment.BottomEnd).padding(16.dp)
        ) { Icon(Icons.Filled.Add, contentDescription = "Add") }
    }

    val close = { dialog = null }
    when (val d = dialog) {
        null -> {}
        TxDialog.AddBazar -> BazarDialog(null, close, { date, amt, desc ->
            vm.addBazar(date, amt, desc)
        }, null)
        is TxDialog.EditBazar -> BazarDialog(d.item, close, { date, amt, desc ->
            vm.updateBazar(d.item.copy(date = date, amount = amt, description = desc))
        }, { vm.deleteBazar(d.item) })

        TxDialog.AddDeposit -> DepositDialog(members, null, close, { mid, date, amt, desc ->
            vm.addDeposit(mid, date, amt, desc)
        }, null)
        is TxDialog.EditDeposit -> DepositDialog(members, d.item, close, { mid, date, amt, desc ->
            vm.updateDeposit(d.item.copy(memberId = mid, date = date, amount = amt, description = desc))
        }, { vm.deleteDeposit(d.item) })

        TxDialog.AddExpense -> ExpenseDialog(members, null, close, { t, amt, desc, alloc, mid, date ->
            vm.addExpense(
                Expense(
                    title = t, amount = amt, description = desc,
                    allocation = alloc, memberId = mid, date = date
                )
            )
        }, null)
        is TxDialog.EditExpense -> ExpenseDialog(members, d.item, close, { t, amt, desc, alloc, mid, date ->
            vm.updateExpense(
                d.item.copy(
                    title = t, amount = amt, description = desc,
                    allocation = alloc, memberId = mid, date = date
                )
            )
        }, { vm.deleteExpense(d.item) })
    }
}

// ---------------- Small UI pieces ----------------

@Composable
private fun TotalCard(label: String, total: Double) {
    GlassCard(Modifier.fillMaxWidth()) {
        Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(
            total.money(),
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

@Composable
private fun TxRow(title: String, subtitle: String, amount: Double, onClick: () -> Unit) {
    GlassCard(Modifier.fillMaxWidth(), onClick = onClick) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(title, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurface)
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Text(amount.money(), fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
        }
    }
}

@Composable
private fun DateRow(date: Long, onChange: (Long) -> Unit) {
    Row(
        Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        TextButton(onClick = { onChange(date - 1) }) { Text("<") }
        Text(DateUtils.format(date), fontWeight = FontWeight.SemiBold)
        TextButton(onClick = { onChange(date + 1) }) { Text(">") }
    }
}

@Composable
private fun AmountField(value: String, onChange: (String) -> Unit) {
    OutlinedTextField(
        value = value, onValueChange = onChange,
        label = { Text("Amount") }, singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal)
    )
}

@Composable
private fun MemberPicker(members: List<Member>, selectedId: Long?, onSelect: (Long) -> Unit) {
    var open by remember { mutableStateOf(false) }
    Box {
        OutlinedButton(onClick = { open = true }) {
            Text(members.firstOrNull { it.id == selectedId }?.name ?: "Select member")
        }
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            members.forEach { m ->
                DropdownMenuItem(
                    text = { Text(m.name) },
                    onClick = { onSelect(m.id); open = false }
                )
            }
        }
    }
}

@Composable
private fun AllocationPicker(selected: AllocationMethod, onSelect: (AllocationMethod) -> Unit) {
    var open by remember { mutableStateOf(false) }
    Box {
        OutlinedButton(onClick = { open = true }) { Text("Split: ${selected.name}") }
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            AllocationMethod.values().forEach { a ->
                DropdownMenuItem(
                    text = { Text(a.name) },
                    onClick = { onSelect(a); open = false }
                )
            }
        }
    }
}

@Composable
private fun DialogFrame(
    title: String,
    error: String?,
    onDismiss: () -> Unit,
    onDelete: (() -> Unit)?,
    onConfirm: () -> Unit,
    content: @Composable ColumnScope.() -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                content()
                error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            }
        },
        confirmButton = { TextButton(onClick = onConfirm) { Text("Save") } },
        dismissButton = {
            Row {
                if (onDelete != null) {
                    TextButton(onClick = { onDelete(); onDismiss() }) {
                        Text("Delete", color = MaterialTheme.colorScheme.error)
                    }
                }
                TextButton(onClick = onDismiss) { Text("Cancel") }
            }
        }
    )
}

// ---------------- Dialogs ----------------

@Composable
private fun BazarDialog(
    initial: Bazar?,
    onDismiss: () -> Unit,
    onSave: (Long, Double, String) -> Unit,
    onDelete: (() -> Unit)?
) {
    var date by remember { mutableStateOf(initial?.date ?: DateUtils.today()) }
    var amount by remember { mutableStateOf(initial?.amount?.toString() ?: "") }
    var desc by remember { mutableStateOf(initial?.description ?: "") }
    var error by remember { mutableStateOf<String?>(null) }

    DialogFrame(
        title = if (initial == null) "Add Bazar" else "Edit Bazar",
        error = error, onDismiss = onDismiss, onDelete = onDelete,
        onConfirm = {
            val a = amount.toDoubleOrNull()
            if (a == null || a <= 0) error = "Amount must be greater than 0"
            else { onSave(date, a, desc); onDismiss() }
        }
    ) {
        DateRow(date) { date = it }
        AmountField(amount) { amount = it }
        OutlinedTextField(desc, { desc = it }, label = { Text("Description") })
    }
}

@Composable
private fun DepositDialog(
    members: List<Member>,
    initial: Deposit?,
    onDismiss: () -> Unit,
    onSave: (Long, Long, Double, String) -> Unit,
    onDelete: (() -> Unit)?
) {
    var memberId by remember { mutableStateOf(initial?.memberId) }
    var date by remember { mutableStateOf(initial?.date ?: DateUtils.today()) }
    var amount by remember { mutableStateOf(initial?.amount?.toString() ?: "") }
    var desc by remember { mutableStateOf(initial?.description ?: "") }
    var error by remember { mutableStateOf<String?>(null) }

    DialogFrame(
        title = if (initial == null) "Add Deposit" else "Edit Deposit",
        error = error, onDismiss = onDismiss, onDelete = onDelete,
        onConfirm = {
            val a = amount.toDoubleOrNull()
            val mid = memberId
            when {
                mid == null -> error = "Please select a member"
                a == null || a <= 0 -> error = "Amount must be greater than 0"
                else -> { onSave(mid, date, a, desc); onDismiss() }
            }
        }
    ) {
        MemberPicker(members, memberId) { memberId = it }
        DateRow(date) { date = it }
        AmountField(amount) { amount = it }
        OutlinedTextField(desc, { desc = it }, label = { Text("Note (optional)") })
    }
}

@Composable
private fun ExpenseDialog(
    members: List<Member>,
    initial: Expense?,
    onDismiss: () -> Unit,
    onSave: (String, Double, String, AllocationMethod, Long?, Long) -> Unit,
    onDelete: (() -> Unit)?
) {
    var title by remember { mutableStateOf(initial?.title ?: "") }
    var date by remember { mutableStateOf(initial?.date ?: DateUtils.today()) }
    var amount by remember { mutableStateOf(initial?.amount?.toString() ?: "") }
    var desc by remember { mutableStateOf(initial?.description ?: "") }
    var allocation by remember {
        mutableStateOf(initial?.allocation ?: AllocationMethod.values().first())
    }
    var memberId by remember { mutableStateOf(initial?.memberId) }
    var error by remember { mutableStateOf<String?>(null) }

    DialogFrame(
        title = if (initial == null) "Add Expense" else "Edit Expense",
        error = error, onDismiss = onDismiss, onDelete = onDelete,
        onConfirm = {
            val a = amount.toDoubleOrNull()
            when {
                title.isBlank() -> error = "Title is required"
                a == null || a <= 0 -> error = "Amount must be greater than 0"
                allocation == AllocationMethod.INDIVIDUAL && memberId == null ->
                    error = "Select a member for individual expense"
                else -> {
                    onSave(title, a, desc, allocation, memberId, date)
                    onDismiss()
                }
            }
        }
    ) {
        OutlinedTextField(title, { title = it }, label = { Text("Title") }, singleLine = true)
        DateRow(date) { date = it }
        AmountField(amount) { amount = it }
        AllocationPicker(allocation) { allocation = it }
        if (allocation == AllocationMethod.INDIVIDUAL) {
            MemberPicker(members, memberId) { memberId = it }
        }
        OutlinedTextField(desc, { desc = it }, label = { Text("Note (optional)") })
    }
}
