package com.talha.messmanager.util

import android.content.Context

/** Mess name ar manager name phone e save thake, user nijer input dibe */
class ReportPrefs(context: Context) {
    private val sp = context.getSharedPreferences("report_prefs", Context.MODE_PRIVATE)

    var messName: String
        get() = sp.getString("mess_name", "") ?: ""
        set(v) { sp.edit().putString("mess_name", v).apply() }

    var managerName: String
        get() = sp.getString("manager_name", "") ?: ""
        set(v) { sp.edit().putString("manager_name", v).apply() }
}
