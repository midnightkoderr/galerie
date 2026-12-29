package com.galerie

import android.app.Application
import com.galerie.data.cache.ThumbnailCache
import com.galerie.data.local.AppIcons
import com.galerie.data.local.BackupFolder
import com.galerie.data.local.UserPreferencesRepository
import com.galerie.data.repository.FileRepository
import com.galerie.data.repository.MediaRepository
import com.galerie.data.repository.ShareRepository

class GalerieApplication : Application() {
    val thumbnailCache by lazy { ThumbnailCache(contentResolver) }
    val mediaRepository by lazy { MediaRepository(contentResolver) }
    val fileRepository by lazy { FileRepository(contentResolver) }
    val shareRepository by lazy { ShareRepository(this) }
    val appIcons by lazy { AppIcons(this) }
    val backupFolder by lazy { BackupFolder(contentResolver) }
    val preferencesRepository by lazy { UserPreferencesRepository(this) }
}
