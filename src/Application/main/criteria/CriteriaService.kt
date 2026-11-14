package pos.application.criteria

import pos.domain.criteria.CriteriaList
import pos.domain.criteria.CriteriaListRepository
import pos.domain.criteria.Criterion
import pos.domain.criteria.CriterionName
import pos.domain.criteria.MaxScore
import pos.domain.criteria.Weight

// сценарии вокруг рубрикатора: задать критерий и посмотреть список
class CriteriaService(private val repository: CriteriaListRepository) {

    fun define(name: String, maxScore: Double, weight: Double): Criterion {
        val list = repository.load()
        val criterion = list.define(CriterionName.of(name), MaxScore.of(maxScore), Weight.of(weight))
        repository.save(list)
        return criterion
    }

    fun current(): CriteriaList {
        return repository.load()
    }

    fun findByName(rawName: String): Criterion? {
        return repository.load().findByName(CriterionName.of(rawName))
    }
}
