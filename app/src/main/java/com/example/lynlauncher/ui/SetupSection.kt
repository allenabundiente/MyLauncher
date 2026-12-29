package com.example.lynlauncher.ui

import android.Manifest
import android.app.role.RoleManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import com.example.lynlauncher.data.DesktopExtras
import com.example.lynlauncher.theme.LocalLynGeometry
import com.example.lynlauncher.theme.LocalLynPalette

/**
 * One CONFIG card for the default home role and optional permissions.
 * Each row shows its state and has a direct button to change it.
 */
@Composable
internal fun SetupSection(
    state: LauncherUiState,
    viewModel: LauncherViewModel,
) {
    val palette = LocalLynPalette.current
    val geometry = LocalLynGeometry.current
    val context = LocalContext.current
    var tick by remember { mutableIntStateOf(0) }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { tick += 1 }

    val homeIsSelf = remember(tick) { DesktopExtras.homeIsSelf(context) }
    val usageGranted = remember(tick) { DesktopExtras.usageGranted(context) }
    val overlayGranted = remember(tick) { DesktopExtras.overlayGranted(context) }
    val navGranted = remember(tick) { DesktopExtras.navServiceEnabled(context) }
    val listenerGranted = remember(tick) {
        NotificationManagerCompat.getEnabledListenerPackages(context).contains(context.packageName)
    }
    val notificationsGranted = remember(tick) {
        Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
            PackageManager.PERMISSION_GRANTED
    }

    var notificationDenied by remember { mutableStateOf(false) }
    val requestNotifications = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { granted ->
        if (!granted) notificationDenied = true
        tick += 1
    }

    ConfigCard {
        FieldLabel("HOME & PERMISSIONS")
        Text(
            text = "All setup needs in one place. Green rows are ready. Red rows are missing and need one tap. " +
                "Normal LYN and desktop mode still work without the optional extras.",
            color = palette.mutedText,
            fontSize = 12.sp,
            lineHeight = 17.sp,
        )
        Spacer(Modifier.height(10.dp))

        SetupStatusRow(
            title = "DEFAULT HOME",
            ok = homeIsSelf,
            status = if (homeIsSelf) "LYN IS THE HOME APP" else "NOT SET",
            description = "Lets the HOME button and tablet start open LYN.",
            actionLabel = if (homeIsSelf) "SETTINGS" else "SET AS HOME",
            onAction = { openHomeRole(context) },
        )
        SetupStatusRow(
            title = "NOTIFICATIONS",
            ok = notificationsGranted,
            status = if (notificationsGranted) "ALLOWED" else "NOT ALLOWED",
            description = "Lets Cyber alarm ring with a notification on Android 13 and newer.",
            actionLabel = if (notificationsGranted || notificationDenied) "SETTINGS" else "ALLOW",
            onAction = {
                if (!notificationsGranted && !notificationDenied &&
                    Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
                ) {
                    requestNotifications.launch(Manifest.permission.POST_NOTIFICATIONS)
                } else {
                    openNotificationSettings(context)
                }
            },
        )
        SetupStatusRow(
            title = "USAGE ACCESS",
            ok = usageGranted,
            status = if (usageGranted) "ALLOWED" else "NOT ALLOWED",
            description = "Lets desktop recents show apps opened outside LYN.",
            actionLabel = "OPEN",
            onAction = { openDesktopPermission(context, "usage") },
        )
        SetupStatusRow(
            title = "DRAW OVER OTHER APPS",
            ok = overlayGranted,
            status = if (overlayGranted) "ALLOWED" else "NOT ALLOWED",
            description = "Needed by the dock over other apps option below.",
            actionLabel = if (overlayGranted) "SETTINGS" else "ALLOW",
            onAction = { openDesktopPermission(context, "overlay") },
        )
        SetupOverlayOption(
            enabled = state.desktop.overlayDock && overlayGranted,
            permissionOk = overlayGranted,
            onOn = {
                if (overlayGranted) viewModel.setDesktopOverlayDock(true)
                else openDesktopPermission(context, "overlay")
            },
            onOff = { viewModel.setDesktopOverlayDock(false) },
        )
        SetupStatusRow(
            title = "NOTIFICATION ACCESS",
            ok = listenerGranted,
            status = if (listenerGranted) "ALLOWED" else "NOT ALLOWED",
            description = "Lets the MEDIA card read the active music session.",
            actionLabel = "OPEN",
            onAction = { openSystemSettings(context, Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS) },
        )
        SetupStatusRow(
            title = "ACCESSIBILITY (RECENTS)",
            ok = navGranted,
            status = if (navGranted) "ALLOWED" else "NOT ALLOWED",
            description = "Lets the desktop RECENTS button open Android recent apps.",
            actionLabel = "OPEN",
            onAction = { DesktopExtras.openNavSettings(context) },
        )
        SetupStatusRow(
            title = "EXACT ALARMS",
            ok = exactAlarmAllowed(context),
            status = if (exactAlarmAllowed(context)) "ALLOWED" else "NOT ALLOWED",
            description = "Lets Cyber alarms ring at the exact minute. Without it they can ring a little late.",
            actionLabel = "OPEN",
            onAction = { openExactAlarmSettings(context) },
        )
        Spacer(Modifier.height(2.dp))
        Text(
            text = "Some permissions also have switches in DESKTOP MODE and CYBER GLASS. " +
                "They are the same settings and stay in sync.",
            color = palette.mutedText,
            fontSize = 10.sp,
            lineHeight = 15.sp,
        )
    }
}

