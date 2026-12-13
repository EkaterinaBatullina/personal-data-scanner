package scanner

import org.springframework.boot.autoconfigure.SpringBootApplication
import org.springframework.boot.context.properties.ConfigurationPropertiesScan
import org.springframework.boot.runApplication

@ConfigurationPropertiesScan
@SpringBootApplication
class PersonalDataScannerApplication

fun main(args: Array<String>) {
    runApplication<PersonalDataScannerApplication>(*args)
}