package ru.sixthcup.evotor.data

import ru.sixthcup.evotor.net.CustomersApi

/**
 * Режим поля поиска клиента на кассе.
 *
 * Одно поле: ровно 4 цифры — поиск по последним четырём, 10–11 — полный номер.
 * Логика вынесена из Activity, чтобы UI и тесты принимали одно и то же решение.
 */
object PhoneSuffix {
    const val LENGTH = 4

    /** Предел списка на сервере; больше — просим полный номер. */
    const val MAX_MATCHES = 20

    enum class Mode { EMPTY, SUFFIX_SHORT, SUFFIX, PHONE_INCOMPLETE, PHONE }

    fun digits(raw: String?): String = raw.orEmpty().filter { it.isDigit() }.take(11)

    fun isSuffix(digits: String): Boolean = digits.length == LENGTH && digits.all { it.isDigit() }

    fun mode(raw: String?): Mode {
        val d = digits(raw)
        return when {
            d.isEmpty() -> Mode.EMPTY
            d.length < LENGTH -> Mode.SUFFIX_SHORT
            d.length == LENGTH -> Mode.SUFFIX
            PhoneUtil.isComplete(d) -> Mode.PHONE
            else -> Mode.PHONE_INCOMPLETE
        }
    }

    /** Один матч выбирается сам; при нескольких нужен ответ гостя. */
    fun autoSelect(matches: List<CustomersApi.SuffixMatch>): CustomersApi.SuffixMatch? =
        matches.singleOrNull()

    /** Подсказка под полем: что касса сделает с текущим вводом. */
    fun hint(raw: String?): String {
        val d = digits(raw)
        return when (mode(d)) {
            Mode.EMPTY -> "4 цифры — поиск по клиентам; 10–11 цифр — полный номер."
            Mode.SUFFIX_SHORT -> "Ещё ${LENGTH - d.length} до поиска по 4 последним."
            Mode.SUFFIX -> "Поиск по последним 4 цифрам."
            Mode.PHONE_INCOMPLETE -> "Полный номер: ${d.length} из 10–11 цифр."
            Mode.PHONE -> "Полный номер."
        }
    }
}
