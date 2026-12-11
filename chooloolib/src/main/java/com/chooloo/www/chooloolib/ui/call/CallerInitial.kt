package com.chooloo.www.chooloolib.ui.call

private val formattedPhoneNumber =
    Regex("""[\p{Nd}+().*#\-\s\p{Zs}]+(?:(?:ext\.?|x)\s*\p{Nd}+)?""", RegexOption.IGNORE_CASE)

internal fun callerInitial(displayName: String?, number: String?): String? {
    val name = displayName?.trim().orEmpty()
    if (name.isEmpty() || name == number?.trim() || formattedPhoneNumber.matches(name)) {
        return null
    }

    val letter = name.codePoints().filter { Character.isLetter(it) }.findFirst()
    return if (letter.isPresent) String(Character.toChars(letter.asInt)) else null
}
