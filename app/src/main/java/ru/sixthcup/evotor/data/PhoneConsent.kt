package ru.sixthcup.evotor.data

/**
 * Правило согласия на обработку телефона на кассе.
 *
 * 4 последние цифры — поиск без согласия. Полный номер и выпуск карты — только когда
 * кассир отметил согласие гостя. Согласие не запоминается: это разрешение на конкретное
 * действие, а не настройка кассы.
 */
object PhoneConsent {
    const val MESSAGE =
        "Отметьте согласие клиента: поиск по полному номеру и выпуск карты — только с ним."

    fun fullLookupAllowed(checked: Boolean): Boolean = checked

    fun createAllowed(checked: Boolean): Boolean = checked
}
