package scanner.ml.model

enum class NerLabelPrefix {
    B, // Beginning
    I, // Inside
    L, // Last
    U, // Unit — отдельный токен
    O  // Outside — не сущность
}

enum class NerEntityType {
    FIRST_NAME,
    LAST_NAME,
    MIDDLE_NAME,
    CITY,
    STREET,
    HOUSE,
    DISTRICT,
    REGION,
    COUNTRY
}

data class NerLabel(
    val prefix: NerLabelPrefix,
    val entityType: NerEntityType?
) {

    companion object {

        fun fromString(value: String): NerLabel {
            if (value == "O") {
                return NerLabel(
                    prefix = NerLabelPrefix.O,
                    entityType = null
                )
            }

            val parts = value.split("-", limit = 2)

            require(parts.size == 2) {
                "Invalid NER label: $value"
            }

            val prefix = NerLabelPrefix.valueOf(parts[0])
            val entityType = NerEntityType.valueOf(parts[1])

            require(prefix != NerLabelPrefix.O) {
                "O label must not have an entity type"
            }

            return NerLabel(
                prefix = prefix,
                entityType = entityType
            )
        }
    }
}
