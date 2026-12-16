package ru.example.teamchat

import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.collectLatest

// Shared across chats. The standalone service rejects anonymous POSTs with 401.
// Probe without sending tokens or message IDs until the route is installed.
private object ReceiptRoute {
    private val nextProbe = mutableMapOf<String, Long>()
    private val available = mutableSetOf<String>()
    @Synchronized fun failed(server:String) {
        available.remove(server)
        nextProbe[server] = android.os.SystemClock.elapsedRealtime() + 900_000L
    }
    suspend fun ready(server:String):Boolean {
        synchronized(this) {
            if (server in available) return true
            if (android.os.SystemClock.elapsedRealtime() < (nextProbe[server] ?: 0L)) return false
            failed(server)
        }
        return withContext(Dispatchers.IO) {
            val url = java.net.URL(server.trimEnd('/') + "/bolivar/read/v1")
            if (url.protocol != "https") return@withContext false
            val conn = url.openConnection() as java.net.HttpURLConnection
            try {
                conn.instanceFollowRedirects = false
                conn.requestMethod = "POST"
                conn.connectTimeout = 4000
                conn.readTimeout = 4000
                val ok = conn.responseCode == 401
                if (ok) synchronized(this@ReceiptRoute) { available.add(server) }
                ok
            } finally { conn.disconnect() }
        }
    }
}

@Composable
internal fun DirectReadMarks(server:String, token:String, channel:String, messages:MutableList<MessageItem>,
                             list:LazyListState, header:Dp, footer:Dp) {
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val top = with(LocalDensity.current) { header.roundToPx() }
    val bottom = with(LocalDensity.current) { footer.roundToPx() }
    LaunchedEffect(server,token,channel,lifecycle,top,bottom) {
        val api = MattermostApi(server)
        val pending = linkedSetOf<String>()
        val sent = hashSetOf<String>()
        fun visible():Set<String> {
            if (list.isScrollInProgress || !lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) return emptySet()
            val layout = list.layoutInfo
            val start = layout.viewportStartOffset + top
            val end = layout.viewportEndOffset - bottom
            if (end <= start) return emptySet()
            return layout.visibleItemsInfo.mapNotNull { item ->
                val msg = messages.getOrNull(item.index-1) ?: return@mapNotNull null
                val amount = minOf(end,item.offset+item.size)-maxOf(start,item.offset)
                msg.postId.takeIf { !msg.mine && it.isNotBlank() && item.key==it &&
                    amount*2 >= minOf(item.size,end-start) && amount>0 }
            }.toSet()
        }
        launch {
            snapshotFlow { visible() }.collectLatest { ids ->
                delay(700)
                pending.addAll(ids.intersect(visible()) - sent)
            }
        }
        delay(850)
        var nextCheck = 0L

        while (isActive) {
            val now = android.os.SystemClock.elapsedRealtime()
            val seen = pending.take(60)
            val check = messages.asReversed().filter { it.mine && !it.read && it.postId.isNotBlank() }
                .take(60).map { it.postId }
            if ((seen.isNotEmpty() || (check.isNotEmpty() && now>=nextCheck)) &&
                lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) {
                try {
                    if (!ReceiptRoute.ready(server)) {
                        delay(15000)
                        continue
                    }
                    val read = withContext(Dispatchers.IO) { api.syncReadMarks(channel,seen,check,token) }
                    sent.addAll(seen)
                    pending.removeAll(seen.toSet())
                    for (i in messages.indices) {
                        val msg = messages[i]
                        if (msg.mine && !msg.read && msg.postId in read) messages[i] = msg.copy(read=true)
                    }
                    nextCheck = now + 5000

                } catch (e:CancellationException) { throw e }
                catch (_:Exception) {
                    ReceiptRoute.failed(server)
                }
            }
            delay(1000)
        }
    }
}
