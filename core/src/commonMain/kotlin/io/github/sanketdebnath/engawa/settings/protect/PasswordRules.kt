package io.github.sanketdebnath.engawa.settings.protect

private const val MIN_PASSWORD_LENGTH = 4
private const val MIN_KITSU_PASSWORD_LENGTH = 3
const val MAX_PASSWORD_LENGTH = 24

private val regexEmail = Regex("^[A-Z0-9._%+-]+@[A-Z0-9.-]+\\.[A-Z]{2,6}$", RegexOption.IGNORE_CASE)

fun isPasswordLongEnough(password: String) = password.length >= MIN_PASSWORD_LENGTH

fun isValidEmail(email: String) = regexEmail.matches(email)

/** Both values have to be trimmed, as they are sent that way. */
fun canSignInToKitsu(email: String, password: String) =
	isValidEmail(email) && password.length >= MIN_KITSU_PASSWORD_LENGTH
