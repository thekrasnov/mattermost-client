package ru.example.teamchat

import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

internal data class MattermostUser(
    val id: String,
    val username: String,
    val displayName: String,
    val firstName: String,
    val lastName: String,
    val nickname: String
)

internal data class MattermostChannel(
    val id: String,
    val name: String,
    val displayName: String,
    val type: String,
    val lastPostAt: Long,
    val unreadCount: Int = 0
)

internal data class MattermostLatestPost(
    val preview: String,
    val time: String,
    val createAt: Long,
    val quiet:Boolean=false
)

internal data class GithubApkRelease(
    val version: String,
    val name: String,
    val downloadUrl: String,
    val sha256: String?
)

internal object AppUpdateRepository {
    const val owner = "thekrasnov"
    const val name = "mattermost-client"
}

internal class GithubReleaseApi {
    fun latestApk(): GithubApkRelease? {
        val connection = URL("https://api.github.com/repos/${AppUpdateRepository.owner}/${AppUpdateRepository.name}/releases/latest")
            .openConnection() as HttpURLConnection
        connection.connectTimeout = 15_000
        connection.readTimeout = 30_000
        connection.setRequestProperty("Accept", "application/vnd.github+json")
        connection.setRequestProperty("X-GitHub-Api-Version", "2022-11-28")
        val status = connection.responseCode
        if (status == HttpURLConnection.HTTP_NOT_FOUND) {
            connection.disconnect()
            return null
        }
        if (status !in 200..299) {
            val detail = connection.errorStream?.bufferedReader()?.use { it.readText() }.orEmpty()
            connection.disconnect()
            throw IllegalStateException("GitHub вернул HTTP $status${if (detail.isBlank()) "" else ": $detail"}")
        }
        val release = connection.inputStream.bufferedReader().use { JSONObject(it.readText()) }
        connection.disconnect()
        val assets = release.optJSONArray("assets") ?: return null
        for (index in 0 until assets.length()) {
            val asset = assets.optJSONObject(index) ?: continue
            val fileName = asset.optString("name")
            if (fileName.endsWith(".apk", ignoreCase = true)) {
                val url = asset.optString("browser_download_url")
                if (!url.startsWith("https://github.com/")) throw SecurityException("GitHub вернул небезопасную ссылку на APK")
                return GithubApkRelease(
                    version = release.optString("tag_name", release.optString("name", "")),
                    name = fileName,
                    downloadUrl = url,
                    sha256 = asset.optString("digest").takeIf { it.startsWith("sha256:") }?.substringAfter(':')
                )
            }
        }
        return null
    }

    fun downloadApk(release: GithubApkRelease, progress: (Int) -> Unit = {}): ByteArray {
        val connection = URL(release.downloadUrl).openConnection() as HttpURLConnection
        connection.connectTimeout = 15_000
        connection.readTimeout = 60_000
        connection.instanceFollowRedirects = true
        val bytes = try {
            connection.inputStream.use { input ->
                val total = connection.contentLengthLong
                val output = java.io.ByteArrayOutputStream()
                val buffer = ByteArray(65536)
                var last = if(total>0) 0 else -1
                progress(last)
                while(true) {
                    val n = input.read(buffer)
                    if(n<0) break
                    output.write(buffer,0,n)
                    if(total>0) {
                        val percent = (output.size()*100L/total).coerceAtMost(100).toInt()
                        if(percent!=last) { last=percent; progress(percent) }
                    }
                }
                output.toByteArray()
            }
        } finally { connection.disconnect() }
        release.sha256?.let { expected ->
            val actual = java.security.MessageDigest.getInstance("SHA-256").digest(bytes)
                .joinToString("") { byte -> "%02x".format(byte) }
            if (!actual.equals(expected, ignoreCase = true)) throw SecurityException("Контрольная сумма APK не совпала с GitHub")
        }
        return bytes
    }
}

internal class MattermostApi(baseUrl: String) {
    private val baseUrl = baseUrl.trimEnd('/')

    fun attachPush(token:String,device:String) {
        request("PUT","/api/v4/users/sessions/device",token,JSONObject().put("device_id","android_rn:$device"))
    }

    fun logout(token:String) {
        request("POST","/api/v4/users/logout",token)
    }

    fun login(login: String, password: String): Pair<String, MattermostUser> {
        val result = request(
            method = "POST",
            path = "/api/v4/users/login",
            body = JSONObject().put("login_id", login).put("password", password)
        )
        val token = result.token
            ?: throw IllegalStateException("Сервер не вернул токен входа")
        val user = parseUser(JSONObject(result.body))
        return token to user
    }

    fun currentUser(token: String): MattermostUser =
        JSONObject(request("GET", "/api/v4/users/me", token = token).body).let(::parseUser)

    fun updateProfile(userId: String, firstName: String, lastName: String, token: String): MattermostUser =
        JSONObject(
            request(
                method = "PUT",
                path = "/api/v4/users/$userId/patch",
                token = token,
                body = JSONObject().put("first_name", firstName).put("last_name", lastName)
            ).body
        ).let(::parseUser)

