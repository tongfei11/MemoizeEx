package net.wastu.memoize.ui

import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import kotlinx.coroutines.withTimeoutOrNull

/** The visible action uses the same deadline as the durable deletion transaction. */
suspend fun showUndoUntil(
    snackbar: SnackbarHostState,
    message: String,
    deadline: Long,
    onUndo: suspend () -> Boolean,
    expiredMessage: String = "撤销已超时，可在“恢复版本”中找回。",
) {
    snackbar.currentSnackbarData?.dismiss()
    val remaining = deadline - System.currentTimeMillis()
    if (remaining <= 0) {
        snackbar.showSnackbar(expiredMessage)
        return
    }
    val result = withTimeoutOrNull(remaining) {
        snackbar.showSnackbar(message, "撤销", duration = SnackbarDuration.Indefinite)
    }
    if (result == SnackbarResult.ActionPerformed && !onUndo()) snackbar.showSnackbar(expiredMessage)
}
