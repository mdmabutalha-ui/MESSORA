package com.talha.messmanager.ui.screens

import android.content.Intent
import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.core.content.FileProvider
import com.talha.messmanager.domain.MessSummary
import com.talha.messmanager.ui.theme.GlassCard
import com.talha.messmanager.util.PdfReportGenerator
import com.talha.messmanager.util.ReportInfo
import com.talha.messmanager.util.ReportPrefs

@Composable
fun PdfExportCard(periodLabel: String, summary: MessSummary) {
    val context = LocalContext.current
    val prefs = remember { ReportPrefs(context) }
    var messName by remember { mutableStateOf(prefs.messName) }
    var manager by remember { mutableStateOf(prefs.managerName) }

    GlassCard(Modifier.fillMaxWidth()) {
        Text(
            "PDF Report",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface
        )
        OutlinedTextField(
            value = messName,
            onValueChange = { messName = it; prefs.messName = it },
            label = { Text("Mess name") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        OutlinedTextField(
            value = manager,
            onValueChange = { manager = it; prefs.managerName = it },
            label = { Text("Manager name") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        Button(
            modifier = Modifier.fillMaxWidth(),
            onClick = {
                try {
                    val file = PdfReportGenerator.generate(
                        context, ReportInfo(messName, manager, periodLabel), summary
                    )
                    val uri = FileProvider.getUriForFile(
                        context, "${context.packageName}.fileprovider", file
                    )
                    val send = Intent(Intent.ACTION_SEND).apply {
                        type = "application/pdf"
                        putExtra(Intent.EXTRA_STREAM, uri)
                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    }
                    context.startActivity(Intent.createChooser(send, "Mess report PDF"))
                } catch (e: Exception) {
                    Toast.makeText(context, "PDF error: ${e.message}", Toast.LENGTH_LONG).show()
                }
            }
        ) { Text("Export PDF") }
    }
}
