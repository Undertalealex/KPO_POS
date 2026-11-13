package pos.domain.student

// порт репозитория: домен говорит, что ему нужно от хранения,
// а как именно хранить (json файл, память, база данных) решает инфраструктура
interface StudentRepository {
    fun save(student: Student)
    fun findById(id: StudentId): Student?
    fun findByName(name: StudentName): Student?
    fun findAll(): List<Student>
}
