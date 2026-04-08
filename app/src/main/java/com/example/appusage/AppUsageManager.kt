package com.example.appusage

import android.app.AppOpsManager
import android.app.usage.UsageStatsManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Process
import android.provider.Settings
import java.util.Calendar

data class AppUsageInfo(
    val packageName: String,
    val appName: String,
    val usageDurationMillis: Long,
    val firstTimeStamp: Long,
    val lastTimeStamp: Long,
    val lastTimeUsed: Long
)

class AppUsageManager(private val context: Context) {
    
    fun hasUsageStatsPermission(): Boolean {
        val appOps = context.getSystemService(Context.APP_OPS_SERVICE) as AppOpsManager
        val mode = appOps.unsafeCheckOpNoThrow(
            AppOpsManager.OPSTR_GET_USAGE_STATS,
            Process.myUid(),
            context.packageName
        )
        return mode == AppOpsManager.MODE_ALLOWED
    }

    fun requestUsageStatsPermission() {
        val intent = Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS)
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(intent)
    }

    fun getAppUsageStats(): List<AppUsageInfo> {
        val usageStatsManager = context.getSystemService(Context.USAGE_STATS_SERVICE) as UsageStatsManager
        
        val calendar = Calendar.getInstance()
        calendar.set(Calendar.HOUR_OF_DAY, 0)
        calendar.set(Calendar.MINUTE, 0)
        calendar.set(Calendar.SECOND, 0)
        calendar.set(Calendar.MILLISECOND, 0)
        val startTime = calendar.timeInMillis
        val endTime = System.currentTimeMillis()

        val stats = usageStatsManager.queryAndAggregateUsageStats(startTime, endTime)
        val packageManager = context.packageManager
        
        val appUsageList = mutableListOf<AppUsageInfo>()

        if (stats != null) {
            for ((packageName, usageStats) in stats) {
                if (usageStats.totalTimeInForeground > 0) {
                    val appName = try {
                        val applicationInfo = packageManager.getApplicationInfo(packageName, 0)
                        packageManager.getApplicationLabel(applicationInfo).toString()
                    } catch (e: PackageManager.NameNotFoundException) {
                        packageName
                    }
                    
                    appUsageList.add(
                        AppUsageInfo(
                            packageName = packageName,
                            appName = appName,
                            usageDurationMillis = usageStats.totalTimeInForeground,
                            firstTimeStamp = usageStats.firstTimeStamp,
                            lastTimeStamp = usageStats.lastTimeStamp,
                            lastTimeUsed = usageStats.lastTimeUsed
                        )
                    )
                }
            }
        }
        
        return appUsageList.sortedByDescending { it.usageDurationMillis }
    }
}
