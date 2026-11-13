package pos.domain.grading

import pos.domain.criteria.CriterionId
import pos.domain.shared.formatNumber
import pos.domain.shared.invariant
import pos.domain.student.StudentId
import java.time.LocalDate

// объект значения: сырой балл
// сам по себе он знает только то, что число конечное и неотрицательное,
// а верхняя граница зависит от критерия и проверяется в GradeFactory
@JvmInline
value class Score private constructor(val value: Double) {
    override fun toString(): String {
        return formatNumber(value)
    }

    companion object {
        fun of(value: Double): Score {
            invariant(value.isFinite() && value >= 0.0) { "Балл должен быть неотрицательным числом, получено ${formatNumber(value)}" }
            return Score(value)
        }
    }
}

// объект значения: необязательный комментарий преподавателя, пустой текст означает отсутствие комментария
@JvmInline
value class Comment private constructor(val value: String) {
    override fun toString(): String {
        return value
    }

    companion object {
        const val MAX_LENGTH = 500

        fun of(raw: String?): Comment? {
            val text = raw?.trim().orEmpty()
            if (text.isEmpty()) {
                return null
            }
            invariant(text.length <= MAX_LENGTH) { "Комментарий не должен быть длиннее $MAX_LENGTH символов" }
            return Comment(text)
        }
    }
}

// объект значения: оценка, то есть факт о том, что этот студент по этому критерию получил такой балл,
// плюс дата и необязательный комментарий
// факт неизменяем, поэтому изменение оценки заменяет факт новым в Gradebook
// конструктор internal, поэтому вне доменного модуля оценку можно получить только через GradeFactory,
// которая проверяет инварианты по рубрикатору
class Grade internal constructor(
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
