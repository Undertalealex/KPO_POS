package pos.domain.grading

import pos.domain.criteria.CriterionId
import pos.domain.shared.formatNumber
import pos.domain.student.StudentId
import java.time.LocalDate

// объект значения: сырой балл
@JvmInline
value class Score(val value: Double) {
    override fun toString(): String {
        return formatNumber(value)
    }
}

// объект значения: необязательный комментарий преподавателя
@JvmInline
value class Comment private constructor(val value: String) {
    override fun toString(): String {
        return value
    }

    companion object {
        fun of(raw: String?): Comment? {
            val text = raw?.trim().orEmpty()
            if (text.isEmpty()) {
                return null
            }
            return Comment(text)
        }
    }
}

// объект значения: оценка, то есть факт о том, что студент получил балл по критерию
class Grade(
    val studentId: StudentId,
    val criterionId: CriterionId,
    val score: Score,
    val assessedOn: LocalDate,
    val comment: Comment?,
) {
    override fun equals(other: Any?): Boolean {
        return this === other || (other is Grade &&
            studentId == other.studentId &&
            criterionId == other.criterionId &&
            score == other.score &&
            assessedOn == other.assessedOn &&
            comment == other.comment)
    }

    override fun hashCode(): Int {
        var result = studentId.hashCode()
        result = 31 * result + criterionId.hashCode()
        result = 31 * result + score.hashCode()
        result = 31 * result + assessedOn.hashCode()
        result = 31 * result + (comment?.hashCode() ?: 0)
        return result
    }

    override fun toString(): String {
        return "Grade(student=$studentId, criterion=$criterionId, score=$score, on=$assessedOn, comment=$comment)"
    }
}
