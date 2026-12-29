package com.wisdomtower.academy.data.content

import android.content.Context
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import java.io.File
import java.util.concurrent.ConcurrentHashMap

/** Process-lifetime download coordinator. Screen cancellation does not cancel accepted work. */
object OfflineDownloadManager {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val queue = Semaphore(2)
    private val jobs = ConcurrentHashMap<String, Job>()
    private val bookJobs = ConcurrentHashMap<String, Deferred<File>>()
    private val managedUrls = ConcurrentHashMap.newKeySet<String>()
    private val mutableProgress = MutableStateFlow<Map<String, Float>>(emptyMap())
    val progress = mutableProgress.asStateFlow()
    private val mutableFailed = MutableStateFlow<Set<String>>(emptySet())
    val failed = mutableFailed.asStateFlow()
    private val mutableCompleted = MutableSharedFlow<String>(extraBufferCapacity = 64)
    val completed = mutableCompleted.asSharedFlow()
    private val mutableFinished = MutableSharedFlow<String>(extraBufferCapacity = 64)
    val finished = mutableFinished.asSharedFlow()

    fun isManagingUrl(url: String): Boolean = url.trim() in managedUrls
    fun clearFailures(ids: Set<String>) { mutableFailed.update { it - ids } }

    fun start(context: Context, item: LearningResource): Boolean {
        val appContext = context.applicationContext
        synchronized(jobs) {
            if (jobs[item.id]?.isActive == true || bookJobs[item.id]?.isActive == true) return false
            mutableFailed.update { it - item.id }
            mutableProgress.update { it + (item.id to -1f) }
            val job = scope.launch(start = kotlinx.coroutines.CoroutineStart.LAZY) {
                try {
                    if (item.contentType == "pdf") {
                        val url = LearningContentRepository.appwriteViewUrl(item.storagePath)
                            ?: throw IllegalStateException("No file address")
                        ensureBookFile(appContext, item.id, url, knownSizeBytes = item.sizeBytes, updatedAt = item.updatedAt, forceRefresh = isOutdated(getSavedUpdatedAt(appContext, item.id), item.updatedAt))
                    } else {
                        queue.withPermit {
                            val result = LearningContentRepository.getResource(appContext, item.id, refresh = true)
                            val found = result as? ContentItemResult.Found
                                ?: throw IllegalStateException("Material is not available")
                            if (found.fromCache) throw java.io.IOException("Offline")
                            markDownloaded(appContext, item.id, found.item.updatedAt ?: item.updatedAt)
                        }
                    }
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    mutableFailed.update { it + item.id }
                } finally {
                    mutableProgress.update { it - item.id }
                    mutableFinished.tryEmit(item.id)
                }
            }
            jobs[item.id] = job
            job.invokeOnCompletion { synchronized(jobs) { jobs.remove(item.id, job) } }
            job.start()
            return true
        }
    }

    /** Starts or joins a PDF transfer in this process scope; a screen may stop awaiting without cancelling it. */
    suspend fun ensureBookFile(
        context: Context,
        key: String,
        url: String,
        knownSizeBytes: Long? = null,
        updatedAt: String? = null,
        forceRefresh: Boolean = false,
        onProgress: (Float) -> Unit = {}
    ): File {
        val appContext = context.applicationContext
        // A saved book must open at once unless an update was explicitly requested.
        if (!forceRefresh && BookFileStore.getSavedFile(appContext, key) != null) {
            val saved = BookFileStore.ensureFile(appContext, key, url, onProgress = onProgress)
            markDownloaded(appContext, key, updatedAt)
            return saved
        }
        knownSizeBytes?.takeIf { it > 0L }?.let { BookFileStore.saveCachedSize(appContext, key, it) }
        val deferred = synchronized(bookJobs) {
            val active = bookJobs[key]
            if (active != null && active.isActive) return@synchronized active
            val task = scope.async(start = kotlinx.coroutines.CoroutineStart.LAZY) {
                managedUrls.add(url.trim())
                mutableFailed.update { it - key }
                mutableProgress.update { it + (key to -1f) }
                try {
                    queue.withPermit {
                        val file = BookFileStore.ensureFile(appContext, key, url, forceRefresh = forceRefresh) { fraction ->
                            mutableProgress.update { it + (key to fraction) }
                            onProgress(fraction)
                        }
                        markDownloaded(appContext, key, updatedAt)
                        file
                    }
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    mutableFailed.update { it + key }
                    throw e
                } finally {
                    managedUrls.remove(url.trim())
                    mutableProgress.update { it - key }
                }
            }
            bookJobs[key] = task
            task.invokeOnCompletion { synchronized(bookJobs) { bookJobs.remove(key, task) } }
            task.start()
            task
        }
        return deferred.await()
    }

    fun getSavedUpdatedAt(context: Context, id: String): String? {
        val prefs = context.getSharedPreferences("wt_downloaded_resources", Context.MODE_PRIVATE)
        return prefs.getString("updated_at_$id", null)?.ifBlank { null }
    }

    fun removeSavedUpdatedAt(context: Context, id: String) {
        val prefs = context.getSharedPreferences("wt_downloaded_resources", Context.MODE_PRIVATE)
        prefs.edit().remove("updated_at_$id").apply()
    }

    /** True only when both saved and remote timestamps are known and differ (offline or unknown allows Open). */
    fun isOutdated(savedUpdatedAt: String?, remoteUpdatedAt: String?): Boolean {
        val remote = remoteUpdatedAt?.trim().orEmpty()
        if (remote.isEmpty()) return false
        val saved = savedUpdatedAt?.trim().orEmpty()
        if (saved.isEmpty()) return false
        return saved != remote
    }

    private fun markDownloaded(context: Context, id: String, updatedAt: String? = null) {
        val prefs = context.getSharedPreferences("wt_downloaded_resources", Context.MODE_PRIVATE)
        val ids = prefs.getStringSet("ids", emptySet()).orEmpty().toMutableSet()
        ids.add(id)
        prefs.edit().apply {
            putStringSet("ids", ids)
            if (!updatedAt.isNullOrBlank()) putString("updated_at_$id", updatedAt)
        }.apply()
        mutableCompleted.tryEmit(id)
    }
}