    fun uploadProfileImage(userId: String, image: ByteArray, mimeType: String, token: String) {
        val boundary = "----TeamChatBoundary${System.nanoTime()}"
        val connection = (URL("$baseUrl/api/v4/users/$userId/image").openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            connectTimeout = 15_000
            readTimeout = 30_000
            doOutput = true
            setRequestProperty("Accept", "application/json")
            setRequestProperty("Authorization", "Bearer $token")
            setRequestProperty("Content-Type", "multipart/form-data; boundary=$boundary")
        }
        connection.outputStream.use { output ->
            output.write("--$boundary\r\n".toByteArray(Charsets.UTF_8))
            output.write("Content-Disposition: form-data; name=\"image\"; filename=\"avatar\"\r\n".toByteArray(Charsets.UTF_8))
            output.write("Content-Type: $mimeType\r\n\r\n".toByteArray(Charsets.UTF_8))
            output.write(image)
            output.write("\r\n--$boundary--\r\n".toByteArray(Charsets.UTF_8))
        }
        val status = connection.responseCode
        val stream = if (status in 200..299) connection.inputStream else connection.errorStream
        val responseBody = stream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }.orEmpty()
        connection.disconnect()
        if (status !in 200..299) {
            val message = runCatching { JSONObject(responseBody).optString("message") }.getOrNull()
                ?.takeIf { it.isNotBlank() }
            throw IllegalStateException(message ?: "Не удалось загрузить фото ($status)")
        }
    }

    fun profileImage(userId: String, token: String, cacheKey: Long = 0L): ByteArray? {
        val suffix = if (cacheKey > 0) "?_=$cacheKey" else ""
        val connection = (URL("$baseUrl/api/v4/users/$userId/image$suffix").openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 15_000
            readTimeout = 20_000
            setRequestProperty("Authorization", "Bearer $token")
        }
        val status = connection.responseCode
        if (status == HttpURLConnection.HTTP_NOT_FOUND) {
            connection.disconnect()
            return null
        }
        if (status !in 200..299) {
            val message = connection.errorStream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }.orEmpty()
            connection.disconnect()
            val detail = runCatching { JSONObject(message).optString("message") }.getOrNull()
                ?.takeIf { it.isNotBlank() }
            throw IllegalStateException(detail ?: "Не удалось загрузить аватар ($status)")
        }
        val bytes = connection.inputStream.use { it.readBytes() }
        connection.disconnect()
        return bytes
    }

    fun channels(userId: String, token: String, knownIds: Set<String>? = null): List<MattermostChannel> {
        val teams = JSONArray(request("GET", "/api/v4/users/me/teams", token = token).body)
        val channels = linkedMapOf<String, MattermostChannel>()
        for (index in 0 until teams.length()) {
            val teamId = teams.getJSONObject(index).optString("id")
            if (teamId.isBlank()) continue
            val path = "/api/v4/users/$userId/teams/$teamId/channels?per_page=200"
            val teamChannels = JSONArray(request("GET", path, token = token).body)
            for (channelIndex in 0 until teamChannels.length()) {
                val json = teamChannels.getJSONObject(channelIndex)
                val id = json.optString("id")
                if (id.isBlank()) continue
                val name = json.optString("name")
                channels[id] = MattermostChannel(
                    id = id,
                    name = name,
                    displayName = json.optString("display_name"),
                    type = json.optString("type"),
                    lastPostAt = json.optLong("last_post_at")
                )
            }
        }

        // Incremental discovery resolves names only for newly joined channels.
        if (knownIds != null) {
            channels.keys.removeAll(knownIds)
            if (channels.isEmpty()) return emptyList()
        }
        // Mattermost uses the two member IDs as the technical name of a direct channel.
        // Resolve the other member once in a batch so the UI can show their display name.
        val directUserIds = channels.values
            .filter { it.type == "D" }
            .flatMap { channel -> channel.name.split("__").filter { it.isNotBlank() && it != userId } }
            .distinct()
        val directUsers = if (directUserIds.isEmpty()) emptyMap() else
            runCatching { usersByIds(directUserIds, token) }.getOrDefault(emptyMap())
        val unreadCounts = if (knownIds == null) unreadCounts(userId, channels.keys.toList(), token) else emptyMap()

        return channels.values.map { channel ->
            val displayName = if (channel.type == "D") {
                val otherUserId = channel.name.split("__").firstOrNull { it.isNotBlank() && it != userId }
                if(channel.name==userId+"__"+userId) "Избранное" else directUsers[otherUserId]?.displayName.orEmpty()
            } else {
                channel.displayName.ifBlank { channel.name.replace('_', ' ') }
            }
            val fallbackName = if (channel.type == "D") {
                channel.displayName.takeIf { it.isNotBlank() && it != channel.name } ?: "Личный чат"
            } else {
                channel.displayName.ifBlank { channel.name }
            }
            channel.copy(
                displayName = displayName.ifBlank { fallbackName },
                unreadCount = unreadCounts[channel.id] ?: 0
            )
        }.sortedByDescending { it.lastPostAt }
    }

    fun presence(ids: List<String>, token: String): Map<String,String> = buildMap {
        for(batch in ids.distinct().chunked(100)) {
            val result=JSONArray(request("POST","/api/v4/users/status/ids",token,JSONArray(batch)).body)
            for(i in 0 until result.length()) {
                val entry=result.getJSONObject(i)
                put(entry.getString("user_id"),entry.getString("status"))
            }
        }
    }

    fun unreadCounts(userId: String, channelIds: List<String>, token: String): Map<String, Int> {
        if (channelIds.isEmpty()) return emptyMap()
        val executor = java.util.concurrent.Executors.newFixedThreadPool(6)
        return try {
            channelIds.distinct().associateWith { channelId ->
                executor.submit<Int> {
                    runCatching {
                        JSONObject(
                            request("GET", "/api/v4/users/$userId/channels/$channelId/unread", token = token).body
                        ).optInt("msg_count", 0)
                    }.getOrDefault(-1)
                }
            }.mapValues { (_, future) -> runCatching { future.get() }.getOrDefault(-1) }.filterValues { it>=0 }
        } finally {
            executor.shutdownNow()
        }
    }

    fun latestPosts(channelIds: List<String>, currentUserId: String, token: String): Map<String, MattermostLatestPost> {
        if (channelIds.isEmpty()) return emptyMap()
        val executor = java.util.concurrent.Executors.newFixedThreadPool(6)
        return try {
            channelIds.distinct().associateWith { channelId ->
                executor.submit<MattermostLatestPost?> {
                    runCatching {
                        val payload = JSONObject(request(
                            "GET", "/api/v4/channels/$channelId/posts?page=0&per_page=1", token = token
                        ).body)
                        val order = payload.optJSONArray("order") ?: JSONArray()
                        val postId = order.optString(0)
                        val post = payload.optJSONObject("posts")?.optJSONObject(postId) ?: return@runCatching null
                        if (post.optBoolean("is_deleted") || post.optLong("delete_at") > 0L) return@runCatching null
                        val firstFile = post.optJSONArray("files")?.optJSONObject(0)
                            ?: post.optJSONObject("metadata")?.optJSONArray("files")?.optJSONObject(0)
                        val hasFiles = (post.optJSONArray("file_ids")?.length() ?: 0) > 0 || firstFile != null
                        val text = post.optString("message").trim()
                            .ifBlank { firstFile?.optString("name")?.takeIf { it.isNotBlank() } ?: if (hasFiles) "Вложение" else "" }
                        if (text.isBlank()) return@runCatching null
                        val createAt = post.optLong("create_at")
                        val time = SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(createAt))
                        MattermostLatestPost(
                            preview = if (post.optString("user_id") == currentUserId) "Вы: $text" else text,
                            time = time,
                            quiet = post.optJSONObject("props")?.optBoolean("bolivar_quiet")==true,
                            createAt = createAt
                        )
                    }.getOrNull()
                }
            }.mapNotNull { (channelId, future) ->
                runCatching { future.get() }.getOrNull()?.let { channelId to it }
            }.toMap()
        } finally {
            executor.shutdownNow()
        }
    }

    fun latestApk(channelId: String, token: String): MessageAttachment? {
        val payload = JSONObject(request(
            "GET", "/api/v4/channels/$channelId/posts?page=0&per_page=60", token = token
        ).body)
        val order = payload.optJSONArray("order") ?: return null
        val posts = payload.optJSONObject("posts") ?: return null
        for (index in 0 until order.length()) {
            val postId = order.optString(index)
            val post = posts.optJSONObject(postId) ?: continue
            if (post.optBoolean("is_deleted") || post.optLong("delete_at") > 0L) continue
            val apk = parseAttachments(post, postId, token).firstOrNull {
                it.name.endsWith(".apk", ignoreCase = true) || it.mimeType.equals("application/vnd.android.package-archive", ignoreCase = true)
            }
            if (apk != null) return apk
        }
        return null
    }

    fun markChannelViewed(userId: String, channelId: String, token: String) {
        request(
            method = "POST",
            path = "/api/v4/channels/members/$userId/view",
            token = token,
            body = JSONObject().put("channel_id", channelId)
        )
    }

    private fun usersByIds(userIds: List<String>, token: String): Map<String, MattermostUser> {
        val result = JSONArray(request(
            method = "POST",
            path = "/api/v4/users/ids",
            token = token,
            body = JSONArray(userIds)
        ).body)
        return (0 until result.length()).mapNotNull { index ->
            val user = parseUser(result.getJSONObject(index))
            user.id.takeIf { it.isNotBlank() }?.let { it to user }
        }.toMap()
    }

    fun wasDelivered(channel:String,id:String,token:String):Boolean {
        val posts=JSONObject(request("GET","/api/v4/channels/$channel/posts?per_page=100",token).body).getJSONObject("posts")
        return posts.keys().asSequence().any { posts.getJSONObject(it).optJSONObject("props")?.optString("bolivar_client_id")==id }
    }

    fun setPinned(id:String,pin:Boolean,token:String) {
        val action=if(pin) "pin" else "unpin"
        request("POST","/api/v4/posts/$id/$action",token)
    }
    fun history(channel:String,token:String,pins:Boolean,before:String):List<HistoryHit> {
        val part=if(pins) "pinned" else "posts?per_page=100"+if(before.isBlank()) "" else "&before=$before"
        val json=JSONObject(request("GET","/api/v4/channels/$channel/$part",token).body)
        val posts=json.optJSONObject("posts") ?: return emptyList()
        val order=json.optJSONArray("order") ?: return emptyList()
        return (0 until order.length()).mapNotNull { i ->
            val p=posts.optJSONObject(order.getString(i)) ?: return@mapNotNull null
            if(p.optLong("delete_at")!=0L || p.optString("channel_id")!=channel) return@mapNotNull null
            HistoryHit(p.getString("id"),p.optString("message").ifBlank {
                p.optJSONObject("metadata")?.optJSONArray("files")?.optJSONObject(0)?.optString("name") ?: "Вложение"
            },p.optLong("create_at"))
        }
    }

    fun searchEverywhere(term:String,page:Int,token:String):List<Hit> {
        val body=JSONObject().put("terms",term).put("is_or_search",false).put("page",page).put("per_page",40)
        val data=JSONObject(request("POST","/api/v4/posts/search",token,body).body)
        val posts=data.getJSONObject("posts")
        val ids=data.getJSONArray("order")
        return (0 until ids.length()).mapNotNull { i ->
            val x=posts.optJSONObject(ids.getString(i)) ?: return@mapNotNull null
            if(x.optLong("delete_at")>0) return@mapNotNull null
            Hit(x.getString("id"),x.getString("channel_id"),x.optString("message").ifBlank{"Вложение"},x.getLong("create_at"))
        }
    }

    fun original(id:String,channel:String,token:String):Pair<String,List<MessageAttachment>> {
        require(id.matches(Regex("[a-z0-9]{26}")))
        val x=JSONObject(request("GET","/api/v4/posts/$id",token).body)
        require(x.getString("channel_id")==channel && x.optLong("delete_at")==0L)
        return x.optString("message") to parseAttachments(x,id,token)
    }

    fun posts(channelId: String, currentUserId: String, token: String, trackReadStatus: Boolean = false,page:Int=0): List<MessageItem> {
        val json = JSONObject(
            request("GET", "/api/v4/channels/$channelId/posts?page=$page&per_page=60", token = token).body
        )
        val posts = json.optJSONObject("posts") ?: JSONObject()
        val order = json.optJSONArray("order") ?: JSONArray()
        val formatter = SimpleDateFormat("HH:mm", Locale.getDefault())
        val otherMembersLastViewed = if (trackReadStatus) otherMembersLastViewedAt(channelId, currentUserId, token) else 0L
        return (order.length() - 1 downTo 0).mapNotNull { index ->
            val id = order.optString(index)
            val post = posts.optJSONObject(id) ?: return@mapNotNull null
            if (post.optBoolean("is_deleted") || post.optLong("delete_at") > 0L) return@mapNotNull null
            val message = post.optString("message")
            val attachments = parseAttachments(post, id, token)
            val audioFileId = attachments.firstOrNull { it.mimeType.startsWith("audio/") }?.id
                ?: if (message == "Голосовое сообщение") attachments.firstOrNull()?.id else null
            val createdAt = post.optLong("create_at")
            MessageItem(
                text = message,
                time = formatter.format(Date(createdAt)),
                mine = post.optString("user_id") == currentUserId,
                read = post.optString("user_id") == currentUserId && otherMembersLastViewed >= createdAt && createdAt > 0L,
                audioFileId = audioFileId,
                attachments = attachments,
                createdAt = createdAt,
                postId = id,
                rootId = post.optString("root_id"),
                replyId = post.optJSONObject("props")?.optString("bolivar_reply_to")?.takeIf { it.isNotBlank() } ?: post.optString("root_id"),
                pinned = post.optBoolean("is_pinned"),
                edited = post.optLong("edit_at") > 0,
                reactions = parseReactions(post.optJSONObject("metadata")?.optJSONArray("reactions"))
            )
        }
    }

    fun syncReadMarks(channel:String,seen:List<String>,check:List<String>,token:String):Set<String> {
        val body = JSONObject().put("channel",channel).put("seen",JSONArray(seen)).put("check",JSONArray(check))
        val response = request("POST","/bolivar/read/v1",token,body)
        val ids = JSONObject(response.body).getJSONArray("read")
        return (0 until ids.length()).map { ids.getString(it) }.filter { it in check }.toSet()
    }

    fun otherMembersLastViewedAt(channelId: String, currentUserId: String, token: String): Long = runCatching {
        val members = JSONArray(request("GET", "/api/v4/channels/$channelId/members?page=0&per_page=200", token = token).body)
        (0 until members.length()).mapNotNull { memberIndex ->
            members.optJSONObject(memberIndex)?.takeIf { it.optString("user_id") != currentUserId }
                ?.optLong("last_viewed_at")
        }.maxOrNull() ?: 0L
    }.getOrDefault(0L)

    private fun parseAttachments(post: JSONObject, postId: String, token: String): List<MessageAttachment> {
        fun parse(array: JSONArray?): List<MessageAttachment> = (0 until (array?.length() ?: 0)).mapNotNull { index ->
            val file = array?.optJSONObject(index) ?: return@mapNotNull null
            val id = file.optString("id")
            if (id.isBlank()) return@mapNotNull null
            MessageAttachment(
                id = id,
                name = file.optString("name").ifBlank { "Файл" },
                mimeType = file.optString("mime_type").ifBlank { "application/octet-stream" },
                size = file.optLong("size")
            )
        }
        val directFiles = parse(post.optJSONArray("files")).ifEmpty {
            parse(post.optJSONObject("metadata")?.optJSONArray("files"))
        }
        if (directFiles.isNotEmpty()) return directFiles
        val fileIds = post.optJSONArray("file_ids")
        if (fileIds == null || fileIds.length() == 0) return emptyList()
        val serverFiles = runCatching {
            parse(JSONArray(request("GET", "/api/v4/posts/$postId/files/info", token = token).body))
        }.getOrDefault(emptyList())
        if (serverFiles.isNotEmpty()) return serverFiles
        return (0 until fileIds.length()).mapNotNull { index ->
            fileIds.optString(index).takeIf { it.isNotBlank() }?.let {
                MessageAttachment(it, "Файл", "application/octet-stream", 0L)
            }
        }
    }

    private fun parseReactions(array: JSONArray?): Map<String, Set<String>> {
        val groups = mutableMapOf<String, MutableSet<String>>()
        for (i in 0 until (array?.length() ?: 0)) {
            val r = array?.optJSONObject(i) ?: continue
            if (r.optLong("delete_at") == 0L) groups.getOrPut(r.optString("emoji_name")) { mutableSetOf() }.add(r.optString("user_id"))
        }
        return groups
    }

    fun react(postId: String, userId: String, emoji: String, remove: Boolean, token: String) {
        require(emoji.matches(Regex("[a-zA-Z0-9_+-]+")))
        if (remove) request("DELETE", "/api/v4/users/$userId/posts/$postId/reactions/$emoji", token)
        else request("POST", "/api/v4/reactions", token, JSONObject().put("user_id",userId).put("post_id",postId).put("emoji_name",emoji))
    }

    fun editMessage(id: String, value: String, token: String): String {
        val response = request("PUT", "/api/v4/posts/$id/patch", token, JSONObject().put("message", value))
        return JSONObject(response.body).getString("message")
    }

    fun deleteMessage(id: String, token: String) {
        request("DELETE", "/api/v4/posts/$id", token)
    }

    fun forwardMessage(source: MessageItem, target: String, token: String): MessageItem {
        val files = source.attachments.map {
            val name = it.name.filterNot { c -> c.isISOControl() || c == '"' }
            uploadFile(target, downloadFile(it.id,token), name, it.mimeType.substringBefore(';').filterNot { c -> c.isISOControl() }, token)
        }
        return createPost(target,source.text,token,files)
    }

    fun createPost(channelId: String, message: String, token: String, fileIds: List<String> = emptyList(), reply: MessageItem? = null, clientId:String="",quiet:Boolean=false): MessageItem {
        val body = JSONObject().put("channel_id", channelId).put("message", message)
        if (reply != null) {
            body.put("root_id", reply.rootId.ifBlank { reply.postId })
            body.put("props", JSONObject().put("bolivar_reply_to",reply.postId))
        }
        if(clientId.isNotBlank()) {
            body.put("pending_post_id",clientId)
            body.put("props",(body.optJSONObject("props") ?: JSONObject()).put("bolivar_client_id",clientId))
        }
        if(quiet) body.put("props",(body.optJSONObject("props") ?: JSONObject()).put("bolivar_quiet",true))
        if (fileIds.isNotEmpty()) body.put("file_ids", JSONArray(fileIds))
        val json = JSONObject(
            request(
                method = "POST",
                path = "/api/v4/posts",
                token = token,
                body = body
            ).body
        )
        val formatter = SimpleDateFormat("HH:mm", Locale.getDefault())
        val postId = json.optString("id")
        val attachments = parseAttachments(json, postId, token)
        if (fileIds.isNotEmpty() && attachments.isEmpty()) {
            val label = if (message == "Голосовое сообщение") "аудиофайл" else "файл"
            throw IllegalStateException("Mattermost не прикрепил к сообщению $label. Повторите отправку после проверки сервера.")
        }
        val audioFileId = attachments.firstOrNull { it.mimeType.startsWith("audio/") }?.id
            ?: if (message == "Голосовое сообщение") attachments.firstOrNull()?.id else null
        return MessageItem(
            text = json.optString("message", message),
            time = formatter.format(Date(json.optLong("create_at", System.currentTimeMillis()))),
            mine = true,
            read = false,
            audioFileId = audioFileId,
            attachments = attachments,
            createdAt = json.optLong("create_at"),
            postId = postId,
            rootId = json.optString("root_id"),
            replyId = reply?.postId.orEmpty()
        )
    }

    fun uploadAudio(channelId: String, bytes: ByteArray, fileName: String, token: String): String {
        return uploadFile(channelId, bytes, fileName, "audio/mp4", token)
    }

    fun uploadFile(channelId: String, bytes: ByteArray, fileName: String, mimeType: String, token: String): String {
        return uploadStream(channelId,fileName,mimeType,token) { it.write(bytes) }
    }

    fun uploadStream(channelId:String,fileName:String,mimeType:String,token:String,write:(java.io.OutputStream)->Unit):String {
        val boundary = "----TeamChatUpload${System.nanoTime()}"
        val connection = (URL("$baseUrl/api/v4/files").openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            connectTimeout = 15_000
            readTimeout = 60_000
            doOutput = true
            setChunkedStreamingMode(65536)
            setRequestProperty("Accept", "application/json")
            setRequestProperty("Authorization", "Bearer $token")
            setRequestProperty("Content-Type", "multipart/form-data; boundary=$boundary")
        }
        connection.outputStream.use { output ->
            output.write("--$boundary\r\nContent-Disposition: form-data; name=\"channel_id\"\r\n\r\n$channelId\r\n".toByteArray(Charsets.UTF_8))
            val safeName = fileName.replace("\"", "_").replace("\r", "_").replace("\n", "_")
            output.write("--$boundary\r\nContent-Disposition: form-data; name=\"files\"; filename=\"$safeName\"\r\nContent-Type: $mimeType\r\n\r\n".toByteArray(Charsets.UTF_8))
            write(output)
            output.write("\r\n--$boundary--\r\n".toByteArray(Charsets.UTF_8))
        }
        val status = connection.responseCode
        val stream = if (status in 200..299) connection.inputStream else connection.errorStream
        val responseBody = stream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }.orEmpty()
        connection.disconnect()
        if (status !in 200..299) {
            val detail = runCatching { JSONObject(responseBody).optString("message") }.getOrNull()?.takeIf { it.isNotBlank() }
            if(status>=500 || status==429 || status==408) throw java.io.IOException("Повтор загрузки")
            throw IllegalStateException(detail ?: "Не удалось загрузить файл ($status)")
        }
        val files = JSONObject(responseBody).optJSONArray("file_infos")
        val id = files?.optJSONObject(0)?.optString("id").orEmpty()
        if (id.isBlank()) throw IllegalStateException("Mattermost не вернул идентификатор файла")
        return id
    }

    fun downloadFile(fileId: String, token: String): ByteArray {
        val connection = (URL("$baseUrl/api/v4/files/$fileId").openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 15_000
            readTimeout = 60_000
            setRequestProperty("Authorization", "Bearer $token")
        }
        val status = connection.responseCode
        if (status !in 200..299) {
            val detail = connection.errorStream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }.orEmpty()
            connection.disconnect()
            throw IllegalStateException("Не удалось загрузить аудиофайл ($status): $detail")
        }
        val bytes = connection.inputStream.use { it.readBytes() }
        connection.disconnect()
        return bytes
    }

    private fun parseUser(json: JSONObject) = MattermostUser(
        id = json.optString("id"),
        username = json.optString("username"),
        firstName = json.optString("first_name"),
        lastName = json.optString("last_name"),
        nickname = json.optString("nickname"),
        displayName = listOf(json.optString("first_name"), json.optString("last_name"))
            .filter { it.isNotBlank() }
            .joinToString(" ")
            .ifBlank { json.optString("nickname").ifBlank { json.optString("username") } }
    )

    private val callsPath="/plugins/com.mattermost.calls"
    fun decline(channel:String,token:String) {
        request("POST","$callsPath/calls/$channel/decline",token,JSONObject())
    }
    fun ringState(chat:ChatItem,me:String,token:String,id:String):String {
        val data=JSONObject(request("GET","$callsPath/${chat.id}",token).body)
        val call=data.optJSONObject("call") ?: return "ended"
        if(call.optString("id")!=id) return "ended"
        val sessions=call.optJSONArray("sessions") ?: return "ring"
        if(call.optJSONObject("dismissed_notification")?.optBoolean(me)==true ||
            (0 until sessions.length()).any { sessions.optJSONObject(it)?.optString("user_id")==me }) return "handled"
        return "ring"
    }
    fun activeIncoming(chat:ChatItem,me:String,token:String):String? {
        val peer=chat.peerId ?: return null
        val data=JSONObject(request("GET","$callsPath/${chat.id}",token).body)
        val call=data.optJSONObject("call") ?: return null
        if(call.optString("owner_id")!=peer || call.optJSONObject("dismissed_notification")?.optBoolean(me)==true) return null
        val sessions=call.optJSONArray("sessions") ?: return null
        if((0 until sessions.length()).any { sessions.optJSONObject(it)?.optString("user_id")==me }) return null
        return call.optString("id").takeIf { it.isNotBlank() && System.currentTimeMillis()-call.optLong("start_at") in -10000L..45000L }
    }
    fun ice(token:String):List<org.webrtc.PeerConnection.IceServer> {
        val cfg=JSONObject(request("GET","$callsPath/config",token).body)
        val list=mutableListOf<org.webrtc.PeerConnection.IceServer>()
        fun append(array:JSONArray?) {
            if(array==null) return
            for(i in 0 until array.length()) {
                val obj=array.optJSONObject(i)
                val urls=obj?.optJSONArray("urls") ?: JSONArray().put(obj?.optString("urls") ?: array.optString(i))
                for(j in 0 until urls.length()) {
                    val url=urls.optString(j)
                    if(url.substringBefore(':') !in listOf("stun","turn","turns","stuns")) continue
                    list.add(org.webrtc.PeerConnection.IceServer.builder(url)
                        .setUsername(obj?.optString("username").orEmpty())
                        .setPassword(obj?.optString("credential").orEmpty()).createIceServer())
                }
            }
        }
        append(cfg.optJSONArray("ICEServersConfigs"))
        if(list.isEmpty()) append(cfg.optJSONArray("ICEServers"))
        if(cfg.optBoolean("NeedsTURNCredentials")) append(JSONArray(request("GET","$callsPath/turn-credentials",token).body))
        return list
    }

    fun bolivar(token:String):String {
        val teams=JSONArray(request("GET","/api/v4/users/me/teams",token).body)
        return (0 until teams.length()).map { teams.getJSONObject(it) }
            .firstOrNull { it.optString("name")=="bolivar" }?.getString("id") ?: error("Нет доступа к команде Боливар")
    }
    fun people(token:String,term:String,channel:String?):List<MattermostUser> {
        val field=if(channel==null) "in_team" else "in_channel"
        val id=channel ?: bolivar(token)
        val data=if(term.isBlank()) request("GET","/api/v4/users?$field=$id&per_page=100",token)
            else request("POST","/api/v4/users/search",token,JSONObject().put("term",term).put(field,id).put("limit",50))
        val arr=JSONArray(data.body)
        return (0 until arr.length()).map { parseUser(arr.getJSONObject(it)) }
    }
    fun room(token:String,me:String,kind:String,title:String,users:List<MattermostUser>):Pair<ChatItem,List<String>> {
        val group=kind=="G"
        val response=if(group) request("POST","/api/v4/channels/group",token,JSONArray(users.map { it.id }+me))
            else request("POST","/api/v4/channels",token,JSONObject().put("team_id",bolivar(token)).put("type",kind)
                .put("display_name",title).put("name","bolivar-"+java.util.UUID.randomUUID()))
        val id=JSONObject(response.body).getString("id")
        val failed=if(group) emptyList() else users.filter {
            runCatching { request("POST","/api/v4/channels/$id/members",token,JSONObject().put("user_id",it.id)) }.isFailure
        }.map { it.displayName }
        val label=if(group) users.joinToString { it.displayName } else title
        return ChatItem(id,label,"","",initials=label.take(2).uppercase(),isChannel=!group,channelId=id) to failed
    }

    fun storyChannel(token:String, user:String, join:Boolean=false):String? {
        val teams=JSONArray(request("GET","/api/v4/users/me/teams",token).body)
        val team=(0 until teams.length()).map { teams.getJSONObject(it) }
            .singleOrNull { it.optString("name").equals("bolivar",true) }
            ?: error("Нет доступа к команде «Боливар»")
        val teamId=team.getString("id")
        val slug="bolivar-stories"
        val joined=JSONArray(request("GET","/api/v4/users/$user/teams/$teamId/channels",token).body)
        for(i in 0 until joined.length()) {
            val channel=joined.getJSONObject(i)
            if(channel.optString("name")==slug && channel.optString("type")=="O") return channel.getString("id")
        }
        if(!join) return null
        val existing=request("GET","/api/v4/teams/$teamId/channels/name/$slug",token,allowMissing=true).body
        if(existing.isEmpty()) {
            val data=JSONObject().put("team_id",teamId).put("name",slug).put("type","O")
                .put("display_name","Истории").put("purpose","Истории сотрудников. В ленте приложения видны 24 часа. Материалы и реакции сохраняются в канале.")
            return JSONObject(request("POST","/api/v4/channels",token,data).body).getString("id")
        }
        val channel=JSONObject(existing)
        check(channel.getString("type")=="O" && channel.getString("team_id")==teamId && channel.getString("display_name")=="Истории") {
            "Имя канала уже занято. Обратитесь к администратору."
        }
        val id=channel.getString("id")
        request("POST","/api/v4/channels/$id/members",token,JSONObject().put("user_id",user))
        return id
    }

    fun loadStories(channel:String,token:String):List<Story> {
        val cutoff=System.currentTimeMillis()-STORY_DAY
        val feed=JSONObject(request("GET","/api/v4/channels/$channel/posts?since=$cutoff",token).body)
        val posts=feed.optJSONObject("posts") ?: return emptyList()
        val entries=posts.keys().asSequence().map { posts.getJSONObject(it) }.filter {
            it.optLong("create_at")>cutoff && it.optLong("delete_at")==0L &&
                it.optString("message").startsWith(STORY_TAG) && it.optString("channel_id")==channel
        }.mapNotNull { post ->
            val file=parseAttachments(post,post.getString("id"),token).singleOrNull() ?: return@mapNotNull null
            if(file.size !in 1L..STORY_LIMIT || !(file.mimeType.startsWith("image/") || file.mimeType.startsWith("video/"))) return@mapNotNull null
            Story(post.getString("id"),post.getString("user_id"),"",post.getLong("create_at"),
                post.optString("message").removePrefix(STORY_TAG).trim(),file,
                parseReactions(post.optJSONObject("metadata")?.optJSONArray("reactions")))
        }.sortedBy { it.time }.toList()
        val people=storyNames(entries.map { it.author }.distinct(),token)
        return entries.map { it.copy(name=people[it.author] ?: "Сотрудник") }
    }

    fun storyNames(ids:List<String>,token:String):Map<String,String> =
        ids.chunked(80).flatMap { usersByIds(it,token).values }.associate { it.id to it.displayName.ifBlank { it.username } }

    fun directoryPage(token:String,page:Int):Pair<List<MattermostUser>,Int> {
        val users=JSONArray(request("GET","/api/v4/users?page=$page&per_page=100&active=true",token).body)
        val people=(0 until users.length()).mapNotNull { index ->
            val item=users.getJSONObject(index)
            if(item.optBoolean("is_bot") || item.optLong("delete_at")!=0L || item.optString("id").isBlank()) null
            else parseUser(item)
        }
        return people to users.length()
    }

    fun directChannel(me:String,peer:String,token:String):String =
        JSONObject(request("POST","/api/v4/channels/direct",token,JSONArray(listOf(me,peer))).body).getString("id")

    fun storyReply(me:String,story:Story,text:String,token:String) {
        createPost(directChannel(me,story.author,token),"Ответ на историю · "+java.text.SimpleDateFormat("dd.MM HH:mm",java.util.Locale.getDefault()).format(java.util.Date(story.time))+"\n"+text,token)
    }

    private data class Response(val body: String, val token: String?)

    private fun request(
        method: String,
        path: String,
        token: String? = null,
        body: Any? = null,
        allowMissing:Boolean = false
    ): Response {
        val connection = (URL(baseUrl + path).openConnection() as HttpURLConnection).apply {
            requestMethod = method
            if (path == "/bolivar/read/v1") instanceFollowRedirects = false
            connectTimeout = 15_000
            readTimeout = 20_000
            setRequestProperty("Accept", "application/json")
            if (token != null) setRequestProperty("Authorization", "Bearer $token")
            if (body != null) {
                doOutput = true
                setRequestProperty("Content-Type", "application/json; charset=utf-8")
            }
        }
        if (body != null) {
            connection.outputStream.use { it.write(body.toString().toByteArray(Charsets.UTF_8)) }
        }
        val status = connection.responseCode
        val responseToken = connection.getHeaderField("Token")
            ?: connection.getHeaderField("Mattermost-Token")
        val stream = if (status in 200..299) connection.inputStream else connection.errorStream
        val responseBody = stream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }.orEmpty()
        if (status !in 200..299) {
            val message = runCatching { JSONObject(responseBody).optString("message") }.getOrNull()
                ?.takeIf { it.isNotBlank() }
            connection.disconnect()
            if(status>=500 || status==429 || status==408) throw java.io.IOException("Mattermost ($status)")
            if(allowMissing && status==404) return Response("",null)
            if(status==401) throw SessionExpired()
            throw IllegalStateException(message ?: "Ошибка Mattermost ($status)")
        }
        connection.disconnect()
        return Response(responseBody, responseToken)
    }
}

