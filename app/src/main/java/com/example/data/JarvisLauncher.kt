package com.example.data

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager

sealed class LaunchResult {
    data class Success(val appName: String, val packageName: String) : LaunchResult()
    data class NotFound(val searchedQuery: String) : LaunchResult()
    data class Error(val errorMessage: String) : LaunchResult()
}

object JarvisLauncher {

    fun findAndLaunchApp(context: Context, fullVoiceCommand: String): LaunchResult {
        val pm = context.packageManager
        
        // Normalize instruction
        val cleanCommand = fullVoiceCommand.lowercase().trim()
        
        // Extract app name query from commands like:
        // "open youtube", "jarvis, open whatsapp please", "launch google maps"
        var parsedQuery = cleanCommand
            .replace("jarvis", "")
            .replace("please", "")
            .replace("open", "")
            .replace("launch", "")
            .replace("start", "")
            .replace("go to", "")
            .replace(",", "")
            .replace(".", "")
            .trim()
            
        if (parsedQuery.isEmpty()) {
            return LaunchResult.Error("The command context lacked a clear target, Sir.")
        }

        // Get list of launcher intents
        val mainIntent = Intent(Intent.ACTION_MAIN, null).apply {
            addCategory(Intent.CATEGORY_LAUNCHER)
        }
        val resolvedInfos = pm.queryIntentActivities(mainIntent, 0)
        
        var bestAppName = ""
        var bestPackageName = ""
        
        // Exact look-up
        for (info in resolvedInfos) {
            val label = info.loadLabel(pm).toString().lowercase()
            if (label == parsedQuery) {
                bestAppName = info.loadLabel(pm).toString()
                bestPackageName = info.activityInfo.packageName
                break
            }
        }
        
        // Substring look-up if no exact match
        if (bestPackageName.isEmpty()) {
            for (info in resolvedInfos) {
                val label = info.loadLabel(pm).toString().lowercase()
                if (label.contains(parsedQuery) || parsedQuery.contains(label)) {
                    bestAppName = info.loadLabel(pm).toString()
                    bestPackageName = info.activityInfo.packageName
                    break
                }
            }
        }

        // Fallback mappings of popular Android targets to be robust
        if (bestPackageName.isEmpty()) {
            val popularMappings = mapOf(
                "youtube" to Pair("YouTube", "com.google.android.youtube"),
                "whatsapp" to Pair("WhatsApp", "com.whatsapp"),
                "gmail" to Pair("Gmail", "com.google.android.gm"),
                "maps" to Pair("Google Maps", "com.google.android.apps.maps"),
                "google maps" to Pair("Google Maps", "com.google.android.apps.maps"),
                "chrome" to Pair("Google Chrome", "com.android.chrome"),
                "settings" to Pair("Settings", "com.android.settings"),
                "facebook" to Pair("Facebook", "com.facebook.katana"),
                "instagram" to Pair("Instagram", "com.instagram.android"),
                "spotify" to Pair("Spotify", "com.spotify.music"),
                "camera" to Pair("Camera", "com.android.camera"),
                "phone" to Pair("Phone", "com.android.phone"),
                "dialer" to Pair("Phone", "com.android.phone"),
                "messages" to Pair("Messages", "com.google.android.apps.messaging"),
                "browser" to Pair("Chrome", "com.android.chrome")
            )
            for ((key, pair) in popularMappings) {
                if (parsedQuery.contains(key) || key.contains(parsedQuery)) {
                    bestAppName = pair.first
                    bestPackageName = pair.second
                    break
                }
            }
        }

        if (bestPackageName.isNotEmpty()) {
            val launchIntent = pm.getLaunchIntentForPackage(bestPackageName)
            if (launchIntent != null) {
                return try {
                    launchIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    context.startActivity(launchIntent)
                    LaunchResult.Success(bestAppName, bestPackageName)
                } catch (e: Exception) {
                    LaunchResult.Error("Unable to initialize task, Sir. Permission restricted for $bestAppName.")
                }
            }
        }

        return LaunchResult.NotFound(parsedQuery)
    }

    /**
     * Helper to list popular launcher shortcuts in the UI so the user can easily test launching.
     */
    fun getInstalledLaunchableApps(context: Context): List<AppShortcut> {
        val pm = context.packageManager
        val mainIntent = Intent(Intent.ACTION_MAIN, null).apply {
            addCategory(Intent.CATEGORY_LAUNCHER)
        }
        val resolvedInfos = pm.queryIntentActivities(mainIntent, 0)
        return resolvedInfos.map { info ->
            AppShortcut(
                name = info.loadLabel(pm).toString(),
                packageName = info.activityInfo.packageName
            )
        }.distinctBy { it.packageName }.take(12)
    }
}

data class AppShortcut(
    val name: String,
    val packageName: String
)
