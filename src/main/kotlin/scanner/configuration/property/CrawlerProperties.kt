package scanner.configuration.property

import org.springframework.boot.context.properties.ConfigurationProperties

@ConfigurationProperties(prefix = "scanner.crawler")
data class CrawlerProperties(
    var maxPages: Int,
    var maxResponseSize: Int,
)
