package scanner.service.detector

import scanner.service.detector.model.DetectionResult
import scanner.service.detector.model.PersonalDataType

class SnilsDetector : DataPatternDetector {

    private val snilsRegex = Regex(
        """(?<![A-Za-zА-Яа-яЁё0-9])(?:\d{3}-\d{3}-\d{3} \d{2}|\d{11})(?![A-Za-zА-Яа-яЁё0-9])"""
    )

    override fun detect(text: String): List<DetectionResult> {
        return snilsRegex.findAll(text)
            .filter { isValidSnils(it.value) }
            .map { match ->
                DetectionResult(
                    type = PersonalDataType.SNILS,
                    value = match.value,
                    startIndex = match.range.first,
                    endIndex = match.range.last + 1
                )
            }
            .toList()
    }

    private fun isValidSnils(value: String): Boolean {
        val digits = value.filter { it.isDigit() }
        val number = digits.substring(0, 9).map { it.digitToInt() }
        val controlNumber = digits.substring(9, 11).toInt()

        val checksum = number
            .mapIndexed { index, digit -> digit * (9 - index) }
            .sum()

        val expectedControlNumber = when {
            checksum < 100 -> checksum
            checksum == 100 || checksum == 101 -> 0
            else -> checksum % 101 % 100
        }

        return controlNumber == expectedControlNumber
    }
}
