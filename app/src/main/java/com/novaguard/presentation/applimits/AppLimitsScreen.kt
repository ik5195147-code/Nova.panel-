package com.novaguard.presentation.applimits

import android.graphics.BitmapFactory
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Android
import androidx.compose.material.icons.filled.Bedtime
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.HourglassBottom
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import com.google.firebase.FirebaseApp
import androidx.compose.ui.platform.LocalContext
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.novaguard.domain.model.AppLimit
import com.novaguard.domain.model.AppLimitSettings
import com.novaguard.domain.model.CustomSchedule
import com.novaguard.domain.model.InstalledAppInfo
import com.novaguard.domain.model.ModeSchedule
import com.novaguard.domain.model.TimeWindow
import com.novaguard.domain.usecase.AppLimitValidator
import com.novaguard.domain.usecase.TimeFormatter
import com.novaguard.ui.components.GradientButton
import com.novaguard.ui.components.InfoBanner
import com.novaguard.ui.components.NovaCard
import com.novaguard.ui.components.ScreenHeader
import com.novaguard.ui.components.SectionTitle
import com.novaguard.ui.components.TimePickerDialog
import com.novaguard.ui.theme.NovaColors

private val DAY_LABELS = listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun")

private enum class PickTarget { START, END }

@Composable
fun AppLimitsScreen(viewModel: AppLimitsViewModel) {
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val message by viewModel.message.collectAsStateWithLifecycle()
    val catalog by viewModel.catalog.collectAsStateWithLifecycle()

    Column(modifier = Modifier.fillMaxSize()) {
        ScreenHeader(title = "App Limits", subtitle = "Configure limits for the child device")
        val current = settings
        if (current == null) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = NovaColors.Cyan)
            }
        } else {
            AppLimitsContent(settings = current, viewModel = viewModel, message = message, catalog = catalog)
        }
    }
}