internal class MattermostSessionStore(context: android.content.Context) {
    private val preferences = context.getSharedPreferences("mattermost_session", android.content.Context.MODE_PRIVATE)

    var serverUrl: String
        get() = preferences.getString("server_url", "") ?: ""
        set(value) { preferences.edit().putString("server_url", value).apply() }

    fun saveToken(token: String) {
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, secretKey())
        val encrypted = cipher.doFinal(token.toByteArray(Charsets.UTF_8))
        val value = cipher.iv + encrypted
        preferences.edit().putString("session_token", Base64.encodeToString(value, Base64.NO_WRAP)).apply()
    }

    fun readToken(): String? = runCatching {
        val value = preferences.getString("session_token", null) ?: return null
        val bytes = Base64.decode(value, Base64.NO_WRAP)
        val iv = bytes.copyOfRange(0, 12)
        val encrypted = bytes.copyOfRange(12, bytes.size)
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.DECRYPT_MODE, secretKey(), GCMParameterSpec(128, iv))
        String(cipher.doFinal(encrypted), Charsets.UTF_8)
    }.getOrNull()

    fun clear() { preferences.edit().remove("session_token").apply() }

    internal fun secretKey(): SecretKey {
        val keyStore = java.security.KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        val alias = "mattermost_session_aes"
        (keyStore.getKey(alias, null) as? SecretKey)?.let { return it }
        val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore")
        generator.init(
            KeyGenParameterSpec.Builder(
                alias,
                KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
            ).setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setRandomizedEncryptionRequired(true)
                .build()
        )
        return generator.generateKey()
    }
}
