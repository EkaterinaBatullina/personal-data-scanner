package scanner.model

import scanner.service.detector.model.PersonalDataType

data class PersonalDataMention(
    val type: PersonalDataType,
    val value: String,
    val startIndex: Int,
    val endIndex: Int,
)
