@file:OptIn(ExperimentalTvMaterial3Api::class)

package com.nuvio.tv.launcher

import android.app.role.RoleManager
import android.content.ComponentName
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.LauncherApps
import android.os.Process
import androidx.compose.runtime.withFrameNanos
import kotlinx.coroutines.CancellationException
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.graphics.drawable.toBitmap
import androidx.lifecycle.lifecycleScope
import androidx.tv.material3.Button
import androidx.tv.material3.ExperimentalTvMaterial3Api
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import androidx.tv.material3.darkColorScheme
import com.nuvio.tv.R
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Separate Android HOME surface; the normal launcher icon still opens the streaming app. */
class AdreonHomeActivity : ComponentActivity() {
    private data class TvApp(
        val component: ComponentName,
        val label: String,
        val category: String,
        val icon: ImageBitmap?
    )

    private var apps by mutableStateOf<List<TvApp>>(emptyList())
    private var isDefaultHome by mutableStateOf(false)
    private var isLoading by mutableStateOf(true)
    private var appLoadJob: Job? = null

    private val homeRequest = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) {
        refreshDefaultHome()
        if (!isDefaultHome) {
            Toast.makeText(this, R.string.adreon_launcher_not_selected, Toast.LENGTH_LONG).show()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme(colorScheme = darkColorScheme(
                primary = Color(0xFFD8C7FF),
                onPrimary = Color(0xFF21143D),
                background = Color(0xFF101014),
                onBackground = Color(0xFFF5F3FA)
            )) {
                HomeContent()
            }
        }
    }

    override fun onResume() {
        super.onResume()
        refreshDefaultHome()
        refreshApps()
    }

    private fun refreshDefaultHome() {
        val resolvedHome = runCatching {
            packageManager.resolveActivity(
                Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME),
                PackageManager.MATCH_DEFAULT_ONLY
            )?.activityInfo
        }.getOrNull()
        isDefaultHome = resolvedHome?.packageName == packageName &&
            resolvedHome?.name == AdreonHomeActivity::class.java.name
    }

    private fun chooseDefaultHome() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q && !isDefaultHome) {
            val requested = runCatching {
                val manager = getSystemService(RoleManager::class.java)
                if (manager != null && manager.isRoleAvailable(RoleManager.ROLE_HOME) &&
                    !manager.isRoleHeld(RoleManager.ROLE_HOME)) {
                    homeRequest.launch(manager.createRequestRoleIntent(RoleManager.ROLE_HOME))
                    true
                } else {
                    false
                }
            }.getOrDefault(false)
            if (requested) return
        }
        openHomeSettings()
    }

    private fun openHomeSettings() {
        // A device may expose neither the Home role nor the stock Home settings page.
        // Never clear or disable the manufacturer's launcher; leave the decision with the user.
        if (!tryOpen(Intent(Settings.ACTION_HOME_SETTINGS))) {
            if (!tryOpen(Intent(Settings.ACTION_SETTINGS))) {
                Toast.makeText(this, R.string.adreon_launcher_default_unavailable, Toast.LENGTH_LONG).show()
            } else {
                Toast.makeText(this, R.string.adreon_launcher_find_default, Toast.LENGTH_LONG).show()
            }
        }
    }

    private fun tryOpen(intent: Intent): Boolean = runCatching {
        startActivity(intent)
    }.isSuccess

    private fun openStreaming() {
        val launch = packageManager.getLeanbackLaunchIntentForPackage(packageName)
            ?: packageManager.getLaunchIntentForPackage(packageName)
            ?: Intent(this, com.nuvio.tv.MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        if (!tryOpen(launch)) {
            Toast.makeText(this, R.string.adreon_launcher_open_failed, Toast.LENGTH_LONG).show()
        }
    }

    private fun openApp(app: TvApp) {
        val launch = Intent(Intent.ACTION_MAIN)
            .addCategory(app.category)
            .setComponent(app.component)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED)
        if (!tryOpen(launch)) {
            Toast.makeText(this, R.string.adreon_launcher_open_failed, Toast.LENGTH_LONG).show()
            refreshApps()
        }
    }

    private fun refreshApps() {
        appLoadJob?.cancel()
        appLoadJob = lifecycleScope.launch {
            isLoading = true
            try {
                apps = withContext(Dispatchers.IO) { loadApps() }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                // Keep the previous app list if the package manager is temporarily unavailable.
            } finally {
                isLoading = false
            }
        }
    }

    @Suppress("DEPRECATION")
    private fun loadApps(): List<TvApp> {
        val categories = listOf(Intent.CATEGORY_LEANBACK_LAUNCHER, Intent.CATEGORY_LAUNCHER)
        // Prefer the television-optimized activity when an app has both entry points.
        val byPackage = linkedMapOf<String, TvApp>()
        for (category in categories) {
            val matches = runCatching {
                packageManager.queryIntentActivities(Intent(Intent.ACTION_MAIN).addCategory(category), 0)
            }.getOrDefault(emptyList())
            for (match in matches) {
                val info = match.activityInfo ?: continue
                if (info.packageName == packageName || !info.exported ||
                    !info.enabled || info.packageName in byPackage) continue
                val label = runCatching { match.loadLabel(packageManager).toString() }
                    .getOrDefault(info.packageName).ifBlank { info.packageName }
                val icon = runCatching {
                    match.loadIcon(packageManager).toBitmap(72, 72).asImageBitmap()
                }.getOrNull()
                byPackage[info.packageName] = TvApp(
                    ComponentName(info.packageName, info.name), label, category, icon
                )
            }
        }
        // OEM launchers may expose additional activities through LauncherApps.
        val launcherApps = getSystemService(LauncherApps::class.java)
        val additional = runCatching { launcherApps?.getActivityList(null, Process.myUserHandle()).orEmpty() }
            .getOrDefault(emptyList())
        for (info in additional) {
            val component = info.componentName
            if (component.packageName == packageName || component.packageName in byPackage) continue
            val label = runCatching { info.label.toString() }.getOrDefault(component.packageName)
                .ifBlank { component.packageName }
            val icon = runCatching { info.getIcon(0).toBitmap(72, 72).asImageBitmap() }.getOrNull()
            byPackage[component.packageName] = TvApp(component, label, Intent.CATEGORY_LAUNCHER, icon)
        }
        return byPackage.values.sortedWith(compareBy(String.CASE_INSENSITIVE_ORDER) { it.label })
    }

    @OptIn(ExperimentalTvMaterial3Api::class)
    @Composable
    private fun HomeContent() {
        val firstFocus = remember { FocusRequester() }
        LaunchedEffect(Unit) {
            repeat(2) { withFrameNanos { } }
            runCatching { firstFocus.requestFocus() }
        }
        Column(
            modifier = Modifier.fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .padding(horizontal = 36.dp, vertical = 24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                stringResource(R.string.adreon_launcher_title),
                fontSize = 32.sp, fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground
            )
            Text(
                stringResource(if (isDefaultHome) R.string.adreon_launcher_default_active else R.string.adreon_launcher_preview),
                fontSize = 17.sp, color = Color(0xFFD4D0DE)
            )
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                Button(onClick = ::openStreaming, modifier = Modifier.focusRequester(firstFocus)) {
                    Text(stringResource(R.string.adreon_launcher_streaming), fontSize = 18.sp)
                }
                Button(onClick = ::chooseDefaultHome) {
                    Text(stringResource(if (isDefaultHome) R.string.adreon_launcher_change_default else R.string.adreon_launcher_make_default), fontSize = 18.sp)
                }
                Button(onClick = {
                    if (!tryOpen(Intent(Settings.ACTION_SETTINGS))) {
                        Toast.makeText(this@AdreonHomeActivity, R.string.adreon_launcher_open_failed, Toast.LENGTH_LONG).show()
                    }
                }) {
                    Text(stringResource(R.string.adreon_launcher_tv_settings), fontSize = 18.sp)
                }
            }
            Text(stringResource(R.string.adreon_launcher_apps), fontSize = 23.sp,
                fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onBackground)
            if (apps.isEmpty()) {
                Text(
                    stringResource(if (isLoading) R.string.adreon_launcher_loading else R.string.adreon_launcher_no_apps),
                    color = MaterialTheme.colorScheme.onBackground
                )
                if (!isLoading) {
                    Button(onClick = ::refreshApps) { Text(stringResource(R.string.adreon_launcher_refresh)) }
                }
            }
            LazyVerticalGrid(
                columns = GridCells.Adaptive(160.dp),
                modifier = Modifier.weight(1f).fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
                contentPadding = PaddingValues(8.dp)
            ) {
                items(apps, key = { it.component.flattenToString() }) { app ->
                    Button(
                        onClick = { openApp(app) },
                        modifier = Modifier.fillMaxWidth().height(116.dp)
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                            app.icon?.let { icon ->
                                Image(icon, contentDescription = null, modifier = Modifier.size(45.dp))
                                Spacer(Modifier.height(6.dp))
                            }
                            Text(app.label, textAlign = TextAlign.Center, fontSize = 16.sp,
                                maxLines = 2, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            }
        }
    }
}
