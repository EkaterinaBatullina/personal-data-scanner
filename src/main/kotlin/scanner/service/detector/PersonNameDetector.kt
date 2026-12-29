package scanner.service.detector

import org.springframework.stereotype.Component
import scanner.ml.initials.InitialsDetector
import scanner.ml.service.NerInferenceService
import scanner.model.PersonMention
import scanner.service.PersonMentionService

@Component
class PersonNameDetector(
    private val nerService: NerInferenceService,
    private val initialsDetector: InitialsDetector,
    private val personMentionService: PersonMentionService,
) {
    fun detect(
        text: String,
        sourceUrl: String,
    ): List<PersonMention> {
        return personMentionService.get(
            text = text,
            nerEntities = nerService.detect(text),
            initialsMentions = initialsDetector.detect(text),
            sourceUrl = sourceUrl,
        )
    }
}
