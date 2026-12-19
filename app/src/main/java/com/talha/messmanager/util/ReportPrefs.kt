package com.talha.messmanager.util

import android.content.Context

/** Mess name, manager name ar fixed meal phone e save thake */
class ReportPrefs(context: Context) {
    private val sp = context.getSharedPreferences("report_prefs", Context.MODE_PRIVATE)

    var messName: String
        get() = sp.getString("mess_name", "") ?: ""
        set(v) { sp.edit().putString("mess_name", v).apply() }

    var managerName: String
        get() = sp.getString("manager_name", "") ?: ""
        set(v) { sp.edit().putString("manager_name", v).apply() }

    /** 0 mane fixed meal off */
    var fixedMeals: Double
        get() = sp.getFloat("fixed_meals", 0f).toDouble()
        set(v) { sp.edit().putFloat("fixed_meals", v.toFloat()).apply() }
}
