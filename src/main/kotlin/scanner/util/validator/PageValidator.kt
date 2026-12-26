package scanner.util.validator

import scanner.model.PageResponse

private const val HTML_MEDIA_TYPE = "text/html"
private const val CONTENT_TYPE_HEADER = "Content-Type"

/**
 * Выбранный технический лимит загрузки страницы — 2 МБ.
 */
private const val MAX_RESPONSE_SIZE = 2 * 1024 * 1024

class PageValidator {

    fun validate(pageResponse: PageResponse) {
        validateStatusCode(pageResponse)
        validateContentType(pageResponse)
    }

    private fun validateStatusCode(pageResponse: PageResponse) {
        if (!pageResponse.statusCode.is2xxSuccessful) {
            throw IllegalStateException(
                "HTTP request failed with status code: ${pageResponse.statusCode.value()}"
            )
        }
    }

    private fun validateContentType(pageResponse: PageResponse) {
        val contentType = pageResponse.headers
            .getFirst(CONTENT_TYPE_HEADER)
            ?: throw IllegalArgumentException("Missing Content-Type header")

        val mediaType = contentType.substringBefore(';').trim()

        require(mediaType.equals(HTML_MEDIA_TYPE, ignoreCase = true)) {
            "Unsupported content type: $contentType"
        }
    }
}
