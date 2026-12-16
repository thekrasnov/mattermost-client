package ru.example.teamchat

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withLink

// Preserve the visible destination, including in [title](URL) and <URL>.
private val address = Regex(
    """```[\s\S]*?```|`[^`\n]*`|(?<![\p{L}\p{N}_@./:-])(?:https?://|www\.|(?:[\p{L}\p{N}-]+\.)+(?:ru|рф|com|org|net|io|su|me|app|pro|biz|info|dev|online|site)(?![\p{L}\p{N}_-]))[^\s\p{Z}<>"«»“”`\\]*""",
    RegexOption.IGNORE_CASE
)

internal data class ChatUrl(val from:Int,val end:Int,val url:String)
internal fun chatUrls(text:String):List<ChatUrl> = address.findAll(text).mapNotNull { match ->
    val raw=match.value
    if(raw.startsWith('`')) return@mapNotNull null
    var end=raw.length
    var round=raw.count { it==')' }-raw.count { it=='(' }
    var square=raw.count { it==']' }-raw.count { it=='[' }
    var curly=raw.count { it=='}' }-raw.count { it=='{' }
    while(end>0) {
        val ch=raw[end-1]
        when {
            ch in ".,;:!?…'’*" -> end--
            ch==')' && round>0 -> { round--; end-- }
            ch==']' && square>0 -> { square--; end-- }
            ch=='}' && curly>0 -> { curly--; end-- }
            else -> break
        }
    }
    val part=raw.take(end)
    val scheme=part.substringBefore("://","").lowercase()
    val url=if(scheme=="https" || scheme=="http") scheme+"://"+part.substringAfter("://") else "https://"+part
    val host=url.substringAfter("://").substringBefore('/').substringBefore('?').substringBefore('#')
    if(host.isBlank() || host.startsWith(':') || '@' in host || host.equals("www",true) || part.endsWith("://")) return@mapNotNull null
    ChatUrl(match.range.first,match.range.first+end,url)
}.toList()

internal fun chatLinks(raw:String,context:Context) = buildAnnotatedString {
    val text=raw.displayEmoji()
    var cursor=0
    for(link in chatUrls(text)) {
        append(text.substring(cursor,link.from))
        val style=TextLinkStyles(style=SpanStyle(textDecoration=TextDecoration.Underline))
        withLink(LinkAnnotation.Url(link.url,style) {
            runCatching {
                val uri=Uri.parse(link.url)
                require(uri.scheme in listOf("https","http") && !uri.host.isNullOrBlank())
                context.startActivity(Intent(Intent.ACTION_VIEW,uri).addCategory(Intent.CATEGORY_BROWSABLE))
            }.onFailure { Toast.makeText(context,"Не удалось открыть ссылку",Toast.LENGTH_SHORT).show() }
        }) { append(text.substring(link.from,link.end)) }
        cursor=link.end
    }
    append(text.substring(cursor))
}
