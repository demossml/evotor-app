package ru.sixthcup.evotor.data

/**
 * Чем касса может снова представить гостя серверу без полного телефона:
 * 4 последние цифры + userId. Ровно то, что ждёт `POST /api/devices/customers/suffix/select`.
 */
data class PhoneIdentity(val suffix: String, val userId: Int)

object PhoneRenewal {
    /** Последние 4 цифры введённого номера; коротко/невалидно → null. */
    fun suffixOf(digits: String): String? {
        val d = digits.filter(Char::isDigit)
        return d.takeLast(4).takeIf { d.length >= 4 }
    }

    /** Идентичность из введённых цифр + userId из профиля (lookup/register/select). */
    fun of(typedDigits: String?, userId: Int?): PhoneIdentity? {
        val suffix = typedDigits?.let(::suffixOf) ?: return null
        val id = userId ?: return null
        return if (id > 0) PhoneIdentity(suffix, id) else null
    }

    /** Для профиля из `suffix/select` суффикс уже известен. */
    fun fromSuffix(suffix: String, userId: Int?): PhoneIdentity? {
        val s = suffix.filter(Char::isDigit).takeIf { it.length == 4 } ?: return null
        val id = userId ?: return null
        return if (id > 0) PhoneIdentity(s, id) else null
    }

    /** Чем продлевать. null — карта не телефонная или идентичность потеряна (старая сессия). */
    fun credential(card: CardInfo): PhoneIdentity? {
        if (!CardSession.isPhoneCard(card)) return null
        val s = card.phoneSuffix?.takeIf { it.length == 4 } ?: return null
        val id = card.phoneUserId?.takeIf { it > 0 } ?: return null
        return PhoneIdentity(s, id)
    }
}
