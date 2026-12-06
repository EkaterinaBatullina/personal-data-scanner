package scanner.fetcher

import scanner.model.CrawledPage

interface PageFetcher {
    fun fetch(url: String): CrawledPage
}