@Composable
private fun SetupStatusRow(
    title: String,
    ok: Boolean,
    status: String,
    description: String,
    actionLabel: String,
    onAction: () -> Unit,
) {
    val palette = LocalLynPalette.current
    val radius = LocalLynGeometry.current.cardRadiusDp.dp
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 8.dp)
            .glass(palette.surfaceSecondary.copy(alpha = 0.22f), androidx.compose.foundation.shape.RoundedCornerShape(radius))
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                color = palette.textOnDark,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold,
                fontSize = 10.sp,
                letterSpacing = 0.8.sp,
            )
            Text(
                text = status,
                color = if (ok) palette.accentAmber else palette.accentRose,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold,
                fontSize = 9.sp,
                letterSpacing = 0.5.sp,
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = description,
                color = palette.mutedText,
                fontSize = 11.sp,
                lineHeight = 15.sp,
            )
        }
        PillButton(
            label = actionLabel,
            bg = if (ok) palette.surfaceSecondary.copy(alpha = 0.35f) else palette.accentCoral,
            fg = if (ok) palette.accentAmber else palette.bg,
            onClick = onAction,
        )
    }
}

@Composable
private fun SetupOverlayOption(
    enabled: Boolean,
    permissionOk: Boolean,
    onOn: () -> Unit,
    onOff: () -> Unit,
) {
    val palette = LocalLynPalette.current
    val radius = LocalLynGeometry.current.cardRadiusDp.dp
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 8.dp)
            .glass(palette.surfaceSecondary.copy(alpha = 0.22f), androidx.compose.foundation.shape.RoundedCornerShape(radius))
            .padding(12.dp),
    ) {
        Text(
            text = "DOCK OVER OTHER APPS",
            color = palette.textOnDark,
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.Bold,
            fontSize = 10.sp,
            letterSpacing = 0.8.sp,
        )
        Text(
            text = if (enabled) "ON" else if (!permissionOk) "OFF · ALLOW DRAW OVER OTHER APPS FIRST" else "OFF",
            color = if (enabled) palette.accentAmber else palette.mutedText,
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.Bold,
            fontSize = 9.sp,
            letterSpacing = 0.5.sp,
        )
        Spacer(Modifier.height(2.dp))
        Text(
            text = "Shows a small dock strip with your pinned apps over other apps. Uses a foreground notification while on.",
            color = palette.mutedText,
            fontSize = 11.sp,
            lineHeight = 15.sp,
        )
        Spacer(Modifier.height(8.dp))
        ChipRow {
            PillChip(label = "ON", selected = enabled) { onOn() }
            PillChip(label = "OFF", selected = !enabled) { onOff() }
        }
    }
}

internal fun openHomeRole(context: Context) {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
        val role = runCatching {
            val manager = context.getSystemService(RoleManager::class.java)
            if (manager != null && manager.isRoleAvailable(RoleManager.ROLE_HOME) && !manager.isRoleHeld(RoleManager.ROLE_HOME)) {
                manager.createRequestRoleIntent(RoleManager.ROLE_HOME)
            } else null
        }.getOrNull()
        if (role != null && runCatching {
                context.startActivity(role.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            }.isSuccess
        ) {
            return
        }
    }
    openSystemSettings(context, Settings.ACTION_HOME_SETTINGS)
}

private fun openNotificationSettings(context: Context) {
    val intent = Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
        .putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    if (runCatching { context.startActivity(intent) }.isFailure) {
        val details = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS)
            .setData(Uri.parse("package:${context.packageName}"))
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        runCatching { context.startActivity(details) }
    }
}

private fun exactAlarmAllowed(context: Context): Boolean {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return true
    val manager = context.getSystemService(Context.ALARM_SERVICE) as? android.app.AlarmManager
    return runCatching { manager?.canScheduleExactAlarms() == true }.getOrDefault(false)
}

private fun openExactAlarmSettings(context: Context) {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        val intent = Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM)
            .setData(Uri.parse("package:${context.packageName}"))
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        if (runCatching { context.startActivity(intent) }.isSuccess) return
    }
    val details = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS)
        .setData(Uri.parse("package:${context.packageName}"))
        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    if (runCatching { context.startActivity(details) }.isFailure) {
        openSystemSettings(context, Settings.ACTION_SETTINGS)
    }
}
