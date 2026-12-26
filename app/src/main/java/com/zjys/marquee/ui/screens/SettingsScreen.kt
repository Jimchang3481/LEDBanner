package com.zjys.marquee.ui.screens

import android.content.Intent
import android.net.Uri
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.BrightnessHigh
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.ColorLens
import androidx.compose.material.icons.rounded.Contrast
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.ScreenRotation
import androidx.compose.material.icons.rounded.Subtitles
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Upload
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.zjys.marquee.model.AppLanguage
import com.zjys.marquee.model.AppSettings
import com.zjys.marquee.model.AppThemeMode
import com.zjys.marquee.model.FullscreenExitMode
import com.zjys.marquee.model.FullscreenOrientation
import com.zjys.marquee.model.GITHUB_REPO_URL
import com.zjys.marquee.model.ThemePalettePreset
import com.zjys.marquee.ui.components.ColorPickerDialog
import com.zjys.marquee.ui.components.SettingsActionRow
import com.zjys.marquee.ui.components.SettingsGroupCard
import com.zjys.marquee.ui.components.SettingsSwitchRow
import com.zjys.marquee.ui.i18n.LocalStrings
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private enum class SettingsPickerDialog {
    THEME_MODE,
    LANGUAGE,
    EXIT_GESTURE,
    ORIENTATION
}

