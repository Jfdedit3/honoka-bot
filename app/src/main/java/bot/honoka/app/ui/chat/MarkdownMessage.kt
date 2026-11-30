package bot.honoka.app.ui.chat

import android.content.Intent
import android.widget.TextView
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.net.toUri
import io.noties.markwon.AbstractMarkwonPlugin
import io.noties.markwon.Markwon
import io.noties.markwon.MarkwonConfiguration
import io.noties.markwon.core.MarkwonTheme
import io.noties.markwon.ext.strikethrough.StrikethroughPlugin
import io.noties.markwon.ext.tables.TablePlugin
import io.noties.markwon.linkify.LinkifyPlugin

@Composable
fun MarkdownMessage(markdown: String, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val onSurface = MaterialTheme.colorScheme.onSurface.toArgb()
    val link = MaterialTheme.colorScheme.primary.toArgb()
    val codeBackground = MaterialTheme.colorScheme.surfaceContainerLowest.toArgb()
    val blockMargin = with(LocalDensity.current) { 12.dp.roundToPx() }
    val bullet = with(LocalDensity.current) { 4.dp.roundToPx() }
    val markwon = remember(onSurface, link, codeBackground, blockMargin, bullet) {
        Markwon.builder(context)
            .usePlugin(StrikethroughPlugin.create())
            .usePlugin(TablePlugin.create(context))
            .usePlugin(LinkifyPlugin.create())
            .usePlugin(object : AbstractMarkwonPlugin() {
                override fun configureTheme(builder: MarkwonTheme.Builder) {
                    builder
                        .linkColor(link)
                        .isLinkUnderlined(true)
                        .codeTextColor(onSurface)
                        .codeBackgroundColor(codeBackground)
                        .codeBlockTextColor(onSurface)
                        .codeBlockBackgroundColor(codeBackground)
                        .codeBlockMargin(blockMargin)
                        .blockMargin(blockMargin)
                        .bulletWidth(bullet)
                }

                override fun configureConfiguration(builder: MarkwonConfiguration.Builder) {
                    builder.linkResolver { view, url ->
                        runCatching {
                            view.context.startActivity(Intent(Intent.ACTION_VIEW, url.toUri()))
                        }
                    }
                }
            })
            .build()
    }
    AndroidView(
        modifier = modifier,
        factory = { ctx ->
            TextView(ctx).apply {
                setTextColor(onSurface)
                textSize = 16f
                setLineSpacing(0f, 1.2f)
                linksClickable = true
            }
        },
        update = { view ->
            view.setTextColor(onSurface)
            if (markdown.isBlank()) view.text = "" else markwon.setMarkdown(view, markdown)
        },
    )
}
