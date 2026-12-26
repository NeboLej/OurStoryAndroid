package com.nebo.ourstory.UI.SettingScreen

import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import com.nebo.ourstory.Repositories.Room.BackupConflictPolicy
import com.nebo.ourstory.Resources.Font.Font
import com.nebo.ourstory.Services.LocalColors
import com.nebo.ourstory.Services.LocalL10n
import com.nebo.ourstory.UI.Components.BackButton
import com.nebo.ourstory.UI.SettingScreen.CloudBackupScreenAction.*
import java.time.ZoneId
import java.time.format.DateTimeFormatter

private const val backupType = "application/octet-stream"

@Composable
fun CloudBackupScreen(store: CloudBackupScreenStore) {
    val state = store.state
    val strings = LocalL10n.current
    val colors = LocalColors.current
    val ink = colors.textMulticolor
    val context = LocalContext.current
    val locale = LocalConfiguration.current.locales[0]
    val format = remember(locale) { DateTimeFormatter.ofPattern("d MMM yyyy, HH:mm", locale).withZone(ZoneId.systemDefault()) }
    val back = { store.send(Back) }
    BackHandler(onBack = back)
    var exportName by rememberSaveable { mutableStateOf("") }
    val create = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument(backupType)) {
        if (it != null) store.send(ExportFile(exportName, it))
    }
    val open = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) {
        if (it != null) store.send(ImportFile(it))
    }
    fun launch(block: () -> Unit) {
        try {
            block()
        } catch (_: ActivityNotFoundException) {
            store.send(FileActionFailed)
        } catch (_: SecurityException) {
            store.send(FileActionFailed)
        }
    }
    Column(Modifier.fillMaxSize().background(colors.backgroundFill).safeDrawingPadding()) {
        BackButton(!state.busy, back)
        Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp)) {
            Text(strings.backupsTitle, style = Font.mySemiBold(32), color = ink)
            Text(strings.backupDescription, Modifier.padding(top = 16.dp, bottom = 8.dp),
                style = Font.myRegular(13), color = ink.copy(alpha = 0.7f))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                ProfileAction(strings.backupCreate, !state.busy) { store.send(CreateBackup) }
                ProfileAction(strings.backupImport, !state.busy) { launch { open.launch(arrayOf("*/*")) } }
            }
            Box(Modifier.fillMaxWidth().height(16.dp), contentAlignment = Alignment.Center) {
                if (state.busy) LinearProgressIndicator(Modifier.fillMaxWidth(), color = colors.myPrimatyMulticolor)
            }
            if (state.backups.isEmpty() && !state.busy) {
                Text(strings.backupEmpty, style = Font.myRegular(14), color = ink.copy(alpha = 0.6f))
            }
            state.backups.forEach { backup ->
                key(backup.file.name) {
                    val expanded = state.expanded == backup
                    Row(Modifier.fillMaxWidth().testTag("backup-${backup.file.name}").clickable(enabled = !state.busy, role = Role.Button,
                        interactionSource = null, indication = null) { store.send(ToggleBackup(backup)) }
                        .heightIn(min = 48.dp), verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Symbol(Glyph.Drive, ink)
                        Text(format.format(backup.date), Modifier.weight(1f), style = Font.myMedium(15), color = ink)
                        Symbol(Glyph.Chevron, ink, Modifier.size(14.dp).rotate(if (expanded) -90f else 90f))
                    }
                    val details = state.details.takeIf { expanded }
                    AnimatedVisibility(details != null) {
                        if (details != null) Column(Modifier.padding(bottom = 12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Count(strings.backupStories, details.noteCount)
                            Count(strings.backupFriends, details.friendCount)
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                ProfileAction(strings.backupDownload, !state.busy) {
                                    exportName = backup.file.name
                                    launch { create.launch(exportName) }
                                }
                                ProfileAction(strings.backupShare, !state.busy) {
                                    launch {
                                        val uri = FileProvider.getUriForFile(context, context.packageName + ".backups", backup.file)
                                        val share = Intent(Intent.ACTION_SEND).apply {
                                            type = backupType
                                            putExtra(Intent.EXTRA_STREAM, uri)
                                            clipData = ClipData.newRawUri(backup.file.name, uri)
                                            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                        }
                                        context.startActivity(Intent.createChooser(share, strings.backupShare))
                                    }
                                }
                                ProfileAction(strings.backupRestore, !state.busy) { store.send(Restore) }
                            }
                        }
                    }
                    HorizontalDivider(thickness = 0.5.dp, color = ink.copy(alpha = 0.2f))
                }
            }
        }
    }
    state.notice?.let { notice ->
        val dismiss = { store.send(DismissNotice) }
        val conflict = notice == BackupNotice.Conflict
        val title = when (notice) {
            BackupNotice.Imported -> strings.backupImportSuccessTitle
            BackupNotice.Restored -> strings.restoreComplete
            BackupNotice.Conflict -> strings.restoreConflicts
            else -> strings.backupError
        }
        val message = when (notice) {
            BackupNotice.Imported -> strings.backupImportSuccessMessage
            BackupNotice.Invalid -> strings.restoreInvalid
            BackupNotice.Conflict -> strings.restoreConflictDescription
            BackupNotice.Failed -> strings.backupFailed
            BackupNotice.Restored -> null
        }
        AlertDialog(onDismissRequest = dismiss, title = { Text(title, style = Font.mySemiBold(20)) },
            text = { if (message != null) Text(message, style = Font.myRegular(15)) },
            confirmButton = {
                if (conflict) TextButton(onClick = { store.send(ResolveConflict(BackupConflictPolicy.Replace)) }) {
                    Text(strings.restoreReplace, color = colors.myAccentColor1)
                } else TextButton(onClick = dismiss) { Text("OK") }
            },
            dismissButton = {
                if (conflict) FlowRow {
                    TextButton(onClick = dismiss) { Text(strings.cancel) }
                    TextButton(onClick = { store.send(ResolveConflict(BackupConflictPolicy.Skip)) }) { Text(strings.restoreSkip) }
                }
            })
    }
}

@Composable
private fun Count(label: String, count: Int) {
    val ink = LocalColors.current.textMulticolor.copy(alpha = 0.7f)
    Row {
        Text(label, Modifier.weight(1f), style = Font.myRegular(13), color = ink)
        Text(count.toString(), style = Font.myRegular(13), color = ink)
    }
}
