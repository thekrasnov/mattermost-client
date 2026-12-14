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
    val createAt: Long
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

    fun channels(userId: String, token: String): List<MattermostChannel> {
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

        // Mattermost uses the two member IDs as the technical name of a direct channel.
        // Resolve the other member once in a batch so the UI can show their display name.
        val directUserIds = channels.values
            .filter { it.type == "D" }
            .flatMap { channel -> channel.name.split("__").filter { it.isNotBlank() && it != userId } }
            .distinct()
        val directUsers = if (directUserIds.isEmpty()) emptyMap() else
            runCatching { usersByIds(directUserIds, token) }.getOrDefault(emptyMap())
        val unreadCounts = unreadCounts(userId, channels.keys.toList(), token)

        return channels.values.map { channel ->
            val displayName = if (channel.type == "D") {
                val otherUserId = channel.name.split("__").firstOrNull { it.isNotBlank() && it != userId }
                directUsers[otherUserId]?.displayName.orEmpty()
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

    fun posts(channelId: String, currentUserId: String, token: String, trackReadStatus: Boolean = false): List<MessageItem> {
        val json = JSONObject(
            request("GET", "/api/v4/channels/$channelId/posts?page=0&per_page=60", token = token).body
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
                edited = post.optLong("edit_at") > 0,
                reactions = parseReactions(post.optJSONObject("metadata")?.optJSONArray("reactions"))
            )
        }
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

    fun createPost(channelId: String, message: String, token: String, fileIds: List<String> = emptyList(), reply: MessageItem? = null): MessageItem {
        val body = JSONObject().put("channel_id", channelId).put("message", message)
        if (reply != null) {
            body.put("root_id", reply.rootId.ifBlank { reply.postId })
            body.put("props", JSONObject().put("bolivar_reply_to",reply.postId))
        }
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
        val boundary = "----TeamChatUpload${System.nanoTime()}"
        val connection = (URL("$baseUrl/api/v4/files").openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            connectTimeout = 15_000
            readTimeout = 60_000
            doOutput = true
            setRequestProperty("Accept", "application/json")
            setRequestProperty("Authorization", "Bearer $token")
            setRequestProperty("Content-Type", "multipart/form-data; boundary=$boundary")
        }
        connection.outputStream.use { output ->
            output.write("--$boundary\r\nContent-Disposition: form-data; name=\"channel_id\"\r\n\r\n$channelId\r\n".toByteArray(Charsets.UTF_8))
            val safeName = fileName.replace("\"", "_").replace("\r", "_").replace("\n", "_")
            output.write("--$boundary\r\nContent-Disposition: form-data; name=\"files\"; filename=\"$safeName\"\r\nContent-Type: $mimeType\r\n\r\n".toByteArray(Charsets.UTF_8))
            output.write(bytes)
            output.write("\r\n--$boundary--\r\n".toByteArray(Charsets.UTF_8))
        }
        val status = connection.responseCode
        val stream = if (status in 200..299) connection.inputStream else connection.errorStream
        val responseBody = stream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }.orEmpty()
        connection.disconnect()
        if (status !in 200..299) {
            val detail = runCatching { JSONObject(responseBody).optString("message") }.getOrNull()?.takeIf { it.isNotBlank() }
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

    private data class Response(val body: String, val token: String?)

    private fun request(
        method: String,
        path: String,
        token: String? = null,
        body: Any? = null
    ): Response {
        val connection = (URL(baseUrl + path).openConnection() as HttpURLConnection).apply {
            requestMethod = method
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