@Composable
private fun AppLimitsContent(
    settings: AppLimitSettings,
    viewModel: AppLimitsViewModel,
    message: String?,
    catalog: List<InstalledAppInfo>
) {
    var appDialogOpen by remember { mutableStateOf(false) }
    var editingApp by remember { mutableStateOf<AppLimit?>(null) }
    var scheduleDialogOpen by remember { mutableStateOf(false) }
    var pickerOpen by remember { mutableStateOf(false) }
    var catalogTarget by remember { mutableStateOf<InstalledAppInfo?>(null) }
    val dimmed = !settings.masterEnabled
    val iconByPackage = remember(catalog) { catalog.associateBy { it.packageName } }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            val appContext = LocalContext.current
            val backendMissing = remember { FirebaseApp.getApps(appContext).isEmpty() }
            InfoBanner(
                text = if (backendMissing) {
                    "Server not set up, so these settings stay on this phone only. See FIREBASE_SETUP.md."
                } else {
                    "Settings are saved on this phone. Tap Send to child device to apply them on " +
                        "the paired child phone."
                },
                icon = if (backendMissing) Icons.Filled.CloudOff else Icons.Filled.Info,
                color = if (backendMissing) NovaColors.Warning else NovaColors.Blue
            )
        }
        if (message != null) {
            item {
                InfoBanner(
                    text = message,
                    icon = Icons.Filled.Info,
                    color = NovaColors.Blue,
                    onDismiss = viewModel::dismissMessage
                )
            }
        }
        item {
            NovaCard(modifier = Modifier.fillMaxWidth()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.HourglassBottom, contentDescription = null, tint = NovaColors.Cyan)
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text("App Limits", style = MaterialTheme.typography.titleMedium)
                        Text(
                            if (settings.masterEnabled) "Enabled" else "Off",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = settings.masterEnabled,
                        onCheckedChange = viewModel::setMasterEnabled
                    )
                }
            }
        }
        item {
            DailyLimitCard(
                minutes = settings.deviceDailyLimitMinutes ?: 0,
                dimmed = dimmed,
                onCommit = viewModel::setDeviceDailyLimit
            )
        }
        item {
            ModeCard(
                title = "Study Mode",
                description = "Limit distractions during study hours.",
                icon = Icons.Filled.School,
                schedule = settings.studyMode,
                dimmed = dimmed,
                onChange = viewModel::setStudyMode
            )
        }
        item {
            ModeCard(
                title = "Sleep Mode",
                description = "Restrict usage overnight.",
                icon = Icons.Filled.Bedtime,
                schedule = settings.sleepMode,
                dimmed = dimmed,
                onChange = viewModel::setSleepMode
            )
        }

        item {
            SectionHeaderWithAdd(title = "Individual app limits", onAdd = { pickerOpen = true })
        }
        if (settings.appLimits.isEmpty()) {
            item {
                EmptyHint(
                    "No app limits yet. Tap + to pick an app from the connected child device, " +
                        "by its real name and icon."
                )
            }
        } else {
            items(settings.appLimits, key = { it.id }) { app ->
                AppLimitRow(
                    app = app,
                    iconPng = iconByPackage[app.packageName]?.iconPng,
                    dimmed = dimmed,
                    onToggle = { viewModel.setAppLimitEnabled(app.id, it) },
                    onEdit = {
                        val fromCatalog = iconByPackage[app.packageName]
                        if (fromCatalog != null) {
                            catalogTarget = fromCatalog
                        } else {
                            editingApp = app
                            appDialogOpen = true
                        }
                    },
                    onDelete = { viewModel.removeAppLimit(app.id) }
                )
            }
        }

        item {
            SectionHeaderWithAdd(title = "Custom time schedules", onAdd = { scheduleDialogOpen = true })
        }
        if (settings.customSchedules.isEmpty()) {
            item { EmptyHint("No schedules yet. Add one to define blocked hours on chosen days.") }
        } else {
            items(settings.customSchedules, key = { it.id }) { schedule ->
                ScheduleRow(
                    schedule = schedule,
                    dimmed = dimmed,
                    onToggle = { viewModel.setScheduleEnabled(schedule.id, it) },
                    onDelete = { viewModel.removeSchedule(schedule.id) }
                )
            }
        }

        item {
            GradientButton(
                text = "SEND TO CHILD DEVICE",
                icon = Icons.AutoMirrored.Filled.Send,
                onClick = viewModel::pushToChild,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }

    if (pickerOpen) {
        AppPickerDialog(
            apps = catalog,
            existingLimits = settings.appLimits,
            onPick = { app ->
                pickerOpen = false
                catalogTarget = app
            },
            onManualEntry = {
                pickerOpen = false
                editingApp = null
                appDialogOpen = true
            },
            onDismiss = { pickerOpen = false }
        )
    }
    catalogTarget?.let { app ->
        CatalogAppLimitDialog(
            app = app,
            current = settings.appLimits.firstOrNull { it.packageName == app.packageName },
            onBlock = {
                viewModel.applyCatalogAppLimit(app, 0)
                catalogTarget = null
            },
            onSetMinutes = { minutes ->
                viewModel.applyCatalogAppLimit(app, minutes)
                catalogTarget = null
            },
            onClear = {
                viewModel.clearCatalogAppLimit(app)
                catalogTarget = null
            },
            onDismiss = { catalogTarget = null }
        )
    }
    if (appDialogOpen) {
        AppLimitDialog(
            initial = editingApp,
            onSave = { label, pkg, minutes ->
                viewModel.saveAppLimit(editingApp?.id, label, pkg, minutes)
                appDialogOpen = false
            },
            onDismiss = { appDialogOpen = false }
        )
    }
    if (scheduleDialogOpen) {
        ScheduleDialog(
            onSave = { name, days, window ->
                viewModel.addSchedule(name, days, window)
                scheduleDialogOpen = false
            },
            onDismiss = { scheduleDialogOpen = false }
        )
    }
}

@Composable
private fun SectionHeaderWithAdd(title: String, onAdd: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        SectionTitle(title, modifier = Modifier.weight(1f))
        TextButton(onClick = onAdd) {
            Icon(Icons.Filled.Add, contentDescription = null)
            Spacer(Modifier.width(4.dp))
            Text("Add")
        }
    }
}

@Composable
private fun EmptyHint(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
}

