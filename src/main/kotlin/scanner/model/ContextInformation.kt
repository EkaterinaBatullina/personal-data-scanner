package scanner.model

import scanner.service.detector.model.PersonalDataType

data class ContextInformation(
    val value: String,
    val startIndex: Int,
    val endIndex: Int,
    val type: ContextInformationType,
    val personalDataType: PersonalDataType? = null,
)
