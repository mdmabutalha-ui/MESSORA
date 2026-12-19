package com.talha.messmanager.ui.screens

import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.talha.messmanager.data.entity.GuestMeal
import com.talha.messmanager.data.entity.MealSession
import com.talha.messmanager.data.entity.Member
import com.talha.messmanager.domain.BalanceStatus
import com.talha.messmanager.domain.MemberSettlement
import com.talha.messmanager.domain.MessSummary
import com.talha.messmanager.ui.MessViewModel
import com.talha.messmanager.ui.theme.ErrorRed
import com.talha.messmanager.ui.theme.GlassCard
import com.talha.messmanager.ui.theme.SuccessGreen
import com.talha.messmanager.util.DateRange
import com.talha.messmanager.util.DateUtils
import com.talha.messmanager.util.count
import com.talha.messmanager.util.money
import kotlin.math.abs

@Composable
fun ReportsScreen(vm: MessViewModel) {
    val summary by vm.summary.collectAsStateWithLifecycle()
    val range by vm.range.collectAsStateWithLifecycle()
    val s = summary
    val isAll = range.start == null
    val context = LocalContext.current
    val label = reportRangeLabel(range)
    val members by vm.members.collectAsStateWithLifecycle()
    val allGuests by vm.guestMeals.collectAsStateWithLifecycle()
    val rs = range.start
    val re = range.end
    val guestsInRange = allGuests.filter {
        (rs == null || it.date >= rs) && (re == null || it.date <= re)
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize().statusBarsPadding(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Text(
                "Reports",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground
            )
        }
        item { Text(label, color = MaterialTheme.colorScheme.onSurfaceVariant) }
        item {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                ReportChip("This Month", !isAll, Modifier.weight(1f)) {
                    vm.setRange(DateRange.currentMonth())
                }
                ReportChip("All Time", isAll, Modifier.weight(1f)) {
                    vm.setRange(DateRange.all())
                }
            }
        }

        if (s == null) {
            item { GlassCard(Modifier.fillMaxWidth()) { Text("Loading...", color = MaterialTheme.colorScheme.onSurface) } }
        } else {
            item { OverviewCard(s) }
            item { PdfExportCard(vm, label, s) }

            if (s.members.isEmpty()) {
                item {
                    GlassCard(Modifier.fillMaxWidth()) {
                        Text("Kono member ba data nai.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
            items(s.members) { ms -> MemberReportCard(ms) }
            if (guestsInRange.isNotEmpty()) {
                item { GuestDetailsCard(guestsInRange, members) }
            }

            if (s.members.isNotEmpty()) {
                item {
                    Button(
                        modifier = Modifier.fillMaxWidth(),
                        onClick = {
                            val send = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(Intent.EXTRA_TEXT, buildReportText(label, s))
                            }
                            context.startActivity(Intent.createChooser(send, "Share report"))
                        }
                    ) { Text("Share Report") }
                }
            }
        }
    }
}

@Composable
private fun OverviewCard(s: MessSummary) {
    val receivable = s.receivable.sumOf { it.finalBalance }
    val payable = -s.payable.sumOf { it.finalBalance }
    GlassCard(Modifier.fillMaxWidth()) {
        Text(
            "Overview",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface
        )
        Line("Members", s.totalMembers.toString())
        if (s.totalGuestMeals > 0) {
            Line("Member meals", (s.totalMeals - s.totalGuestMeals).coerceAtLeast(0.0).count())
            Line("Guest meals", s.totalGuestMeals.count())
        }
        Line("Total meals", s.totalMeals.count())
        if (s.fixedMeals > 0) Line("Fixed meal", s.fixedMeals.count())
        Line("Meal rate", s.mealRate.money())
        Line("Total bazar", s.totalBazar.money())
        Line("Total deposits", s.totalDeposits.money())
        Line("Other expenses", s.totalOtherExpenses.money())
        Line("Total pabe", receivable.money(), SuccessGreen)
        Line("Total dibe", payable.money(), ErrorRed)
    }
}

@Composable
private fun MemberReportCard(ms: MemberSettlement) {
    val color = when (ms.status) {
        BalanceStatus.RECEIVABLE -> SuccessGreen
        BalanceStatus.PAYABLE -> ErrorRed
        BalanceStatus.SETTLED -> MaterialTheme.colorScheme.onSurfaceVariant
    }
    val result = when (ms.status) {
        BalanceStatus.RECEIVABLE -> "Pabe ${ms.finalBalance.money()}"
        BalanceStatus.PAYABLE -> "Dibe ${abs(ms.finalBalance).money()}"
        BalanceStatus.SETTLED -> "Settled"
    }
    GlassCard(Modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                ms.member.name + if (!ms.member.isActive) " (inactive)" else "",
                modifier = Modifier.weight(1f),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(result, fontWeight = FontWeight.Bold, color = color)
        }
        Line("Own meals (B/L/D)", "${ms.breakfast.count()}/${ms.lunch.count()}/${ms.dinner.count()}")
        if (ms.fixedApplied) {
            Line("Own meals (fixed applied)", (ms.totalMeals - ms.guestMeals).coerceAtLeast(0.0).count())
        }
        if (ms.guestMeals > 0) Line("Guest meals", ms.guestMeals.count())
        Line("Total meals" + if (ms.fixedApplied) " (fixed)" else "", ms.totalMeals.count())
        Line("Meal rate", ms.mealRate.money())
        Line("Food cost", ms.foodCost.money())
        Line("Expense share", ms.expenseShare.money())
        Line("Deposit", ms.deposit.money())
        Line("Opening balance", ms.openingBalance.money())
    }
}

@Composable
private fun Line(label: String, value: String, valueColor: Color = Color.Unspecified) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(
            value,
            fontWeight = FontWeight.SemiBold,
            color = if (valueColor == Color.Unspecified) MaterialTheme.colorScheme.onSurface else valueColor
        )
    }
}

