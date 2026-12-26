package com.nebo.ourstory.UI.SettingScreen

import android.net.Uri
import com.nebo.ourstory.Repositories.Room.BackupConflictPolicy
import com.nebo.ourstory.Services.DatabaseBackup

sealed interface CloudBackupScreenAction {
    data object Load : CloudBackupScreenAction
    data object CreateBackup : CloudBackupScreenAction
    data class ToggleBackup(val backup: DatabaseBackup) : CloudBackupScreenAction
    data class ImportFile(val uri: Uri) : CloudBackupScreenAction
    data class ExportFile(val fileName: String, val uri: Uri) : CloudBackupScreenAction
    data object Restore : CloudBackupScreenAction
    data class ResolveConflict(val policy: BackupConflictPolicy) : CloudBackupScreenAction
    data object DismissNotice : CloudBackupScreenAction
    data object FileActionFailed : CloudBackupScreenAction
    data object Back : CloudBackupScreenAction
}
