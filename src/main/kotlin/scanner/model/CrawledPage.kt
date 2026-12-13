package scanner.model

import java.net.URI

data class CrawledPage(
    val url: URI,
    val html: String,
    val partiallyRead: Boolean,
)
