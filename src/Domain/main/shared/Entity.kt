package pos.domain.shared

// базовый класс сущностей
// у сущности есть идентичность, которая сохраняется при изменении атрибутов:
// переименованный студент остаётся тем же студентом, поэтому равенство идёт только по id
// объекты значений (Score, StudentName, Grade) неизменяемы и равны по значению
abstract class Entity<ID : Any>(val id: ID) {

    final override fun equals(other: Any?): Boolean =
        this === other || (other is Entity<*> && other::class == this::class && other.id == id)

    final override fun hashCode(): Int = id.hashCode()
}
