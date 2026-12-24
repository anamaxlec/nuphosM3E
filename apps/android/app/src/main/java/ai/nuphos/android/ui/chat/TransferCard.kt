package ai.nuphos.android.ui.chat

import ai.nuphos.android.ui.components.NuphosActionButton
import ai.nuphos.android.R
import androidx.compose.ui.res.stringResource
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.InsertDriveFile
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import ai.nuphos.android.data.TransferDownloadFile
import ai.nuphos.android.data.TransferDownloadGroup
import ai.nuphos.android.data.TransferDownloads
import ai.nuphos.android.model.TransferUpload
import ai.nuphos.android.ui.LocalAuthSession
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

/** Sent uploads resolve through the same team-scoped API as iOS; credentials never reach storage. */
@Composable
internal fun TransferCard(
    attachment: TransferUpload,
    loadGroup: suspend () -> TransferDownloadGroup,
    canAccess: Boolean,
    allowed: () -> Boolean,
    downloads: TransferDownloads = remember { TransferDownloads() },
    compact: Boolean = false,
) {
    if (!canAccess) {
        Text(stringResource(R.string.composer_attachments_unavailable), style = MaterialTheme.typography.bodySmall)
        return
    }
    val context = LocalContext.current
    val accountScope = LocalAuthSession.current.user?.id ?: "anon"
    val scope = rememberCoroutineScope()
    val latestAllowed by rememberUpdatedState(allowed)
    val latestLoad by rememberUpdatedState(loadGroup)
    val initial = remember(accountScope, attachment.groupId) {
        ChatMediaCache.getGroupFiles(accountScope, attachment.groupId)
    }
    var files by remember(accountScope, attachment.groupId) { mutableStateOf(initial.orEmpty()) }
    var loading by remember(accountScope, attachment.groupId) { mutableStateOf(initial == null) }
    var unavailable by remember { mutableStateOf(false) }
    var failed by remember { mutableStateOf(false) }
    var retry by remember { mutableIntStateOf(0) }
    var busy by remember { mutableStateOf<String?>(null) }
    var pendingSave by remember { mutableStateOf<File?>(null) }
    val save = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/octet-stream")) { uri ->
        val file = pendingSave
        pendingSave = null
        if (file != null) scope.launch {
            try {
                if (uri != null && latestAllowed()) withContext(Dispatchers.IO) {
                    context.contentResolver.openOutputStream(uri)?.use { output ->
                        file.inputStream().use { input ->
                            val buffer = ByteArray(8192)
                            while (true) {
                                ensureActive()
                                check(latestAllowed())
                                val count = input.read(buffer)
                                if (count < 0) break
                                output.write(buffer, 0, count)
                            }
                        }
                    } ?: error("Save unavailable")
                }
            } catch (cancelled: CancellationException) { throw cancelled }
            catch (_: Exception) { failed = true }
            finally { file.delete() }
        }
    }
    LaunchedEffect(accountScope, attachment.groupId, retry) {
        if (retry == 0 && initial != null) return@LaunchedEffect
        loading = true
        unavailable = false
        try {
            val group = latestLoad()
            check(latestAllowed())
            val ready = ChatMediaCache.readyFiles(accountScope, attachment.groupId, group)
            files = ready
            unavailable = ready.isEmpty() || ready.size < group.files.size
        } catch (cancelled: CancellationException) { throw cancelled }
        catch (_: Exception) { files = emptyList(); unavailable = true }
        finally { loading = false }
    }
    suspend fun fresh(fileId: String): TransferDownloadFile {
        check(latestAllowed())
        val file = latestLoad().readyFiles(attachment.groupId).single { it.id == fileId }
        check(latestAllowed())
        return file
    }
    val imageLoader: MessageImageLoader = remember(accountScope, attachment.groupId, retry, downloads) {
        { id, edge ->
            try {
                ChatMediaCache.loadImage(context, accountScope, "${attachment.groupId}/$id", edge,
                    downloads, { latestAllowed() }) { fresh(id) }
            } catch (cancelled: CancellationException) { throw cancelled }
            catch (_: Exception) { null }
        }
    }
    Surface(shape = MaterialTheme.shapes.medium, color = MaterialTheme.colorScheme.surfaceContainer) {
        Column(Modifier.padding(if (compact) 4.dp else 12.dp).widthIn(max = 300.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            if (!compact) Text(stringResource(R.string.composer_attachments), style = MaterialTheme.typography.labelMedium)
            if ((loading || unavailable) && files.isEmpty()) attachment.names.forEach { Text(it, style = MaterialTheme.typography.bodySmall) }
            if (loading) Text(stringResource(R.string.composer_loading_attachments), style = MaterialTheme.typography.bodySmall)
            val pictures = files.filter { it.isImage }
            if (pictures.isNotEmpty()) MessageImages(
                pictures.map { it.id },
                "transfer.${attachment.groupId}",
                imageLoader,
                names = pictures.map { it.fileName },
                cacheScope = "transfer:$accountScope:${attachment.groupId}",
                originalWriter = { id, destination ->
                    val remote = fresh(id)
                    destination.outputStream().use { downloads.copy(remote, it) { latestAllowed() } }
                    check(latestAllowed())
                    remote.safeName
                },
            )
            files.forEach { file ->
                if (!compact) Text(file.fileName, style = MaterialTheme.typography.bodySmall)
                val saveLabel = stringResource(R.string.composer_save_file, file.fileName)
                NuphosActionButton(modifier = Modifier.semantics { contentDescription = saveLabel },
                    enabled = busy == null && pendingSave == null, onClick = {
                    busy = file.id
                    failed = false
                    scope.launch {
                        var local: File? = null
                        try {
                            val remote = fresh(file.id)
                            val destination = withContext(Dispatchers.IO) { File.createTempFile("save-", ".download", context.cacheDir) }
                            local = destination
                            withContext(Dispatchers.IO) { destination.outputStream().use { downloads.copy(remote, it) { latestAllowed() } } }
                            check(latestAllowed())
                            pendingSave = local
                            save.launch(file.safeName)
                            local = null
                        } catch (cancelled: CancellationException) { throw cancelled }
                        catch (_: Exception) { failed = true }
                        finally { local?.delete(); busy = null }
                    }
                }) {
                    if (compact) Icon(Icons.Outlined.InsertDriveFile, null, modifier = Modifier.size(18.dp).padding(end = 4.dp))
                    Text(if (busy == file.id) stringResource(R.string.composer_downloading) else if (compact) file.fileName else saveLabel)
                }
            }
            if (unavailable && files.isEmpty()) Text(stringResource(R.string.composer_attachments_expired), style = MaterialTheme.typography.bodySmall)
            if (failed) Text(stringResource(R.string.composer_save_failed), color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
            if (unavailable || failed) NuphosActionButton(enabled = !loading && busy == null, onClick = { failed = false; retry++ }) { Text(stringResource(R.string.composer_retry_attachments)) }
        }
    }
}
