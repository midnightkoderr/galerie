package com.galerie.ui.gallery

import android.app.PendingIntent
import android.content.IntentSender
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.galerie.GalerieApplication
import com.galerie.data.cache.ThumbnailCache
import com.galerie.data.local.UserPreferencesRepository
import com.galerie.data.model.HomeTab
import com.galerie.data.model.MediaFilter
import com.galerie.data.model.MediaItem
import com.galerie.data.model.UserPreferences
import com.galerie.data.model.filteredBy
import com.galerie.data.model.sortedBy
import com.galerie.data.repository.MediaRepository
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
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Lists are null while they are being loaded for the first time. */
@OptIn(ExperimentalCoroutinesApi::class)
class GalleryViewModel(
    private val repository: MediaRepository,
    private val preferencesRepository: UserPreferencesRepository,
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

    private val failureChannel = Channel<Unit>(Channel.CONFLATED)
    val failures: Flow<Unit> = failureChannel.receiveAsFlow()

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

    /** Needed after the permission changed, which MediaStore does not report. */
    fun reload() = reload.update { it + 1 }

    fun setFavorite(items: List<MediaItem>, favorite: Boolean) =
        request(items, { repository.favoriteRequest(it, favorite) })

    fun setTrashed(items: List<MediaItem>, trashed: Boolean) =
        request(items, { repository.trashRequest(it, trashed) }, ::evict)

    fun delete(items: List<MediaItem>) =
        request(items, repository::deleteRequest, ::evict)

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
            failureChannel.send(Unit)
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
                    app.preferencesRepository,
                    app.thumbnailCache,
                )
            }
        }
    }
}
