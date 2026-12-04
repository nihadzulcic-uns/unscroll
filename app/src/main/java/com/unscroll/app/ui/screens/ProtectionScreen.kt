package com.unscroll.app.ui.screens

import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.roundToInt
import com.unscroll.app.data.model.AppProtectionConfig
import com.unscroll.app.data.model.ProtectionMode
import com.unscroll.app.data.model.ServiceStatus
import com.unscroll.app.ui.theme.*
import com.unscroll.app.ui.viewmodel.UnscrollUiState

@Composable
fun ProtectionScreen(
    uiState: UnscrollUiState,
    onSetProtectionMode: (ProtectionMode) -> Unit,
    onUpdateInstagram: (AppProtectionConfig) -> Unit,
    onUpdateYouTube: (AppProtectionConfig) -> Unit,
    onUpdateTikTok: (AppProtectionConfig) -> Unit,
    onSimulateInterception: (String) -> Unit
) {
    val context = LocalContext.current
    val scrollState = rememberScrollState()
    val consentPrefs = remember {
        context.getSharedPreferences("unscroll_privacy_consent", android.content.Context.MODE_PRIVATE)
    }
    var hasAccessibilityConsent by remember {
        mutableStateOf(consentPrefs.getBoolean("accessibility_disclosure_v2_accepted", false))
    }
    var showAccessibilityDisclosure by remember { mutableStateOf(false) }
    val openAccessibilitySettings = {
        if (hasAccessibilityConsent) {
            context.startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
        } else {
            showAccessibilityDisclosure = true
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(DarkBackground)
            .verticalScroll(scrollState)
            .padding(horizontal = 16.dp, vertical = 14.dp)
    ) {
        Text(
            text = "Protection Shield",
            style = MaterialTheme.typography.headlineMedium.copy(
                fontWeight = FontWeight.Bold,
                fontSize = 22.sp,
                color = TextPrimary
            )
        )
        Text(
            text = "Experimental on-device Reels and Shorts detection",
            style = MaterialTheme.typography.bodySmall.copy(color = TextSecondary)
        )

        Spacer(modifier = Modifier.height(18.dp))

        // Operating Mode Selector (Segmented)
        Text(
            text = "DETECTION MODE",
            style = MaterialTheme.typography.labelSmall.copy(
                letterSpacing = 1.5.sp,
                fontWeight = FontWeight.SemiBold,
                color = TextMuted,
                fontSize = 10.sp
            )
        )
        Spacer(modifier = Modifier.height(6.dp))

        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp),
            color = CharcoalSurface,
            border = androidx.compose.foundation.BorderStroke(1.dp, SoftGreenPrimary.copy(alpha = 0.55f))
        ) {
            Column(modifier = Modifier.padding(12.dp)) {
                Text(
                    text = "AUTOMATIC DETECTION — EXPERIMENTAL",
                    style = MaterialTheme.typography.labelSmall.copy(
                        letterSpacing = 1.sp,
                        fontWeight = FontWeight.Bold,
                        color = SoftGreenPrimary
                    )
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Choose a daily Reels or Shorts allowance from 0 minutes to 24 hours. For now Unscroll detects feed entry; automatic blocking will be added later with your approval.",
                    style = MaterialTheme.typography.bodySmall.copy(color = TextSecondary, fontSize = 11.sp)
                )
            }
        }

        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = "Current prototype detects selected Reels and Shorts interface identifiers. It does not block feeds or enforce the selected time allowance yet.",
            style = MaterialTheme.typography.bodySmall.copy(color = TextMuted, fontSize = 11.sp)
        )

        Spacer(modifier = Modifier.height(12.dp))

        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp),
            color = CharcoalSurface,
            border = androidx.compose.foundation.BorderStroke(1.dp, SoftGreenPrimary.copy(alpha = 0.45f))
        ) {
            Row(
                modifier = Modifier.padding(14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "DETECTED FEED ENTRIES TODAY",
                        style = MaterialTheme.typography.labelSmall.copy(
                            letterSpacing = 1.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = TextSecondary,
                            fontSize = 10.sp
                        )
                    )
                    Spacer(modifier = Modifier.height(3.dp))
                    Text(
                        text = "Updates when Unscroll recognizes a Reels or Shorts session.",
                        style = MaterialTheme.typography.bodySmall.copy(color = TextMuted, fontSize = 11.sp)
                    )
                }
                Text(
                    text = uiState.overview.totalInterceptions.toString(),
                    style = MaterialTheme.typography.headlineMedium.copy(
                        fontWeight = FontWeight.Bold,
                        color = SoftGreenPrimary
                    )
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp),
            color = CharcoalSurface,
            border = androidx.compose.foundation.BorderStroke(1.dp, CharcoalSurfaceBorder)
        ) {
            Column(modifier = Modifier.padding(12.dp)) {
                Text(
                    text = "DETECTION DIAGNOSTICS",
                    style = MaterialTheme.typography.labelSmall.copy(
                        letterSpacing = 1.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = TextSecondary,
                        fontSize = 10.sp
                    )
                )
                Spacer(modifier = Modifier.height(5.dp))
                Text(
                    text = "Accessibility events received: ${uiState.accessibilityEventCount}",
                    style = MaterialTheme.typography.bodySmall.copy(color = TextPrimary)
                )
                Text(
                    text = "Last event: ${uiState.lastAccessibilityEvent}",
                    style = MaterialTheme.typography.bodySmall.copy(color = TextMuted, fontSize = 11.sp)
                )
                Text(
                    text = "If this count increases while Instagram is open but detected entries stay at zero, the service is running and we need to identify the current Reels view IDs.",
                    style = MaterialTheme.typography.bodySmall.copy(color = TextMuted, fontSize = 10.sp)
                )
            }
        }

        Spacer(modifier = Modifier.height(20.dp))

        // Target Apps Settings
        Text(
            text = "APP-SPECIFIC CONTROLS",
            style = MaterialTheme.typography.labelSmall.copy(
                letterSpacing = 1.5.sp,
                fontWeight = FontWeight.SemiBold,
                color = TextMuted,
                fontSize = 10.sp
            )
        )
        Spacer(modifier = Modifier.height(8.dp))

        // Instagram Card
        AppProtectionSettingCard(
            title = "Instagram",
            subtitle = "Instagram Reels detection (experimental)",
            config = uiState.instagramConfig,
            onConfigChange = onUpdateInstagram,
            onOpenAccessibilitySettings = openAccessibilitySettings,
        )

        Spacer(modifier = Modifier.height(12.dp))

        // YouTube Card
        AppProtectionSettingCard(
            title = "YouTube",
            subtitle = "YouTube Shorts detection (experimental)",
            config = uiState.youtubeConfig,
            onConfigChange = onUpdateYouTube,
            onOpenAccessibilitySettings = openAccessibilitySettings,
        )

        Spacer(modifier = Modifier.height(12.dp))

        Spacer(modifier = Modifier.height(20.dp))

        // Security & Privacy Disclaimer Card
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(14.dp),
            color = CharcoalSurface,
            border = androidx.compose.foundation.BorderStroke(1.dp, CharcoalSurfaceBorder)
        ) {
            Row(
                modifier = Modifier.padding(14.dp),
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Security,
                    contentDescription = "Zero-Password Privacy",
                    tint = SoftGreenPrimary,
                    modifier = Modifier.size(20.dp)
                )
                Column {
                    Text(
                        text = "Privacy-conscious feed detection",
                        style = MaterialTheme.typography.titleMedium.copy(
                            color = TextPrimary,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 13.sp
                        )
                    )
                    Spacer(modifier = Modifier.height(3.dp))
                    Text(
                        text = "Feed detection runs locally by checking selected view IDs inside Instagram and YouTube. To detect when you leave either app, the service also receives window events from other apps but reads only their package identifier; it does not inspect their screens. It does not read screen text, messages, accessibility descriptions, keystrokes, or passwords. No accessibility data is sent to an UNSCROLL server. TikTok detection is currently unavailable.",
                        style = MaterialTheme.typography.bodySmall.copy(color = TextSecondary, fontSize = 11.sp)
                    )
                }
            }
        }
    }

    if (showAccessibilityDisclosure) {
        AlertDialog(
            onDismissRequest = { showAccessibilityDisclosure = false; hasAccessibilityConsent = consentPrefs.getBoolean("accessibility_disclosure_v2_accepted", false) },
            title = { Text("How UNSCROLL uses Accessibility") },
            text = {
                Column {
                    Text(
                        "UNSCROLL uses Android Accessibility access to identify selected interface view IDs inside Instagram Reels and YouTube Shorts, so it can show a mindful pause overlay. It also receives window events from other apps to detect when you leave Instagram or YouTube; for those apps it reads only the package identifier and does not inspect their screens. Detection happens on this device. The service does not intentionally read screen text, messages, passwords, keystrokes, or accessibility descriptions, and it does not send accessibility data to an UNSCROLL server. Detection is experimental and may not work with every app version."
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(
                            checked = hasAccessibilityConsent,
                            onCheckedChange = { hasAccessibilityConsent = it }
                        )
                        Text("I understand and agree to enable this feature.")
                    }
                }
            },
            confirmButton = {
                TextButton(
                    enabled = hasAccessibilityConsent,
                    onClick = {
                        consentPrefs.edit()
                            .putBoolean("accessibility_disclosure_v2_accepted", true)
                            .apply()
                        showAccessibilityDisclosure = false
                        context.startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
                    }
                ) { Text("Continue") }
            },
            dismissButton = {
                TextButton(onClick = { showAccessibilityDisclosure = false; hasAccessibilityConsent = consentPrefs.getBoolean("accessibility_disclosure_v2_accepted", false) }) {
                    Text("Not now")
                }
            }
        )
    }
}

