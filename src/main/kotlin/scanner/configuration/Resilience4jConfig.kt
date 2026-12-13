package scanner.configuration

import io.github.resilience4j.common.retry.configuration.RetryConfigCustomizer
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.web.client.ResourceAccessException
import org.springframework.web.client.RestClientResponseException
import scanner.util.constant.RETRY_NAME

@Configuration
class Resilience4jConfig {

    @Bean
    fun pageRetryCustomizer(): RetryConfigCustomizer {
        return RetryConfigCustomizer.of(RETRY_NAME) { builder ->
            builder.retryOnException { throwable ->
                when(throwable) {
                    is RestClientResponseException -> throwable.statusCode.is5xxServerError
                    is ResourceAccessException -> true
                    else -> false
                }
            }
        }
    }
}
