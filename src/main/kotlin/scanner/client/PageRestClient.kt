package scanner.client

import org.springframework.stereotype.Component
import org.springframework.web.client.RestClient
import io.github.resilience4j.retry.annotation.Retry
import scanner.configuration.property.CrawlerProperties
import scanner.model.PageResponse
import scanner.util.constant.RETRY_NAME

@Component
class PageRestClient(
    private val crawlerProperties: CrawlerProperties,
    private val restClient: RestClient,
) {
    /**
     * Читаем ограниченное число байтов.
     */
    @Retry(name = RETRY_NAME)
    fun getPage(url: String): PageResponse {
        val maxResponseSize = crawlerProperties.maxResponseSize

        return restClient.get()
            .uri(url)
            .exchange { _, response ->
                val body = response.body.readNBytes(maxResponseSize + 1)
                val partiallyRead = body.size > maxResponseSize

                PageResponse(
                    body = body.take(maxResponseSize).toByteArray(),
                    headers = response.headers,
                    statusCode = response.statusCode,
                    partiallyRead = partiallyRead,
                )
            }
    }
}
