package pos.infrastructure.persistence

import pos.domain.criteria.CriteriaList
import pos.domain.criteria.Criterion
import pos.domain.criteria.CriterionId
import pos.domain.criteria.CriterionName
import pos.domain.criteria.MaxScore
import pos.domain.criteria.Weight
import pos.domain.grading.GradeFactory
import pos.domain.grading.Gradebook
import pos.domain.student.Student
import pos.domain.student.StudentId
import pos.domain.student.StudentName
import java.time.LocalDate

// преобразователь DTO и домена для хранилища
// восстановление всегда идёт через собственные конструкторы и фабрику домена, поэтому все инварианты
// проверяются заново, и испорченный или вручную изменённый файл не может дать некорректную модель
class PersistenceMapper(private val gradeFactory: GradeFactory) {

    fun toRecord(student: Student): StudentRecord {
        return StudentRecord(student.id.value, student.name.value)
    }

    fun toDomain(record: StudentRecord): Student {
        return Student(StudentId(record.id), StudentName.of(record.name))
    }

    fun toRecords(criteria: CriteriaList): List<CriterionRecord> {
        return criteria.all.map {
            CriterionRecord(it.id.value, it.name.value, it.maxScore.value, it.weight.value)
        }
    }

    fun toCriteriaList(records: List<CriterionRecord>): CriteriaList {
        return CriteriaList.restore(
            records.map { Criterion(CriterionId(it.id), CriterionName.of(it.name), MaxScore.of(it.maxScore), Weight.of(it.weight)) },
        )
    }

    fun toRecords(gradebook: Gradebook): List<GradeRecord> {
        return gradebook.grades.map {
            GradeRecord(it.studentId.value, it.criterionId.value, it.score.value, it.assessedOn.toString(), it.comment?.value)
        }
    }

    fun toGradebook(studentId: StudentId, records: List<GradeRecord>, criteria: CriteriaList): Gradebook {
        return Gradebook.restore(
            studentId,
            records.map {
                gradeFactory.assess(
                    criteria = criteria,
                    studentId = StudentId(it.studentId),
                    criterionId = CriterionId(it.criterionId),
                    score = it.score,
                    assessedOn = LocalDate.parse(it.assessedOn),
                    comment = it.comment,
                )
            },
        )
    }
}
