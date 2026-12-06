package scanner.controller.model.response

import java.net.URI

data class ScanResponse(
    val pages: List<CrawledPageResponse>
)