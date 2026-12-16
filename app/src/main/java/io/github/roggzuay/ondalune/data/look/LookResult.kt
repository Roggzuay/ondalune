package io.github.roggzuay.ondalune.data.look

sealed interface LookResult {
    data class Ok(val look: Look) : LookResult
    data class Invalid(val errors: List<LookError>) : LookResult
    data object TooNew : LookResult
}
data class LookError(val path: String, val message: String)
