package com.nebo.ourstory.UI.SettingScreen

import com.nebo.ourstory.Services.BackupDetails
import com.nebo.ourstory.Services.DatabaseBackup

enum class BackupNotice { Imported, Restored, Conflict, Invalid, Failed }

data class CloudBackupScreenState(
    val backups: List<DatabaseBackup> = emptyList(),
    val expanded: DatabaseBackup? = null,
    val details: BackupDetails? = null,
    val busy: Boolean = false,
    val notice: BackupNotice? = null
)
