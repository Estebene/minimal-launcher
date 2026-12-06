package com.este.launcher.data

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.pm.LauncherApps
import android.net.Uri
import android.os.Process
import android.os.UserHandle
import android.os.UserManager
import android.provider.AlarmClock
import android.provider.Settings
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.conflate
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Safely discovers and launches installed apps across personal and work profiles.
 *
 * Every system service interaction is wrapped defensively so OEM quirks, suspended
 * work-profile packages, or uninstalled activities never crash the launcher.
 */
class AppRepository(private val context: Context) {

    private val appContext = context.applicationContext
    private val launcherApps = appContext.getSystemService(Context.LAUNCHER_APPS_SERVICE) as? LauncherApps
    private val userManager = appContext.getSystemService(Context.USER_SERVICE) as? UserManager
    private val myPackageName = appContext.packageName

    /**
     * Emits the current list of installed launchable apps and automatically updates
     * whenever packages are installed, removed, updated, or profile availability changes.
     */
    fun observeInstalledApps(): Flow<List<AppEntry>> = callbackFlow {
        suspend fun emitLatest() {
            trySend(loadInstalledApps())
        }

        // Initial load
        emitLatest()

        val service = launcherApps
        if (service == null) {
            awaitClose { }
            return@callbackFlow
        }

        val callback = object : LauncherApps.Callback() {
            private fun refresh() {
                launch { emitLatest() }
            }

            override fun onPackageRemoved(packageName: String?, user: UserHandle?) = refresh()
            override fun onPackageAdded(packageName: String?, user: UserHandle?) = refresh()
            override fun onPackageChanged(packageName: String?, user: UserHandle?) = refresh()

            override fun onPackagesAvailable(
                packageNames: Array<out String>?,
                user: UserHandle?,
                replacing: Boolean,
            ) = refresh()

            override fun onPackagesUnavailable(
                packageNames: Array<out String>?,
                user: UserHandle?,
                replacing: Boolean,
            ) = refresh()

            override fun onPackagesSuspended(packageNames: Array<out String>?, user: UserHandle?) = refresh()
            override fun onPackagesUnsuspended(packageNames: Array<out String>?, user: UserHandle?) = refresh()
        }

        val registered = runCatching {
            service.registerCallback(callback)
            true
        }.getOrDefault(false)

        awaitClose {
            if (registered) {
                runCatching { service.unregisterCallback(callback) }
            }
        }
    }.conflate()

    suspend fun loadInstalledApps(): List<AppEntry> = withContext(Dispatchers.IO) {
        val service = launcherApps ?: return@withContext loadFallbackApps()
        val um = userManager
        val primaryUser = Process.myUserHandle()

        val profiles: List<UserHandle> = runCatching {
            um?.userProfiles?.takeIf { it.isNotEmpty() } ?: listOf(primaryUser)
        }.getOrDefault(listOf(primaryUser))

        val seenIds = HashSet<String>()
        val results = ArrayList<AppEntry>()

        for (profile in profiles) {
            val serial = runCatching { um?.getSerialNumberForUser(profile) ?: 0L }.getOrDefault(0L)
            val isWork = profile != primaryUser

            val activities = runCatching {
                service.getActivityList(null, profile).orEmpty()
            }.getOrDefault(emptyList())

            for (info in activities) {
                val component = runCatching { info.componentName }.getOrNull() ?: continue
                val pkg = component.packageName
                if (pkg == myPackageName) continue

                val activityName = component.className
                val id = AppEntry.buildId(pkg, activityName, serial)
                if (!seenIds.add(id)) continue

                val label = runCatching {
                    info.label?.toString()?.trim()?.takeIf { it.isNotEmpty() }
                }.getOrNull() ?: pkg

                results.add(
                    AppEntry(
                        id = id,
                        packageName = pkg,
                        activityName = activityName,
                        userSerialNumber = serial,
                        isWorkProfile = isWork,
                        originalLabel = label,
                    )
                )
            }
        }

        results.sortBy { it.originalLabel.lowercase() }
        results
    }

