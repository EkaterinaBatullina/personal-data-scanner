package scanner.service

import org.springframework.stereotype.Service
import scanner.ml.initials.InitialsMention
import scanner.ml.model.NerEntity
import scanner.ml.model.NerEntityType
import scanner.model.PersonMention

@Service
class PersonMentionService {

    fun get(
        text: String,
        nerEntities: List<NerEntity>,
        initialsMentions: List<InitialsMention>,
        sourceUrl: String,
    ): List<PersonMention> {
        val mentions = mutableListOf<PersonMention>()
        val sortedEntities = nerEntities
            /*
                Чтобы дважды не обрабатывать сущность из условной фамилии
                Иванов
                Которая вошла и в NerEntity как самостоятельную сущность
                Так и в инициалы Иванов И.И.
             */
            .filterNot { entity ->
                initialsMentions.any { mention ->
                    entity.startIndex < mention.endIndex &&
                            entity.endIndex > mention.startIndex
                }
            }
            .sortedBy { it.startIndex }

        /*
            Текущая группа сборки полноценного упоминания человека
            Собирая найденные по нему фамилию имя и отчество
         */
        var currentGroup = mutableListOf<NerEntity>()

        for (entity in sortedEntities) {
            val previous = currentGroup.lastOrNull()
            /*
                Условие от перехода наращивания группы к формированию упоминания

                Группа не пуста
                Идет повтор пришедшей сущности с уже существующей в группе
                Или разделяет сущности не пробел
             */
            if (previous != null &&
                (currentGroup.any { it.type == entity.type } ||
                        previous.endIndex > entity.startIndex ||
                        !text.substring(previous.endIndex, entity.startIndex).isBlank())
            ) {
                mentions.add(createMention(currentGroup, sourceUrl))
                /*
                    После формирования упоминания очищаем текущую группу для последующей сущности
                 */
                currentGroup = mutableListOf()
            }

            currentGroup.add(entity)
        }

        /*
            Добавляем остатки
         */
        if (currentGroup.isNotEmpty()) {
            mentions.add(createMention(currentGroup, sourceUrl))
        }

        /*
            Превращаем инициалы в ту же модель упоминания
            Для дальнейшей группировки обнаруженных сведений по совпадению ФИО
         */
        mentions.addAll(initialsMentions.map { createMention(it, sourceUrl) })

        return mentions.sortedBy { it.startIndex }
    }

    private fun createMention(
        entities: List<NerEntity>,
        sourceUrl: String,
    ) = PersonMention(
        lastName = entities.find { it.type == NerEntityType.LAST_NAME }?.text,
        firstName = entities.find { it.type == NerEntityType.FIRST_NAME }?.text,
        middleName = entities.find { it.type == NerEntityType.MIDDLE_NAME }?.text,
        startIndex = entities.first().startIndex,
        endIndex = entities.last().endIndex,
        sourceUrl = sourceUrl,
    )

    private fun createMention(
        mention: InitialsMention,
        sourceUrl: String,
    ) = PersonMention(
        lastName = mention.surname,
        firstName = mention.initials.getOrNull(0)?.let { "$it." },
        middleName = mention.initials.getOrNull(1)?.let { "$it." },
        startIndex = mention.startIndex,
        endIndex = mention.endIndex,
        sourceUrl = sourceUrl,
    )
}
