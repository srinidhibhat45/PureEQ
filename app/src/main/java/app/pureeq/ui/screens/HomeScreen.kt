package app.pureeq.ui.screens

import android.Manifest
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings as AndroidSettings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Bluetooth
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.IosShare
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Speaker
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.Usb
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import app.pureeq.ui.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.LineBreak
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.pureeq.BuildConfig
import app.pureeq.R
import app.pureeq.audio.OutputDevice
import app.pureeq.profile.ListeningMode
import app.pureeq.profile.OutputStates
import app.pureeq.profile.Profile
import app.pureeq.profile.ProfileEq
import app.pureeq.system.EqRuntime
import app.pureeq.system.SystemEqStatus
import app.pureeq.ui.AppViewModel
import app.pureeq.ui.Screen
import app.pureeq.ui.components.AdaptiveButtons
import app.pureeq.ui.components.ChartCurve
import app.pureeq.ui.components.EqChart
import app.pureeq.ui.components.ListeningOrb
import app.pureeq.ui.components.LogoMark
import app.pureeq.ui.components.ModeSelector
import app.pureeq.ui.components.PrimaryButton
import app.pureeq.ui.components.SectionCard
import app.pureeq.ui.components.switchRow
import app.pureeq.ui.doesRes
import app.pureeq.ui.outputInText
import app.pureeq.ui.outputList
import app.pureeq.ui.outputName
import app.pureeq.ui.titleRes
import app.pureeq.ui.theme.EarColors
import app.pureeq.ui.theme.StatusColors
import app.pureeq.ui.theme.logoGradient
import app.pureeq.update.UpdateState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

fun deviceIcon(d: OutputDevice?): ImageVector = when (d?.kind) {
    OutputDevice.Kind.BLUETOOTH -> Icons.Rounded.Bluetooth
    OutputDevice.Kind.USB -> Icons.Rounded.Usb
    OutputDevice.Kind.SPEAKER -> Icons.Rounded.Speaker
    else -> Icons.Rounded.Headphones
}

@Composable
fun HomeScreen(vm: AppViewModel) {
    val profiles by vm.store.profiles.collectAsStateWithLifecycle()
    val activeId by vm.store.activeId.collectAsStateWithLifecycle()
    val settings by vm.store.settings.collectAsStateWithLifecycle()
    val status by vm.systemStatus.collectAsStateWithLifecycle()
    val live by EqRuntime.autoMode.collectAsStateWithLifecycle()
    val output by vm.output.collectAsStateWithLifecycle()
    val update by vm.updates.collectAsStateWithLifecycle()
    val installAllowed by vm.installAllowed.collectAsStateWithLifecycle()
    val promptDismissed by vm.updatePromptDismissed.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val active = profiles.firstOrNull { it.id == activeId } ?: profiles.firstOrNull()
    // Only the GitHub build updates itself; in the Play build these cards are compiled out.
    val updateBusy = BuildConfig.SELF_UPDATER && (update is UpdateState.Downloading || update is UpdateState.Ready || update is UpdateState.Installing)
    val askToAllow = BuildConfig.SELF_UPDATER && !installAllowed && !promptDismissed && !updateBusy && update !is UpdateState.Disabled

    val notifPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { vm.setSystemEq(true) }
    val enableSystemEq = {
        if (Build.VERSION.SDK_INT >= 33) notifPermission.launch(Manifest.permission.POST_NOTIFICATIONS) else vm.setSystemEq(true)
    }
    LaunchedEffect(active?.id) { if (active != null && activeId == null) vm.setActive(active.id) }

    LazyColumn(
        Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                LogoMark(size = 34.dp)
                Spacer(Modifier.width(12.dp))
                Text("PureEQ", style = MaterialTheme.typography.headlineMedium, modifier = Modifier.weight(1f))
                IconButton(onClick = { vm.go(Screen.Settings) }) { Icon(Icons.Rounded.Settings, stringResource(R.string.home_settings)) }
            }
        }
        if (updateBusy) {
            item { UpdateCard(update, onInstall = vm::installUpdate) }
        }
        if (active == null) {
            item { WelcomeCard(onStart = vm::startNewProfile) }
            if (askToAllow) item { AllowUpdatesCard(onAllow = { openInstallSettings(context) }, onDismiss = vm::dismissUpdatePrompt) }
        } else {
            item {
                PowerCard(
                    output = output,
                    enabled = settings.outputs.isOn(output, profiles),
                    offText = offText(output, settings.outputs, profiles),
                    status = status,
                    onToggle = { if (it) enableSystemEq() else vm.setSystemEq(false) },
                )
            }
            item {
                ActiveProfileCard(
                    profile = active,
                    output = output,
                    live = live,
                    onMode = { vm.setMode(active.id, it) },
                    onAuto = { vm.setAuto(active.id) },
                    onEdit = { vm.go(Screen.Editor(active.id)) },
                    onExport = { vm.go(Screen.Export(active.id)) },
                    successor = vm.store.successorOf(active.id),
                    onDelete = { vm.deleteProfile(active.id) },
                )
            }
            if (askToAllow) item { AllowUpdatesCard(onAllow = { openInstallSettings(context) }, onDismiss = vm::dismissUpdatePrompt) }
            val others = profiles.filter { it.id != active.id }
            if (others.isNotEmpty()) {
                item {
                    Text(stringResource(R.string.home_other_profiles), style = MaterialTheme.typography.titleSmall, modifier = Modifier.padding(top = 6.dp))
                }
                items(others, key = { it.id }) { p ->
                    ProfileRow(
                        p,
                        onActivate = { vm.setActive(p.id) },
                        onEdit = { vm.go(Screen.Editor(p.id)) },
                        onExport = { vm.go(Screen.Export(p.id)) },
                        onDelete = { vm.deleteProfile(p.id) },
                    )
                }
            }
            item {
                OutlinedButton(
                    onClick = vm::startNewProfile,
                    modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp).padding(top = 4.dp),
                    shape = RoundedCornerShape(16.dp),
                ) {
                    Icon(Icons.Rounded.Add, null)
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(R.string.home_new_profile))
                }
            }
        }
    }
}

