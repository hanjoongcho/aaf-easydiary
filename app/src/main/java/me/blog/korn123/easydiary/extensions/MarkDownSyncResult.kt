package me.blog.korn123.easydiary.extensions

/**
 * Summary of a markdown sync run (`ComponentActivity.syncMarkDown`).
 *
 * The lab build shows it in a dialog after a long-press sync on a tree node so the outcome of the GitHub API
 * requests can be read at a glance: whether the token was available, how many diaries were created, updated,
 * left unchanged or skipped, and which requests failed with their HTTP code or error message.
 */
data class MarkDownSyncResult(
    val targetPath: String,
    val status: Status,
    val createdCount: Int = 0,
    val updatedCount: Int = 0,
    val unchangedCount: Int = 0,
    val skippedCount: Int = 0,
    val failedCount: Int = 0,
    val errors: List<String> = emptyList(),
) {
    enum class Status {
        /** Every request succeeded. */
        SUCCESS,

        /** Some requests succeeded and some failed. */
        PARTIAL,

        /** Nothing succeeded, or the run stopped on an unexpected error. */
        FAILED,

        /** The GitHub Personal Access Token diary is missing or duplicated. */
        TOKEN_MISSING,
    }
}