@Composable
private fun DailyLimitCard(minutes: Int, dimmed: Boolean, onCommit: (Int) -> Unit) {
    var sliderValue by remember(minutes) { mutableFloatStateOf(minutes.toFloat()) }
    NovaCard(modifier = Modifier
        .fillMaxWidth()
        .alpha(if (dimmed) 0.6f else 1f)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Filled.PhoneAndroid, contentDescription = null, tint = NovaColors.Cyan)
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text("Daily device limit", style = MaterialTheme.typography.titleMedium)
                Text(
                    "Total screen time per day",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Text(
                TimeFormatter.duration(sliderValue.toInt()),
                fontWeight = FontWeight.Bold,
                color = NovaColors.Cyan
            )
        }
        Slider(
            value = sliderValue,
            onValueChange = { sliderValue = it },
            onValueChangeFinished = { onCommit(sliderValue.toInt()) },
            valueRange = 0f..480f,
            steps = 31
        )
    }
}

@Composable
private fun ModeCard(
    title: String,
    description: String,
    icon: ImageVector,
    schedule: ModeSchedule,
    dimmed: Boolean,
    onChange: (ModeSchedule) -> Unit
) {
    var picking by remember { mutableStateOf<PickTarget?>(null) }
    NovaCard(modifier = Modifier
        .fillMaxWidth()
        .alpha(if (dimmed) 0.6f else 1f)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, contentDescription = null, tint = NovaColors.Cyan)
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleMedium)
                Text(
                    description,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Switch(
                checked = schedule.enabled,
                onCheckedChange = { onChange(schedule.copy(enabled = it)) }
            )
        }
        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(onClick = { picking = PickTarget.START }, modifier = Modifier.weight(1f)) {
                Text("From ${TimeFormatter.clock(schedule.window.startMinuteOfDay)}")
            }
            OutlinedButton(onClick = { picking = PickTarget.END }, modifier = Modifier.weight(1f)) {
                Text("To ${TimeFormatter.clock(schedule.window.endMinuteOfDay)}")
            }
        }
    }
    picking?.let { target ->
        val initial = if (target == PickTarget.START) {
            schedule.window.startMinuteOfDay
        } else {
            schedule.window.endMinuteOfDay
        }
        TimePickerDialog(
            title = if (target == PickTarget.START) "$title starts" else "$title ends",
            initialMinutes = initial,
            onConfirm = { minutes ->
                val window = if (target == PickTarget.START) {
                    schedule.window.copy(startMinuteOfDay = minutes)
                } else {
                    schedule.window.copy(endMinuteOfDay = minutes)
                }
                onChange(schedule.copy(window = window))
                picking = null
            },
            onDismiss = { picking = null }
        )
    }
}

@Composable
private fun AppLimitRow(
    app: AppLimit,
    iconPng: ByteArray?,
    dimmed: Boolean,
    onToggle: (Boolean) -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    NovaCard(modifier = Modifier
        .fillMaxWidth()
        .alpha(if (dimmed) 0.6f else 1f), onClick = onEdit) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            AppIcon(iconPng, size = 40.dp)
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(app.appLabel, style = MaterialTheme.typography.titleMedium)
                Text(
                    if (app.dailyLimitMinutes <= 0) "Blocked completely" else
                        "${TimeFormatter.duration(app.dailyLimitMinutes)} per day",
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (app.dailyLimitMinutes <= 0) NovaColors.Danger else NovaColors.Cyan
                )
            }
            Switch(checked = app.enabled, onCheckedChange = onToggle)
            IconButton(onClick = onDelete) {
                Icon(Icons.Filled.Delete, contentDescription = "Remove ${app.appLabel}", tint = NovaColors.Danger)
            }
        }
    }
}

/** Decodes the child-reported icon once per byte array identity; falls back to a generic glyph. */
@Composable
private fun AppIcon(png: ByteArray?, size: Dp) {
    val bitmap = remember(png) {
        png?.let { bytes ->
            try {
                BitmapFactory.decodeByteArray(bytes, 0, bytes.size)?.asImageBitmap()
            } catch (e: Exception) {
                null
            }
        }
    }
    if (bitmap != null) {
        Image(
            bitmap = bitmap,
            contentDescription = null,
            modifier = Modifier.size(size).clip(RoundedCornerShape(10.dp))
        )
    } else {
        Box(
            modifier = Modifier
                .size(size)
                .clip(RoundedCornerShape(10.dp))
                .background(NovaColors.Outline),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                Icons.Filled.Android,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(size * 0.6f)
            )
        }
    }
}