/** A new version downloading, ready, or installing. */
@Composable
private fun UpdateCard(state: UpdateState, onInstall: () -> Unit) {
    SectionCard {
        when (state) {
            is UpdateState.Downloading -> {
                UpdateTitle(stringResource(R.string.home_update_downloading, state.manifest.versionName))
                LinearProgressIndicator(progress = { state.fraction }, modifier = Modifier.fillMaxWidth())
            }
            is UpdateState.Ready -> {
                UpdateTitle(stringResource(R.string.home_update_ready, state.manifest.versionName))
                if (state.manifest.notes.isNotBlank()) {
                    Text(
                        state.manifest.notes,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 8,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                FilledTonalButton(onClick = onInstall, modifier = Modifier.fillMaxWidth()) { Text(stringResource(R.string.home_update_install)) }
                Text(
                    stringResource(R.string.home_update_note),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            is UpdateState.Installing -> {
                UpdateTitle(stringResource(R.string.home_update_installing, state.manifest.versionName))
                LinearProgressIndicator(Modifier.fillMaxWidth())
            }
            else -> Unit
        }
    }
}

/** Asks once for "Install unknown apps", which lets updates install without a trip through Files. */
@Composable
private fun AllowUpdatesCard(onAllow: () -> Unit, onDismiss: () -> Unit) {
    SectionCard {
        UpdateTitle(stringResource(R.string.home_allow_updates_title))
        Text(
            stringResource(if (Build.VERSION.SDK_INT >= 31) R.string.home_allow_updates_text else R.string.home_allow_updates_text_older),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            FilledTonalButton(onClick = onAllow) { Text(stringResource(R.string.home_allow)) }
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.home_not_now)) }
        }
    }
}

@Composable
private fun UpdateTitle(text: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(Icons.Rounded.SystemUpdate, null, Modifier.size(20.dp), tint = MaterialTheme.colorScheme.primary)
        Spacer(Modifier.width(10.dp))
        Text(text, style = MaterialTheme.typography.titleSmall)
    }
}

/** Android's "Install unknown apps" switch for PureEQ. */
fun openInstallSettings(context: Context) {
    runCatching { context.startActivity(Intent(AndroidSettings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:${context.packageName}"))) }
        .onFailure { runCatching { context.startActivity(Intent(AndroidSettings.ACTION_MANAGE_UNKNOWN_APP_SOURCES)) } }
}

@Composable
private fun WelcomeCard(onStart: () -> Unit) {
    SectionCard(padding = 22.dp) {
        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) { ListeningOrb(active = true, size = 150.dp) }
        // Centred under the centred orb, so the card reads as one symmetric block.
        Text(
            stringResource(R.string.home_welcome_title),
            style = MaterialTheme.typography.headlineSmall,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth(),
        )
        Text(
            stringResource(R.string.home_welcome_text),
            style = MaterialTheme.typography.bodyLarge.copy(lineBreak = LineBreak.Heading),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(Modifier.height(4.dp))
        PrimaryButton(stringResource(R.string.home_start), onStart)
    }
}

/**
 * The switch that matters most, first on the screen: PureEQ on or off for the output playing now.
 * The card takes the accent while it's on, so the state reads at a glance.
 */
@Composable
private fun PowerCard(
    output: OutputDevice,
    /** Whether the system-wide EQ is on for [output]. */
    enabled: Boolean,
    offText: String,
    status: SystemEqStatus,
    onToggle: (Boolean) -> Unit,
) {
    val lit = enabled && status !is SystemEqStatus.Failed
    val tint = if (lit) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
    Card(
        Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = if (lit) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainer),
    ) {
        Row(Modifier.switchRow(enabled, onChange = onToggle).padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(44.dp).clip(CircleShape).background(tint.copy(alpha = 0.16f)), contentAlignment = Alignment.Center) {
                Icon(deviceIcon(output), null, tint = tint)
            }
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f).padding(end = 12.dp)) {
                Text(
                    stringResource(R.string.home_apply_all_audio),
                    style = MaterialTheme.typography.titleMedium,
                    color = if (lit) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
                )
                val name = outputName(output.name)
                Text(
                    when {
                        enabled && status is SystemEqStatus.Failed -> status.message
                        enabled -> "$name · ${statusText(status)}"
                        offText == stringResource(R.string.home_off) -> "$name · $offText"
                        else -> offText
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = statusColor(enabled, status),
                )
            }
            Switch(checked = enabled, onCheckedChange = null)
        }
    }
}

