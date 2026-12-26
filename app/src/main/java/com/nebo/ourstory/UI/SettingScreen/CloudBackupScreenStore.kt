package com.nebo.ourstory.UI.SettingScreen

import android.content.ContentResolver
import android.net.Uri
import android.provider.OpenableColumns
import androidx.compose.runtime.*
import androidx.lifecycle.viewModelScope
import com.nebo.ourstory.App.AppStoreProtocol
import com.nebo.ourstory.Repositories.Room.BackupConflicts
import com.nebo.ourstory.Services.BackupService
import com.nebo.ourstory.UI.Base.BaseStore
import kotlinx.coroutines.*

class CloudBackupScreenStore(
    appStore: AppStoreProtocol,
    private val service: BackupService,
    private val resolver: ContentResolver
) : BaseStore(appStore) {
    var state by mutableStateOf(CloudBackupScreenState())
        private set

    init { send(CloudBackupScreenAction.Load) }

    fun send(action: CloudBackupScreenAction) {
        if (state.busy) return
        when (action) {
            CloudBackupScreenAction.Back -> appStore.appCoordinator.back()
            CloudBackupScreenAction.DismissNotice -> state = state.copy(notice = null)
            CloudBackupScreenAction.FileActionFailed -> state = state.copy(notice = BackupNotice.Failed)
            else -> {
                state = state.copy(busy = true, notice = null)
                viewModelScope.launch {
                    try {
                        perform(action)
                    } catch (cancelled: CancellationException) {
                        throw cancelled
                    } catch (_: BackupConflicts) {
                        state = state.copy(notice = BackupNotice.Conflict)
                    } catch (_: Exception) {
                        val invalid = action is CloudBackupScreenAction.ImportFile || action is CloudBackupScreenAction.ToggleBackup
                        state = state.copy(notice = if (invalid) BackupNotice.Invalid else BackupNotice.Failed)
                    } finally {
                        state = state.copy(busy = false)
                    }
                }
            }
        }
    }

    private suspend fun perform(action: CloudBackupScreenAction) {
        when (action) {
            CloudBackupScreenAction.Load -> state = state.copy(backups = service.list())
            CloudBackupScreenAction.CreateBackup -> {
                service.create()
                state = CloudBackupScreenState(backups = service.list())
            }
            is CloudBackupScreenAction.ToggleBackup -> {
                val selected = action.backup.takeUnless { it == state.expanded }
                state = state.copy(expanded = selected, details = null)
                if (selected != null) state = state.copy(details = service.details(selected))
            }
            is CloudBackupScreenAction.ImportFile -> {
                val uri = action.uri
                val name = withContext(Dispatchers.IO) { displayName(uri) }
                service.importBackup(name) { checkNotNull(resolver.openInputStream(uri)) }
                state = CloudBackupScreenState(backups = service.list(), notice = BackupNotice.Imported)
            }
            is CloudBackupScreenAction.ExportFile -> {
                require(action.uri.scheme == ContentResolver.SCHEME_CONTENT)
                val backup = state.backups.single { it.file.name == action.fileName }
                service.export(backup) { checkNotNull(resolver.openOutputStream(action.uri, "wt")) }
            }
            CloudBackupScreenAction.Restore, is CloudBackupScreenAction.ResolveConflict -> {
                val policy = (action as? CloudBackupScreenAction.ResolveConflict)?.policy
                val contents = service.read(checkNotNull(state.expanded))
                appStore.restoreBackup(contents, policy)
                state = state.copy(notice = BackupNotice.Restored)
            }
            else -> error("Expected a file operation")
        }
    }

    private fun displayName(uri: Uri): String {
        require(uri.scheme == ContentResolver.SCHEME_CONTENT)
        return resolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use {
            if (it.moveToFirst()) it.getString(0) else null
        } ?: uri.lastPathSegment.orEmpty()
    }
}