private fun catalogStatusText(limit: AppLimit?): String = when {
    limit == null -> "No limit"
    !limit.enabled -> "Limit off"
    limit.dailyLimitMinutes <= 0 -> "Blocked"
    else -> "${TimeFormatter.duration(limit.dailyLimitMinutes)} per day"
}

/** Lets the parent pick a real app from the paired child device instead of typing a package name. */
@Composable
private fun AppPickerDialog(
    apps: List<InstalledAppInfo>,
    existingLimits: List<AppLimit>,
    onPick: (InstalledAppInfo) -> Unit,
    onManualEntry: () -> Unit,
    onDismiss: () -> Unit
) {
    var query by remember { mutableStateOf("") }
    val filtered = remember(apps, query) {
        if (query.isBlank()) apps else apps.filter { it.label.contains(query, ignoreCase = true) }
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Choose an app") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    label = { Text("Search") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                if (apps.isEmpty()) {
                    Text(
                        "No app list yet from the child device. It is sent automatically within a " +
                            "few minutes of pairing, and refreshed every few hours after that.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    Box(modifier = Modifier.heightIn(max = 360.dp)) {
                        LazyColumn(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            items(filtered, key = { it.packageName }) { app ->
                                val current = existingLimits.firstOrNull { it.packageName == app.packageName }
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { onPick(app) }
                                        .padding(vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    AppIcon(app.iconPng, size = 36.dp)
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(app.label, style = MaterialTheme.typography.bodyLarge)
                                        Text(
                                            catalogStatusText(current),
                                            style = MaterialTheme.typography.labelMedium,
                                            color = if (current == null) MaterialTheme.colorScheme.onSurfaceVariant
                                                else NovaColors.Cyan
                                        )
                                    }
                                }
                            }
                            if (filtered.isEmpty() && apps.isNotEmpty()) {
                                item {
                                    Text(
                                        "No app matches \"$query\".",
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(vertical = 12.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onManualEntry) { Text("Enter manually") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Close") } }
    )
}

/** Set a daily minutes budget or block this catalog app completely. */
@Composable
private fun CatalogAppLimitDialog(
    app: InstalledAppInfo,
    current: AppLimit?,
    onBlock: () -> Unit,
    onSetMinutes: (Int) -> Unit,
    onClear: () -> Unit,
    onDismiss: () -> Unit
) {
    var minutes by remember(app.packageName) {
        mutableIntStateOf(current?.dailyLimitMinutes?.takeIf { it > 0 } ?: 60)
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                AppIcon(app.iconPng, size = 28.dp)
                Text(app.label)
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    "Daily limit: ${TimeFormatter.duration(minutes)}",
                    style = MaterialTheme.typography.titleMedium
                )
                Slider(
                    value = minutes.toFloat(),
                    onValueChange = { minutes = it.toInt() },
                    valueRange = 5f..480f
                )
                OutlinedButton(onClick = onBlock, modifier = Modifier.fillMaxWidth()) {
                    Text("Block completely instead")
                }
                if (current != null) {
                    TextButton(onClick = onClear) {
                        Text("Remove limit (unrestricted)", color = NovaColors.Danger)
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = { onSetMinutes(minutes) }) { Text("Save timer") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
private fun ScheduleRow(
    schedule: CustomSchedule,
    dimmed: Boolean,
    onToggle: (Boolean) -> Unit,
    onDelete: () -> Unit
) {
    val daysText = if (schedule.days.size == 7) {
        "Every day"
    } else {
        schedule.days.sorted().joinToString(", ") { DAY_LABELS[it - 1] }
    }
    NovaCard(modifier = Modifier
        .fillMaxWidth()
        .alpha(if (dimmed) 0.6f else 1f)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Filled.Schedule, contentDescription = null, tint = NovaColors.Cyan)
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(schedule.name, style = MaterialTheme.typography.titleMedium)
                Text(
                    "${TimeFormatter.clock(schedule.window.startMinuteOfDay)} – " +
                        TimeFormatter.clock(schedule.window.endMinuteOfDay),
                    style = MaterialTheme.typography.bodyMedium,
                    color = NovaColors.Cyan
                )
                Text(
                    daysText,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Switch(checked = schedule.enabled, onCheckedChange = onToggle)
            IconButton(onClick = onDelete) {
                Icon(Icons.Filled.Delete, contentDescription = "Remove ${schedule.name}", tint = NovaColors.Danger)
            }
        }
    }
}

@Composable
private fun AppLimitDialog(
    initial: AppLimit?,
    onSave: (label: String, packageName: String, minutes: Int) -> Unit,
    onDismiss: () -> Unit
) {
    var label by remember { mutableStateOf(initial?.appLabel ?: "") }
    var packageName by remember { mutableStateOf(initial?.packageName ?: "") }
    var minutesText by remember { mutableStateOf(initial?.dailyLimitMinutes?.toString() ?: "60") }

    val minutes = minutesText.toIntOrNull()
    val packageValid = AppLimitValidator.isValidPackageName(packageName.trim())
    val minutesValid = minutes != null && AppLimitValidator.isValidDailyMinutes(minutes)
    val canSave = label.isNotBlank() && packageValid && minutesValid

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "Add app limit" else "Edit app limit") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = label,
                    onValueChange = { label = it },
                    label = { Text("App name") },
                    singleLine = true
                )
                OutlinedTextField(
                    value = packageName,
                    onValueChange = { packageName = it },
                    label = { Text("Package name") },
                    placeholder = { Text("com.example.app") },
                    isError = packageName.isNotBlank() && !packageValid,
                    supportingText = {
                        if (packageName.isNotBlank() && !packageValid) Text("Enter a valid package name")
                    },
                    singleLine = true
                )
                OutlinedTextField(
                    value = minutesText,
                    onValueChange = { input -> minutesText = input.filter { it.isDigit() }.take(4) },
                    label = { Text("Daily limit (minutes)") },
                    isError = !minutesValid,
                    supportingText = { if (!minutesValid) Text("Enter 1 to 1440 minutes") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true
                )
            }
        },
        confirmButton = {
            TextButton(
                enabled = canSave,
                onClick = { onSave(label.trim(), packageName.trim(), minutes ?: 60) }
            ) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
private fun ScheduleDialog(
    onSave: (name: String, days: Set<Int>, window: TimeWindow) -> Unit,
    onDismiss: () -> Unit
) {
    var name by remember { mutableStateOf("") }
    var days by remember { mutableStateOf(setOf(1, 2, 3, 4, 5)) }
    var start by remember { mutableIntStateOf(20 * 60) }
    var end by remember { mutableIntStateOf(21 * 60) }
    var picking by remember { mutableStateOf<PickTarget?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add schedule") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Schedule name") },
                    singleLine = true
                )
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    DAY_LABELS.forEachIndexed { index, label ->
                        val day = index + 1
                        FilterChip(
                            selected = day in days,
                            onClick = { days = if (day in days) days - day else days + day },
                            label = { Text(label) }
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = { picking = PickTarget.START }, modifier = Modifier.weight(1f)) {
                        Text("From ${TimeFormatter.clock(start)}")
                    }
                    OutlinedButton(onClick = { picking = PickTarget.END }, modifier = Modifier.weight(1f)) {
                        Text("To ${TimeFormatter.clock(end)}")
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                enabled = name.isNotBlank() && days.isNotEmpty() && start != end,
                onClick = { onSave(name.trim(), days, TimeWindow(start, end)) }
            ) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )

    picking?.let { target ->
        TimePickerDialog(
            title = if (target == PickTarget.START) "Start time" else "End time",
            initialMinutes = if (target == PickTarget.START) start else end,
            onConfirm = { minutes ->
                if (target == PickTarget.START) start = minutes else end = minutes
                picking = null
            },
            onDismiss = { picking = null }
        )
    }
}