@Composable
fun SettingsScreen(
    settings: AppSettings,
    savedCount: Int,
    onUpdateSettings: ((AppSettings) -> AppSettings) -> Unit,
    onExportBackupJson: suspend () -> String,
    onImportBackupJson: (String) -> Unit,
    onNotify: (String) -> Unit,
    onResetDefaults: () -> Unit
) {
    val strings = LocalStrings.current
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val coroutineScope = rememberCoroutineScope()
    val statusTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    var activePicker by remember { mutableStateOf<SettingsPickerDialog?>(null) }
    var showThemeColorPicker by remember { mutableStateOf(false) }
    var showResetDialog by remember { mutableStateOf(false) }

    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        coroutineScope.launch {
            runCatching {
                val json = onExportBackupJson()
                withContext(Dispatchers.IO) {
                    context.contentResolver.openOutputStream(uri)?.use { out ->
                        out.write(json.toByteArray(Charsets.UTF_8))
                    } ?: error("Cannot open output stream")
                }
            }.onSuccess {
                onNotify(strings.exportSuccess)
            }.onFailure {
                onNotify(strings.exportFailed)
            }
        }
    }

    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        coroutineScope.launch {
            val readResult = withContext(Dispatchers.IO) {
                runCatching {
                    context.contentResolver.openInputStream(uri)?.use { input ->
                        input.bufferedReader(Charsets.UTF_8).readText()
                    }
                }
            }
            readResult
                .onSuccess { content ->
                    if (!content.isNullOrBlank()) {
                        onImportBackupJson(content)
                    } else {
                        onNotify(strings.importEmpty)
                    }
                }
                .onFailure {
                    onNotify(strings.importFailed)
                }
        }
    }

    val showManualPalette = !settings.useDynamicColors || Build.VERSION.SDK_INT < Build.VERSION_CODES.S

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Spacer(Modifier.height(statusTop + 14.dp))

        Text(
            text = strings.settingsTitle,
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.onBackground
        )

        // 1. Appearance & Material 3 Theme
        SettingsGroupCard(title = strings.appearanceSection, icon = Icons.Rounded.ColorLens) {
            SettingsActionRow(
                title = strings.themeMode,
                subtitle = strings.themeModeLabels[settings.themeMode] ?: settings.themeMode.label,
                icon = Icons.Rounded.DarkMode,
                onClick = { activePicker = SettingsPickerDialog.THEME_MODE },
                showDivider = true
            )

            SettingsSwitchRow(
                title = strings.amoledBlack,
                subtitle = null,
                checked = settings.amoledBlack,
                hapticEnabled = settings.hapticEnabled,
                onCheckedChange = { enabled -> onUpdateSettings { it.copy(amoledBlack = enabled) } },
                icon = Icons.Rounded.Contrast,
                showDivider = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S || showManualPalette
            )

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                SettingsSwitchRow(
                    title = strings.dynamicColor,
                    subtitle = null,
                    checked = settings.useDynamicColors,
                    hapticEnabled = settings.hapticEnabled,
                    onCheckedChange = { enabled -> onUpdateSettings { it.copy(useDynamicColors = enabled) } },
                    icon = Icons.Rounded.AutoAwesome,
                    showDivider = showManualPalette
                )
            }

            if (showManualPalette) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = strings.curatedPalettes,
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        contentPadding = PaddingValues(vertical = 2.dp)
                    ) {
                        val fixedPresets =
                            ThemePalettePreset.entries.filter { it != ThemePalettePreset.CUSTOM }
                        items(fixedPresets) { preset ->
                            val selected = settings.themePreset == preset
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(42.dp)
                                        .clip(CircleShape)
                                        .background(Color(preset.seedArgb))
                                        .border(
                                            width = if (selected) 2.5.dp else 1.dp,
                                            color = if (selected) {
                                                MaterialTheme.colorScheme.onBackground
                                            } else {
                                                MaterialTheme.colorScheme.outlineVariant
                                            },
                                            shape = CircleShape
                                        )
                                        .clickable {
                                            if (settings.hapticEnabled) {
                                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            }
                                            onUpdateSettings { it.copy(themePreset = preset) }
                                        },
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (selected) {
                                        Icon(
                                            imageVector = Icons.Rounded.Check,
                                            contentDescription = null,
                                            tint = Color.White,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                                Text(
                                    text = strings.paletteLabels[preset] ?: preset.label,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        item {
                            val isCustom = settings.themePreset == ThemePalettePreset.CUSTOM
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(42.dp)
                                        .clip(CircleShape)
                                        .background(
                                            Brush.sweepGradient(
                                                listOf(
                                                    Color.Red,
                                                    Color.Yellow,
                                                    Color.Green,
                                                    Color.Cyan,
                                                    Color.Blue,
                                                    Color.Magenta,
                                                    Color.Red
                                                )
                                            )
                                        )
                                        .border(
                                            width = if (isCustom) 2.5.dp else 1.dp,
                                            color = if (isCustom) {
                                                MaterialTheme.colorScheme.onBackground
                                            } else {
                                                MaterialTheme.colorScheme.outlineVariant
                                            },
                                            shape = CircleShape
                                        )
                                        .clickable { showThemeColorPicker = true },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Palette,
                                        contentDescription = strings.customAppThemeTitle,
                                        tint = Color.White,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                Text(
                                    text = strings.customColorShort,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }

        // 2. Language
        SettingsGroupCard(title = strings.languageSection, icon = Icons.Rounded.Language) {
            SettingsActionRow(
                title = strings.languageLabel,
                subtitle = strings.languageLabels[settings.language] ?: settings.language.name,
                icon = Icons.Rounded.Language,
                onClick = { activePicker = SettingsPickerDialog.LANGUAGE }
            )
        }

        // 3. Fullscreen & Playback
        SettingsGroupCard(title = strings.fullscreenSection, icon = Icons.Rounded.Fullscreen) {
            SettingsActionRow(
                title = strings.exitGestureLabel,
                subtitle = strings.exitModeLabels[settings.fullscreenExitMode]?.first
                    ?: settings.fullscreenExitMode.label,
                icon = Icons.Rounded.TouchApp,
                onClick = { activePicker = SettingsPickerDialog.EXIT_GESTURE },
                showDivider = true
            )

            SettingsActionRow(
                title = strings.screenOrientationLabel,
                subtitle = strings.orientationLabels[settings.fullscreenOrientation]
                    ?: settings.fullscreenOrientation.label,
                icon = Icons.Rounded.ScreenRotation,
                onClick = { activePicker = SettingsPickerDialog.ORIENTATION },
                showDivider = true
            )

            SettingsSwitchRow(
                title = strings.autoMaxBrightness,
                subtitle = strings.autoMaxBrightnessSubtitle,
                checked = settings.autoMaxBrightness,
                hapticEnabled = settings.hapticEnabled,
                onCheckedChange = { enabled -> onUpdateSettings { it.copy(autoMaxBrightness = enabled) } },
                icon = Icons.Rounded.BrightnessHigh,
                showDivider = true
            )

            SettingsSwitchRow(
                title = strings.keepScreenOn,
                subtitle = null,
                checked = settings.keepScreenOn,
                hapticEnabled = settings.hapticEnabled,
                onCheckedChange = { enabled -> onUpdateSettings { it.copy(keepScreenOn = enabled) } },
                icon = Icons.Rounded.WbSunny
            )
        }

        // 4. Interaction
        SettingsGroupCard(title = strings.interactionSection, icon = Icons.Rounded.Tune) {
            SettingsSwitchRow(
                title = strings.hapticFeedback,
                subtitle = null,
                checked = settings.hapticEnabled,
                hapticEnabled = settings.hapticEnabled,
                onCheckedChange = { enabled -> onUpdateSettings { it.copy(hapticEnabled = enabled) } },
                icon = Icons.Rounded.Vibration,
                showDivider = true
            )

            SettingsSwitchRow(
                title = strings.confirmBeforeDelete,
                subtitle = null,
                checked = settings.showDeleteConfirmation,
                hapticEnabled = settings.hapticEnabled,
                onCheckedChange = { enabled -> onUpdateSettings { it.copy(showDeleteConfirmation = enabled) } },
                icon = Icons.Rounded.DeleteOutline
            )
        }

        // 5. Data Backup & Reset
        SettingsGroupCard(title = strings.backupSection, icon = Icons.Rounded.Backup) {
            SettingsActionRow(
                title = strings.exportBackup,
                subtitle = strings.exportBackupSubtitle(savedCount),
                icon = Icons.Rounded.Upload,
                onClick = { exportLauncher.launch("marquee_backup_v2.json") },
                showDivider = true
            )
            SettingsActionRow(
                title = strings.importBackup,
                subtitle = strings.importBackupSubtitle,
                icon = Icons.Rounded.Download,
                onClick = { importLauncher.launch(arrayOf("application/json", "text/plain", "*/*")) },
                showDivider = true
            )
            SettingsActionRow(
                title = strings.resetAllSettings,
                subtitle = strings.resetAllSettingsSubtitle,
                icon = Icons.Rounded.RestartAlt,
                tint = MaterialTheme.colorScheme.error,
                onClick = { showResetDialog = true }
            )
        }

        // 6. About
        SettingsGroupCard(title = strings.aboutSection, icon = Icons.Rounded.Info) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 60.dp)
                    .padding(vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Subtitles,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(22.dp)
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = strings.appTitle,
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = strings.versionLabel,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            HorizontalDivider(
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
            )
            SettingsActionRow(
                title = strings.githubLabel,
                subtitle = GITHUB_REPO_URL.removePrefix("https://"),
                icon = Icons.Rounded.Code,
                onClick = {
                    runCatching {
                        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(GITHUB_REPO_URL)))
                    }.onFailure {
                        onNotify(strings.cannotOpenBrowser)
                    }
                }
            )
        }

        Spacer(Modifier.height(navBottom + 112.dp))
    }

    // Pop-up Radio List Dialogs
    when (activePicker) {
        SettingsPickerDialog.THEME_MODE -> {
            SingleChoiceListDialog(
                title = strings.themeMode,
                options = AppThemeMode.entries.map { mode ->
                    ChoiceOption(
                        value = mode,
                        label = strings.themeModeLabels[mode] ?: mode.label
                    )
                },
                selectedValue = settings.themeMode,
                hapticEnabled = settings.hapticEnabled,
                onSelect = { chosen ->
                    onUpdateSettings { it.copy(themeMode = chosen) }
                    activePicker = null
                },
                onDismiss = { activePicker = null }
            )
        }

        SettingsPickerDialog.LANGUAGE -> {
            SingleChoiceListDialog(
                title = strings.languageLabel,
                options = AppLanguage.entries.map { lang ->
                    ChoiceOption(
                        value = lang,
                        label = strings.languageLabels[lang] ?: lang.name
                    )
                },
                selectedValue = settings.language,
                hapticEnabled = settings.hapticEnabled,
                onSelect = { chosen ->
                    onUpdateSettings { it.copy(language = chosen) }
                    activePicker = null
                },
                onDismiss = { activePicker = null }
            )
        }

        SettingsPickerDialog.EXIT_GESTURE -> {
            SingleChoiceListDialog(
                title = strings.exitGestureLabel,
                options = FullscreenExitMode.entries.map { mode ->
                    val pair = strings.exitModeLabels[mode]
                    ChoiceOption(
                        value = mode,
                        label = pair?.first ?: mode.label,
                        subtitle = pair?.second ?: mode.hint
                    )
                },
                selectedValue = settings.fullscreenExitMode,
                hapticEnabled = settings.hapticEnabled,
                onSelect = { chosen ->
                    onUpdateSettings { it.copy(fullscreenExitMode = chosen) }
                    activePicker = null
                },
                onDismiss = { activePicker = null }
            )
        }

        SettingsPickerDialog.ORIENTATION -> {
            SingleChoiceListDialog(
                title = strings.screenOrientationLabel,
                options = FullscreenOrientation.entries.map { orientation ->
                    ChoiceOption(
                        value = orientation,
                        label = strings.orientationLabels[orientation] ?: orientation.label
                    )
                },
                selectedValue = settings.fullscreenOrientation,
                hapticEnabled = settings.hapticEnabled,
                onSelect = { chosen ->
                    onUpdateSettings { it.copy(fullscreenOrientation = chosen) }
                    activePicker = null
                },
                onDismiss = { activePicker = null }
            )
        }

        null -> Unit
    }

    if (showThemeColorPicker) {
        ColorPickerDialog(
            initialColor = Color(settings.customThemeColorArgb),
            title = strings.customAppThemeTitle,
            onColorSelected = { chosen ->
                onUpdateSettings {
                    it.copy(
                        themePreset = ThemePalettePreset.CUSTOM,
                        customThemeColorArgb = chosen.toArgb()
                    )
                }
                showThemeColorPicker = false
            },
            onDismiss = { showThemeColorPicker = false }
        )
    }

    if (showResetDialog) {
        AlertDialog(
            onDismissRequest = { showResetDialog = false },
            shape = RoundedCornerShape(28.dp),
            title = { Text(strings.resetDialogTitle) },
            text = { Text(strings.resetDialogMessage) },
            confirmButton = {
                Button(
                    onClick = {
                        onResetDefaults()
                        showResetDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError
                    ),
                    shape = CircleShape
                ) {
                    Text(strings.reset)
                }
            },
            dismissButton = {
                TextButton(onClick = { showResetDialog = false }) {
                    Text(strings.cancel)
                }
            }
        )
    }
}

private data class ChoiceOption<T>(
    val value: T,
    val label: String,
    val subtitle: String? = null
)

@Composable
private fun <T> SingleChoiceListDialog(
    title: String,
    options: List<ChoiceOption<T>>,
    selectedValue: T,
    hapticEnabled: Boolean,
    onSelect: (T) -> Unit,
    onDismiss: () -> Unit
) {
    val strings = LocalStrings.current
    val haptic = LocalHapticFeedback.current

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(28.dp),
        title = { Text(title, style = MaterialTheme.typography.titleLarge) },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .selectableGroup()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                options.forEach { option ->
                    val selected = option.value == selectedValue
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .selectable(
                                selected = selected,
                                onClick = {
                                    if (hapticEnabled) {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    }
                                    onSelect(option.value)
                                },
                                role = Role.RadioButton
                            )
                            .padding(horizontal = 8.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        RadioButton(selected = selected, onClick = null)
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = option.label,
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            if (option.subtitle != null) {
                                Text(
                                    text = option.subtitle,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(strings.cancel)
            }
        }
    )
}
