package scanner.controller.model.response

import java.net.URI

data class CrawledPageResponse (
    val url: URI,
    val html: String,
)