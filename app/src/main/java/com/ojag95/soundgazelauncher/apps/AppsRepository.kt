package com.ojag95.soundgazelauncher.apps

import android.content.ActivityNotFoundException
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.pm.LauncherApps
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.os.Process
import android.os.UserHandle
import android.os.UserManager
import android.provider.Settings
import android.util.Log
import androidx.annotation.MainThread
import androidx.compose.ui.graphics.asImageBitmap
import androidx.core.graphics.drawable.toBitmap
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.Collator
import java.util.concurrent.ConcurrentHashMap

object AppsRepository {

    private const val TAG = "AppsRepository"
    private const val ICON_SIZE_DP = 56

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private val _apps = MutableStateFlow<List<AppInfo>>(emptyList())
    val apps: StateFlow<List<AppInfo>> = _apps.asStateFlow()

    private var appContext: Context? = null
    private var launcherApps: LauncherApps? = null
    private var loadJob: Job? = null

    private val cache = ConcurrentHashMap<String, AppInfo>()

    private val packageCallback = object : LauncherApps.Callback() {
        override fun onPackageRemoved(packageName: String, user: UserHandle) {
            evictPackage(packageName)
            reload()
        }
        override fun onPackageAdded(packageName: String, user: UserHandle) = reload()
        override fun onPackageChanged(packageName: String, user: UserHandle) {
            evictPackage(packageName)
            reload()
        }
        override fun onPackagesAvailable(p: Array<out String>, u: UserHandle, r: Boolean) = reload()
        override fun onPackagesUnavailable(p: Array<out String>, u: UserHandle, r: Boolean) {
            p.forEach(::evictPackage)
            reload()
        }
    }

    private fun evictPackage(packageName: String) {
        val prefix = "$packageName/"
        cache.keys.removeIf { it.startsWith(prefix) }
    }

    @MainThread
    fun init(context: Context) {
        if (launcherApps != null) return
        val ctx = context.applicationContext
        appContext = ctx
        launcherApps = ctx.getSystemService(LauncherApps::class.java)?.also {
            it.registerCallback(packageCallback, Handler(Looper.getMainLooper()))
        }
        reload()
    }

    fun reload() {
        loadJob?.cancel()
        loadJob = scope.launch {
            _apps.value = withContext(Dispatchers.Default) { queryApps() }
        }
    }

    fun find(component: ComponentName?): AppInfo? =
        component?.let { c -> _apps.value.firstOrNull { it.component == c } }

    fun launch(context: Context, component: ComponentName): Boolean {
        val app = find(component)
        return try {
            val la = launcherApps
            if (app != null && la != null) {
                la.startMainActivity(app.component, app.user, null, null)
            } else {
                context.startActivity(
                    Intent(Intent.ACTION_MAIN)
                        .addCategory(Intent.CATEGORY_LAUNCHER)
                        .setComponent(component)
                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED)
                )
            }
            true
        } catch (e: ActivityNotFoundException) {
            Log.w(TAG, "No se encontró $component", e)
            false
        } catch (e: SecurityException) {
            Log.w(TAG, "Sin permiso para lanzar $component", e)
            false
        }
    }

    fun launch(context: Context, app: AppInfo): Boolean = launch(context, app.component)

    fun launchPackage(context: Context, packageName: String): Boolean {
        val component = _apps.value.firstOrNull { it.packageName == packageName }?.component
            ?: context.packageManager.getLaunchIntentForPackage(packageName)?.component
            ?: return false
        return launch(context, component)
    }

    fun openAppInfo(context: Context, packageName: String): Boolean =
        startPackageIntent(
            context,
            Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", packageName, null)),
        )

    fun uninstall(context: Context, packageName: String): Boolean =
        startPackageIntent(
            context,
            Intent(Intent.ACTION_DELETE, Uri.fromParts("package", packageName, null)),
        )

    private fun startPackageIntent(context: Context, intent: Intent): Boolean = try {
        context.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        true
    } catch (e: ActivityNotFoundException) {
        Log.w(TAG, "No se pudo abrir ${intent.action}", e)
        false
    }

    private suspend fun queryApps(): List<AppInfo> = coroutineScope {
        val ctx = appContext ?: return@coroutineScope emptyList()
        val la = launcherApps ?: return@coroutineScope emptyList()
        val metrics = ctx.resources.displayMetrics
        val iconPx = (ICON_SIZE_DP * metrics.density).toInt()
        val users = ctx.getSystemService(UserManager::class.java)?.userProfiles
            ?: listOf(Process.myUserHandle())

        val activities = users.flatMap { user -> la.getActivityList(null, user) }
            .filter { it.componentName.packageName != ctx.packageName }

        val loaded = activities.map { info ->
            async(Dispatchers.Default) {
                val id = "${info.componentName.packageName}/${info.componentName.className}#${info.user.hashCode()}"
                cache[id] ?: runCatching {
                    AppInfo(
                        label = info.label.toString(),
                        component = info.componentName,
                        user = info.user,
                        icon = info.getBadgedIcon(metrics.densityDpi)
                            .toBitmap(iconPx, iconPx)
                            .asImageBitmap(),
                        canUninstall = (info.applicationInfo.flags and ApplicationInfo.FLAG_SYSTEM) == 0,
                        id = id,
                    ).also { cache[id] = it }
                }.getOrNull()
            }
        }.awaitAll().filterNotNull()

        val collator = Collator.getInstance()
        loaded.sortedWith { a, b -> collator.compare(a.label, b.label) }
    }
}
