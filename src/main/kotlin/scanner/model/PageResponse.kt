package scanner.model

import org.springframework.http.HttpHeaders
import org.springframework.http.HttpStatusCode

data class PageResponse(
    val body: ByteArray,
    val headers: HttpHeaders,
    val statusCode: HttpStatusCode,
    val partiallyRead: Boolean,
)
