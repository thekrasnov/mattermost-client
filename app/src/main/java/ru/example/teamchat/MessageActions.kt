package ru.example.teamchat

internal enum class MessageSwipe { REPLY, FORWARD, NONE }

internal fun messageSwipe(dx: Float, threshold: Float) = when {
    dx <= -threshold -> MessageSwipe.REPLY
    dx >= threshold -> MessageSwipe.FORWARD
    else -> MessageSwipe.NONE
}

// A direct interaction confirms only this post, never unrelated earlier posts.
internal fun mergeReadMarks(
    incoming: List<MessageItem>, previous: List<MessageItem>, self: String
): List<MessageItem> {
    val confirmed = previous.filter { it.mine && it.read }.mapTo(hashSetOf()) { it.postId }
    incoming.filterNot { it.mine }.mapTo(confirmed) { it.replyId }
    confirmed.remove("")
    return incoming.map { item ->
        if (item.mine && !item.read && item.postId.isNotBlank() &&
            (item.postId in confirmed || item.reactions.values.any { users ->
                users.any { it.isNotBlank() && it != self }
            })) item.copy(read = true) else item
    }
}