@Composable
private fun ActiveProfileCard(
    profile: Profile,
    output: OutputDevice,
    /** Auto's pick for what's playing, when it has one. */
    live: ListeningMode?,
    onMode: (ListeningMode) -> Unit,
    onAuto: () -> Unit,
    onEdit: () -> Unit,
    onExport: () -> Unit,
    /** The profile that takes over if this one is deleted; null if it's the only one. */
    successor: Profile?,
    onDelete: () -> Unit,
) {
    val eq by produceState<ProfileEq?>(null, profile, live) { value = withContext(Dispatchers.Default) { ProfileEq(profile.playing(live)) } }
    var menu by remember { mutableStateOf(false) }
    var confirmDelete by remember { mutableStateOf(false) }
    SectionCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(profile.name, style = MaterialTheme.typography.titleLarge)
                // The mode shows in the chips below, so only the headphones (when not the name) and what made it.
                Text(profileSubtitle(profile, withMode = false), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Box {
                IconButton(onClick = { menu = true }) { Icon(Icons.Rounded.MoreVert, stringResource(R.string.home_more)) }
                DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                    DropdownMenuItem(text = { Text(stringResource(R.string.home_delete)) }, leadingIcon = { Icon(Icons.Rounded.Delete, null) }, onClick = { menu = false; confirmDelete = true })
                }
            }
        }
        eq?.let { e ->
            EqChart(curvesFor(e, MaterialTheme.colorScheme.primary), height = 130.dp)
        } ?: Spacer(Modifier.height(130.dp))
        if (profile.deviceName != null && output.isHeadphones && output.name != profile.deviceName) {
            Text(
                stringResource(R.string.home_made_for, outputName(profile.deviceName), outputName(output.name)),
                style = MaterialTheme.typography.bodySmall,
                color = StatusColors.Warn,
            )
        }
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        // Profiles from before modes are asked once; until then they play as they always did (Music).
        val mode = profile.mode
        if (mode == null && !profile.auto) {
            Text(stringResource(R.string.home_mode_ask_title), style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
            Text(
                stringResource(R.string.home_mode_ask_text, profile.deviceName?.let { outputName(it) } ?: profile.name),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        } else {
            Text(stringResource(R.string.home_mode_title), style = MaterialTheme.typography.titleSmall)
        }
        ModeSelector(mode, profile.auto, live, onMode, onAuto)
        val does = if (profile.auto) R.string.use_auto_does else mode?.doesRes
        if (does != null) {
            Text(stringResource(does), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Spacer(Modifier.height(2.dp))
        AdaptiveButtons {
            FilledTonalButton(onClick = onEdit, modifier = Modifier) {
                Icon(Icons.Rounded.Edit, null, Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(stringResource(R.string.home_fine_tune))
            }
            FilledTonalButton(onClick = onExport, modifier = Modifier) {
                Icon(Icons.Rounded.IosShare, null, Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(stringResource(R.string.home_export))
            }
        }
    }
    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text(stringResource(R.string.home_delete_title, profile.name)) },
            text = {
                Text(
                    if (successor != null) {
                        stringResource(R.string.home_delete_active_text, successor.name)
                    } else {
                        stringResource(R.string.home_delete_only_text)
                    },
                )
            },
            confirmButton = {
                TextButton(onClick = { confirmDelete = false; onDelete() }) { Text(stringResource(R.string.home_delete), color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = { TextButton(onClick = { confirmDelete = false }) { Text(stringResource(R.string.home_cancel)) } },
        )
    }
}

@Composable
private fun ProfileRow(p: Profile, onActivate: () -> Unit, onEdit: () -> Unit, onExport: () -> Unit, onDelete: () -> Unit) {
    var menu by remember { mutableStateOf(false) }
    var confirmDelete by remember { mutableStateOf(false) }
    Card(
        Modifier.fillMaxWidth().clickable(onClickLabel = stringResource(R.string.home_use_profile), role = Role.Button, onClick = onActivate),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
    ) {
        Row(Modifier.padding(start = 16.dp, top = 10.dp, bottom = 10.dp, end = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Rounded.Headphones, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text(p.name, style = MaterialTheme.typography.titleSmall)
                Text(profileSubtitle(p), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Box {
                IconButton(onClick = { menu = true }) { Icon(Icons.Rounded.MoreVert, stringResource(R.string.home_more)) }
                DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                    DropdownMenuItem(text = { Text(stringResource(R.string.home_use_profile)) }, onClick = { menu = false; onActivate() })
                    DropdownMenuItem(text = { Text(stringResource(R.string.home_fine_tune)) }, leadingIcon = { Icon(Icons.Rounded.Edit, null) }, onClick = { menu = false; onEdit() })
                    DropdownMenuItem(text = { Text(stringResource(R.string.home_export)) }, leadingIcon = { Icon(Icons.Rounded.IosShare, null) }, onClick = { menu = false; onExport() })
                    DropdownMenuItem(text = { Text(stringResource(R.string.home_delete)) }, leadingIcon = { Icon(Icons.Rounded.Delete, null) }, onClick = { menu = false; confirmDelete = true })
                }
            }
        }
    }
    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text(stringResource(R.string.home_delete_title, p.name)) },
            text = { Text(stringResource(R.string.home_delete_text)) },
            confirmButton = { TextButton(onClick = { confirmDelete = false; onDelete() }) { Text(stringResource(R.string.home_delete)) } },
            dismissButton = { TextButton(onClick = { confirmDelete = false }) { Text(stringResource(R.string.home_cancel)) } },
        )
    }
}

/** One curve in the logo's colours when both ears share the EQ, otherwise left (blue) and right (coral). */
@Composable
fun curvesFor(eq: ProfileEq, combined: Color): List<ChartCurve> {
    val same = eq.leftCurve.indices.all { kotlin.math.abs(eq.leftCurve[it] - eq.rightCurve[it]) < 0.05 }
    return if (same) {
        listOf(ChartCurve(eq.leftCurve, combined, fill = true, gradient = logoGradient()))
    } else {
        listOf(
            ChartCurve(eq.leftCurve, EarColors.Left, fill = true, label = stringResource(R.string.ear_left)),
            ChartCurve(eq.rightCurve, EarColors.Right, fill = true, label = stringResource(R.string.ear_right)),
        )
    }
}

/**
 * "Galaxy Buds2 Pro · Gaming · Ears + taste": the profile's headphones (left out when the profile is
 * named after them), its mode, and what made it.
 */
@Composable
internal fun profileSubtitle(p: Profile, withMode: Boolean = true): String {
    val kind = when {
        p.hearing != null -> stringResource(R.string.home_made_with_ears)
        else -> stringResource(R.string.home_made_with_taste)
    }
    val mode = if (!withMode) null else if (p.auto) stringResource(R.string.use_auto) else p.mode?.let { stringResource(it.titleRes) }
    val device = p.deviceName?.let { outputName(it) }?.takeIf { !it.equals(p.name.trim(), ignoreCase = true) }
    return listOfNotNull(device, mode, kind).joinToString(" · ")
}

@Composable
private fun statusText(s: SystemEqStatus): String = when (s) {
    is SystemEqStatus.Active ->
        if (s.global) stringResource(R.string.home_on_all_audio) else pluralStringResource(R.plurals.home_on_music_apps, s.sessions, s.sessions)
    is SystemEqStatus.Paused -> stringResource(R.string.home_paused)
    is SystemEqStatus.Failed -> s.message
    else -> stringResource(R.string.home_starting)
}

/**
 * The EQ is off for [output]: "Off for the phone speaker. On for Galaxy Buds2." when it's on for
 * other outputs, otherwise what turning it on would do.
 */
@Composable
internal fun offText(output: OutputDevice, outputs: OutputStates, profiles: List<Profile>): String {
    val onFor = outputs.onElsewhere(output, profiles)
    return when {
        onFor.isNotEmpty() -> stringResource(R.string.home_off_elsewhere, outputInText(OutputStates.keyOf(output)), outputList(onFor))
        output.kind == OutputDevice.Kind.SPEAKER -> stringResource(R.string.home_off_speaker)
        else -> stringResource(R.string.home_off)
    }
}

@Composable
private fun statusColor(enabled: Boolean, s: SystemEqStatus) = when {
    !enabled -> MaterialTheme.colorScheme.onSurfaceVariant
    s is SystemEqStatus.Failed -> StatusColors.Bad
    s is SystemEqStatus.Active -> MaterialTheme.colorScheme.primary
    else -> MaterialTheme.colorScheme.onSurfaceVariant
}
