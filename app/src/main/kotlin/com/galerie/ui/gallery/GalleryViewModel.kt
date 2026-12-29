package com.galerie.ui.gallery

import android.app.PendingIntent
import android.content.IntentSender
import android.net.Uri
import androidx.core.net.toUri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.galerie.GalerieApplication
import com.galerie.R
import com.galerie.data.cache.ThumbnailCache
import com.galerie.data.local.AppIcons
import com.galerie.data.local.NotASettingsFile
import com.galerie.data.local.BackupFolder
import com.galerie.data.local.BackupFolderMissing
import com.galerie.data.local.SettingsJson
import com.galerie.data.local.UserPreferencesRepository
import com.galerie.data.model.HomeTab
import com.galerie.data.model.MediaFilter
import com.galerie.data.model.MediaItem
import com.galerie.data.model.UserPreferences
import com.galerie.data.model.filteredBy
import com.galerie.data.model.sortedBy
import com.galerie.data.repository.FileRepository
import com.galerie.data.repository.MediaRepository
import com.galerie.data.repository.ShareRepository
import java.io.IOException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** What to copy into the backup folder. */
enum class BackupTask { Photos, Settings }

/** Lists are null while they are being loaded for the first time. */
@OptIn(ExperimentalCoroutinesApi::class)
class GalleryViewModel(
    private val repository: MediaRepository,
    private val files: FileRepository,
    private val sharing: ShareRepository,
    private val preferencesRepository: UserPreferencesRepository,
    private val backupFolder: BackupFolder,
    val appIcons: AppIcons,
    val thumbnails: ThumbnailCache,
) : ViewModel() {

    val preferences: StateFlow<UserPreferences?> =
        preferencesRepository.preferences.stateIn(viewModelScope, SharingStarted.Eagerly, null)

    private val reload = MutableStateFlow(0)

    val media: StateFlow<List<MediaItem>?> = combine(
        reload.flatMapLatest { repository.observeMedia() },
        preferences.filterNotNull().map { it.sortOrder }.distinctUntilChanged(),
    ) { items, order -> items.sortedBy(order) }
        .flowOn(Dispatchers.Default)
        .shared()

    val trash: StateFlow<List<MediaItem>?> =
        reload.flatMapLatest { repository.observeTrash() }.shared()

    private val _query = MutableStateFlow("")
    val query = _query.asStateFlow()

    private val _filter = MutableStateFlow(MediaFilter.All)
    val filter = _filter.asStateFlow()

    /** [media] narrowed down by the search text and the selected filter. */
    val results: StateFlow<List<MediaItem>?> =
        combine(media, _filter, _query) { items, filter, query -> items?.filteredBy(filter, query) }
            .flowOn(Dispatchers.Default)
            .shared()

    private val requestChannel = Channel<IntentSender>(Channel.BUFFERED)

    /** System dialogs to show. Report each outcome with [onRequestResult]. */
    val requests: Flow<IntentSender> = requestChannel.receiveAsFlow()

    private val messageChannel = Channel<Int>(Channel.BUFFERED)

    /** String resources to show briefly. */
    val messages: Flow<Int> = messageChannel.receiveAsFlow()

    /** What to share: content URIs and their common MIME type. */
    class Share(val uris: List<Uri>, val mimeType: String)

    private val shareChannel = Channel<Share>(Channel.BUFFERED)
    val shares: Flow<Share> = shareChannel.receiveAsFlow()

    private val _isLocked = MutableStateFlow(true)

    /** Only matters while the app lock is turned on. */
    val isLocked = _isLocked.asStateFlow()

    private val _isWorking = MutableStateFlow(false)

    /** True while files are copied, moved or compared. */
    val isWorking = _isWorking.asStateFlow()

    private val duplicateIds = MutableStateFlow<List<List<Long>>?>(null)

    /** Null until [findDuplicates] is done. Items that were removed since are left out. */
    val duplicates: StateFlow<List<List<MediaItem>>?> = combine(duplicateIds, media) { groups, items ->
        val byId = items.orEmpty().associateBy { it.id }
        groups?.map { ids -> ids.mapNotNull(byId::get) }?.filter { it.size > 1 }
    }.shared()

    private class Step(val request: () -> PendingIntent, val onApproved: suspend () -> Unit)

    private val steps = ArrayDeque<Step>()

    fun setQuery(text: String) {
        _query.value = text
    }

    fun setFilter(filter: MediaFilter) {
        _filter.value = filter
    }

    fun selectTab(tab: HomeTab) {
        _query.value = ""
        _filter.value = MediaFilter.All
        updatePreferences { it.copy(lastTab = tab) }
    }

    fun updatePreferences(change: (UserPreferences) -> UserPreferences) {
        viewModelScope.launch { preferencesRepository.update(change) }
    }

    /** Remembers [folder] for all backups and then runs [task], if there is one. */
    fun chooseBackupFolder(folder: Uri, task: BackupTask?) {
        viewModelScope.launch {
            work {
                val previous = preferences.filterNotNull().first().backupFolder?.toUri()
                backupFolder.remember(folder, previous)
                preferencesRepository.update { it.copy(backupFolder = folder.toString()) }
            }
            if (task != null) backUp(task, folder)
        }
    }

    /** Needs a folder, see [chooseBackupFolder]. */
    fun backUp(task: BackupTask) {
        val folder = preferences.value?.backupFolder?.toUri() ?: return
        viewModelScope.launch { backUp(task, folder) }
    }

    private suspend fun backUp(task: BackupTask, folder: Uri) = when (task) {
        BackupTask.Photos -> work(R.string.backed_up) {
            backupFolder.check(folder)
            files.backup(media.filterNotNull().first(), folder)
        }
        BackupTask.Settings -> work(R.string.settings_saved) {
            backupFolder.check(folder)
            val current = preferences.filterNotNull().first()
            backupFolder.saveSettings(folder, SettingsJson.write(current, appIcons.current.value))
        }
    }

    fun restoreSettings(file: Uri) {
        viewModelScope.launch {
            work(R.string.settings_restored) {
                val text = backupFolder.loadSettings(file)
                var icon = appIcons.current.value
                preferencesRepository.update { current ->
                    SettingsJson.read(text, current, icon).also { icon = it.icon }.preferences
                }
                // Last, as Android may close the app when its icon changes
                if (icon != appIcons.current.value) appIcons.select(icon)
            }
        }
    }

    /** Needed after the permission changed, which MediaStore does not report. */
    fun reload() = reload.update { it + 1 }

    fun setFavorite(items: List<MediaItem>, favorite: Boolean) =
        request(items, { repository.favoriteRequest(it, favorite) })

    fun setTrashed(items: List<MediaItem>, trashed: Boolean) =
        request(items, { repository.trashRequest(it, trashed) }, ::evict)

    fun delete(items: List<MediaItem>) =
        request(items, repository::deleteRequest, ::evict)

    fun rename(item: MediaItem, newName: String) =
        request(listOf(item), repository::writeRequest) { work { files.rename(item, newName) } }

    fun move(items: List<MediaItem>, folder: String) =
        request(items, repository::writeRequest) { chunk -> work { files.move(chunk, folder) } }

    fun copy(items: List<MediaItem>, folder: String) {
        viewModelScope.launch { work(R.string.copied) { files.copy(items, folder) } }
    }

    fun import(sources: List<Uri>) {
        if (sources.isEmpty()) return
        viewModelScope.launch { work(R.string.imported) { files.import(sources) } }
    }

    fun rotate(item: MediaItem) =
        request(listOf(item), repository::writeRequest) {
            work { files.rotate(item) }
            evict(it)
        }

    fun secureDelete(items: List<MediaItem>) =
        request(items, repository::writeRequest) { chunk ->
            work(R.string.securely_deleted) { files.secureDelete(chunk) }
            evict(chunk)
        }

    fun share(items: List<MediaItem>) {
        if (items.isEmpty()) return
        viewModelScope.launch {
            val strip = preferences.filterNotNull().first().stripMetadata
            val note = R.string.videos_keep_metadata.takeIf { strip && items.any { it.isVideo } }
            work(note) {
                val uris = if (strip) sharing.withoutMetadata(items) else items.map { it.uri }
                val type = when {
                    items.all { it.isVideo } -> "video/*"
                    items.none { it.isVideo } -> "image/*"
                    else -> "*/*"
                }
                shareChannel.send(Share(uris, type))
            }
        }
    }

    fun deleteOldShareCopies() {
        viewModelScope.launch { sharing.deleteOldCopies() }
    }

    fun setLocked(locked: Boolean) {
        _isLocked.value = locked
    }

    fun findDuplicates() {
        duplicateIds.value = null
        viewModelScope.launch {
            work {
                val items = media.filterNotNull().first()
                duplicateIds.value = files.findDuplicates(items).map { group -> group.map { it.id } }
            }
        }
    }

    fun onRequestResult(approved: Boolean) {
        val step = steps.removeFirstOrNull() ?: return
        if (!approved) {
            steps.clear()
            return
        }
        viewModelScope.launch {
            step.onApproved()
            launchNext()
        }
    }

    /** Reports problems to the user instead of crashing. */
    private suspend fun work(doneMessage: Int? = null, action: suspend () -> Unit) {
        _isWorking.value = true
        val message = try {
            action()
            doneMessage
        } catch (error: CancellationException) {
            throw error
        } catch (_: BackupFolderMissing) {
            R.string.backup_folder_missing
        } catch (_: NotASettingsFile) {
            R.string.not_a_settings_file
        } catch (_: IOException) {
            R.string.action_failed
        } catch (_: RuntimeException) {
            // MediaStore refuses names and folders with different runtime exceptions
            R.string.action_failed
        } finally {
            _isWorking.value = false
        }
        message?.let { messageChannel.send(it) }
    }

    private fun evict(items: List<MediaItem>) = items.forEach { thumbnails.evict(it.id) }

    private fun request(
        items: List<MediaItem>,
        create: (List<MediaItem>) -> PendingIntent,
        onApproved: suspend (List<MediaItem>) -> Unit = {},
    ) {
        // Only one system dialog at a time
        if (items.isEmpty() || steps.isNotEmpty()) return
        items.chunked(MAX_ITEMS_PER_REQUEST).forEach { chunk ->
            steps += Step({ create(chunk) }, { onApproved(chunk) })
        }
        viewModelScope.launch { launchNext() }
    }

    private suspend fun launchNext() {
        val step = steps.firstOrNull() ?: return
        try {
            requestChannel.send(withContext(Dispatchers.IO) { step.request() }.intentSender)
        } catch (_: RuntimeException) {
            // MediaStore reports files that are gone by now as an illegal argument
            steps.clear()
            messageChannel.send(R.string.action_failed)
        }
    }

    private fun <T> Flow<T>.shared(): StateFlow<T?> =
        stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    companion object {
        /** MediaStore refuses larger requests. */
        private const val MAX_ITEMS_PER_REQUEST = 2000

        val Factory = viewModelFactory {
            initializer {
                val app = this[APPLICATION_KEY] as GalerieApplication
                GalleryViewModel(
                    app.mediaRepository,
                    app.fileRepository,
                    app.shareRepository,
                    app.preferencesRepository,
                    app.backupFolder,
                    app.appIcons,
                    app.thumbnailCache,
                )
            }
        }
    }
}