@Composable
private fun ReportChip(label: String, selected: Boolean, modifier: Modifier, onClick: () -> Unit) {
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

private fun reportRangeLabel(r: DateRange): String {
    val st = r.start ?: return "All time"
    val en = r.end ?: return "From ${DateUtils.format(st)}"
    return "${DateUtils.format(st)} - ${DateUtils.format(en)}"
}

private fun buildReportText(label: String, s: MessSummary): String = buildString {
    appendLine("Mess Report ($label)")
    appendLine("Total meals: ${s.totalMeals.count()} | Meal rate: ${s.mealRate.money()}")
    if (s.fixedMeals > 0) appendLine("Fixed meal: ${s.fixedMeals.count()}")
    if (s.totalGuestMeals > 0) appendLine("Guest meals: ${s.totalGuestMeals.count()}")
    appendLine("Bazar: ${s.totalBazar.money()} | Deposits: ${s.totalDeposits.money()}")
    appendLine("Other expenses: ${s.totalOtherExpenses.money()}")
    appendLine()
    s.members.forEach { m ->
        val res = when (m.status) {
            BalanceStatus.RECEIVABLE -> "Pabe ${m.finalBalance.money()}"
            BalanceStatus.PAYABLE -> "Dibe ${abs(m.finalBalance).money()}"
            BalanceStatus.SETTLED -> "Settled"
        }
        appendLine("${m.member.name}: meals ${m.totalMeals.count()}" +
            (if (m.guestMeals > 0) " (incl. guest ${m.guestMeals.count()})" else "") +
            ", food ${m.foodCost.money()}, " +
            "expense ${m.expenseShare.money()}, deposit ${m.deposit.money()} => $res")
    }
}
private fun sessionName(s: MealSession): String = when (s) {
    MealSession.BREAKFAST -> "Breakfast"
    MealSession.LUNCH -> "Lunch"
    MealSession.DINNER -> "Dinner"
}

@Composable
private fun GuestDetailsCard(guests: List<GuestMeal>, members: List<Member>) {
    GlassCard(Modifier.fillMaxWidth()) {
        Text(
            "Guest meal details",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface
        )
        guests.forEach { g ->
            val name = members.firstOrNull { it.id == g.memberId }?.name ?: "Unknown"
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(Modifier.weight(1f)) {
                    Text(
                        "$name - ${sessionName(g.session)}",
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        "${DateUtils.format(g.date)} - ${g.guestCount} guest x ${g.quantity.count()}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Text(
                    g.total.count(),
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        }
    }
}
