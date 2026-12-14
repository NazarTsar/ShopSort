package com.shopsort.app.domain.usecase

import com.shopsort.app.domain.model.Alternative
import com.shopsort.app.domain.model.Classification
import com.shopsort.app.domain.model.ResultStatus
import com.shopsort.app.domain.repository.HistoryRepository

/** Лаба 6: користувач підтверджує одну з альтернатив невпевненого результату. */
class ChooseAlternativeUseCase(private val history: HistoryRepository?) {

    suspend operator fun invoke(result: Classification, historyId: Long?, choice: Alternative): Classification {
        require(result.status == ResultStatus.UNCERTAIN) { "Choice is only possible for uncertain results" }
        require(result.alternatives.any { it.category == choice.category }) { "Unknown alternative" }
        if (historyId != null) history?.setUserChoice(historyId, choice)
        return result.copy(userChoice = choice)
    }
}