    private fun loadFallbackApps(): List<AppEntry> {
        val pm = appContext.packageManager
        val mainIntent = Intent(Intent.ACTION_MAIN, null).apply {
            addCategory(Intent.CATEGORY_LAUNCHER)
        }
        val resolved = runCatching {
            pm.queryIntentActivities(mainIntent, 0)
        }.getOrDefault(emptyList())

        val seenIds = HashSet<String>()
        return resolved.mapNotNull { info ->
            val activityInfo = info.activityInfo ?: return@mapNotNull null
            val pkg = activityInfo.packageName ?: return@mapNotNull null
            if (pkg == myPackageName) return@mapNotNull null
            val cls = activityInfo.name ?: return@mapNotNull null
            val id = AppEntry.buildId(pkg, cls, 0L)
            if (!seenIds.add(id)) return@mapNotNull null
            val label = runCatching { info.loadLabel(pm)?.toString()?.trim() }
                .getOrNull()
                ?.takeIf { it.isNotEmpty() }
                ?: pkg
            AppEntry(
                id = id,
                packageName = pkg,
                activityName = cls,
                userSerialNumber = 0L,
                isWorkProfile = false,
                originalLabel = label,
            )
        }.sortedBy { it.originalLabel.lowercase() }
    }

    fun launchApp(app: AppEntry): Boolean {
        val service = launcherApps
        if (service != null) {
            val launched = runCatching {
                val userHandle = userManager?.getUserForSerialNumber(app.userSerialNumber)
                    ?: Process.myUserHandle()
                val component = ComponentName(app.packageName, app.activityName)
                service.startMainActivity(component, userHandle, null, null)
                true
            }.getOrDefault(false)
            if (launched) return true
        }

        // Fallback via PackageManager launch intent
        return runCatching {
            val intent = appContext.packageManager.getLaunchIntentForPackage(app.packageName)
                ?: return false
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED)
            appContext.startActivity(intent)
            true
        }.getOrDefault(false)
    }

    fun openAppInfo(app: AppEntry): Boolean {
        val service = launcherApps
        if (service != null) {
            val opened = runCatching {
                val userHandle = userManager?.getUserForSerialNumber(app.userSerialNumber)
                    ?: Process.myUserHandle()
                val component = ComponentName(app.packageName, app.activityName)
                service.startAppDetailsActivity(component, userHandle, null, null)
                true
            }.getOrDefault(false)
            if (opened) return true
        }

        return runCatching {
            val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                data = Uri.fromParts("package", app.packageName, null)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            appContext.startActivity(intent)
            true
        }.getOrDefault(false)
    }

    fun requestUninstall(app: AppEntry): Boolean {
        val isUnremovableSystemApp = runCatching {
            val info = appContext.packageManager.getApplicationInfo(app.packageName, 0)
            val isSystem = (info.flags and ApplicationInfo.FLAG_SYSTEM) != 0
            val isUpdatedSystem = (info.flags and ApplicationInfo.FLAG_UPDATED_SYSTEM_APP) != 0
            isSystem && !isUpdatedSystem
        }.getOrDefault(false)

        if (isUnremovableSystemApp) {
            return openAppInfo(app)
        }

        return runCatching {
            val intent = Intent(Intent.ACTION_DELETE).apply {
                data = Uri.fromParts("package", app.packageName, null)
                userManager?.getUserForSerialNumber(app.userSerialNumber)?.let { user ->
                    putExtra(Intent.EXTRA_USER, user)
                }
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            appContext.startActivity(intent)
            true
        }.getOrDefault(false)
    }

    fun openClockApp(): Boolean {
        return runCatching {
            val intent = Intent(AlarmClock.ACTION_SHOW_ALARMS).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            appContext.startActivity(intent)
            true
        }.getOrDefault(false)
    }

    fun openCalendarApp(): Boolean {
        return runCatching {
            val intent = Intent(Intent.ACTION_MAIN).apply {
                addCategory(Intent.CATEGORY_APP_CALENDAR)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            appContext.startActivity(intent)
            true
        }.getOrDefault(false)
    }

    fun openDefaultHomeSettings(): Boolean {
        return runCatching {
            val intent = Intent(Settings.ACTION_HOME_SETTINGS).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            appContext.startActivity(intent)
            true
        }.getOrDefault(false)
    }
}