@Composable
private fun AppProtectionSettingCard(
    title: String,
    subtitle: String,
    config: AppProtectionConfig,
    onConfigChange: (AppProtectionConfig) -> Unit,
    onOpenAccessibilitySettings: () -> Unit,
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = CharcoalSurface,
        border = androidx.compose.foundation.BorderStroke(1.dp, CharcoalSurfaceBorder)
    ) {
        Column(
            modifier = Modifier.padding(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium.copy(
                            color = TextPrimary,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 15.sp
                        )
                    )
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.labelSmall.copy(color = TextSecondary)
                    )
                }

                // Verified Status Badge & Toggle
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(7.dp)
                                .clip(CircleShape)
                                .background(
                                    when (config.status) {
                                        ServiceStatus.ACTIVE -> SoftGreenPrimary
                                        ServiceStatus.PERMISSION_REQUIRED -> AmberWarning
                                        ServiceStatus.NOT_CONFIGURED -> TextMuted
                                        ServiceStatus.ERROR -> RoseDestructive
                                    }
                                )
                        )
                        Text(
                            text = config.status.displayName,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 10.sp,
                                color = when (config.status) {
                                    ServiceStatus.ACTIVE -> SoftGreenPrimary
                                    ServiceStatus.PERMISSION_REQUIRED -> AmberWarning
                                    ServiceStatus.NOT_CONFIGURED -> TextMuted
                                    ServiceStatus.ERROR -> RoseDestructive
                                }
                            )
                        )
                    }

                    Switch(
                        checked = config.isProtectionEnabled,
                        onCheckedChange = { onConfigChange(config.copy(isProtectionEnabled = it)) },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = DarkBackground,
                            checkedTrackColor = SoftGreenPrimary,
                            uncheckedThumbColor = TextMuted,
                            uncheckedTrackColor = CharcoalSurfaceElevated
                        )
                    )
                }
            }

            // Warning Banner if user enabled protection but system permission is missing
            if (config.isProtectionEnabled && config.status == ServiceStatus.PERMISSION_REQUIRED) {
                Spacer(modifier = Modifier.height(10.dp))
                Surface(
                    color = AmberWarning.copy(alpha = 0.12f),
                    shape = RoundedCornerShape(8.dp),
                    border = androidx.compose.foundation.BorderStroke(1.dp, AmberWarning.copy(alpha = 0.4f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(10.dp)) {
                        Text(
                            text = "Permission Required",
                            style = MaterialTheme.typography.labelSmall.copy(color = AmberWarning, fontWeight = FontWeight.Bold)
                        )
                        Text(
                            text = "Enable the UNSCROLL Accessibility Service to detect Reels and Shorts.",
                            style = MaterialTheme.typography.bodySmall.copy(color = TextPrimary, fontSize = 11.sp)
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(
                                onClick = onOpenAccessibilitySettings,
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                shape = RoundedCornerShape(6.dp)
                            ) {
                                Text(text = "Accessibility", fontSize = 10.sp, color = AmberWarning)
                            }
                        }
                    }
                }
            }

            if (config.isProtectionEnabled) {
                Spacer(modifier = Modifier.height(12.dp))
                HorizontalDivider(color = CharcoalSurfaceBorder)
                Spacer(modifier = Modifier.height(12.dp))

                Text(
                    text = "Daily Reels / Shorts allowance",
                    style = MaterialTheme.typography.bodyMedium.copy(color = TextPrimary, fontSize = 13.sp)
                )
                Text(
                    text = formatAllowance(config.dailyLimitMinutes),
                    style = MaterialTheme.typography.titleLarge.copy(
                        color = SoftGreenPrimary,
                        fontWeight = FontWeight.Bold
                    )
                )
                Slider(
                    value = config.dailyLimitMinutes.coerceIn(0, 1440).toFloat(),
                    onValueChange = { minutes ->
                        onConfigChange(config.copy(dailyLimitMinutes = minutes.roundToInt().coerceIn(0, 1440)))
                    },
                    valueRange = 0f..1440f,
                    steps = 1439
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("0 min", color = TextMuted, style = MaterialTheme.typography.labelSmall)
                    Text("24 h", color = TextMuted, style = MaterialTheme.typography.labelSmall)
                }
                Spacer(modifier = Modifier.height(8.dp))
                Surface(
                    color = AmberWarning.copy(alpha = 0.10f),
                    shape = RoundedCornerShape(8.dp),
                    border = androidx.compose.foundation.BorderStroke(1.dp, AmberWarning.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Limit is saved separately for this app, but is not enforced yet. This version only attempts to detect entry into Reels or Shorts. Blocking will be added later only with your approval.",
                        modifier = Modifier.padding(10.dp),
                        style = MaterialTheme.typography.labelSmall.copy(color = AmberWarning, fontSize = 11.sp)
                    )
                }
            }
        }
    }
}


private fun formatAllowance(minutes: Int): String {
    val safeMinutes = minutes.coerceIn(0, 1440)
    val hours = safeMinutes / 60
    val remainingMinutes = safeMinutes % 60
    return when {
        safeMinutes == 0 -> "0 minutes"
        hours == 0 -> "$remainingMinutes minutes"
        remainingMinutes == 0 -> "$hours hours"
        else -> "$hours h $remainingMinutes min"
    }
}
