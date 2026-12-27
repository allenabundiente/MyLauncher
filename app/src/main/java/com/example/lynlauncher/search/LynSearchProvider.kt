package com.example.lynlauncher.search

import android.app.SearchManager
import android.content.ContentProvider
import android.content.ContentValues
import android.database.Cursor
import android.database.MatrixCursor
import android.net.Uri
import android.provider.BaseColumns

/**
 * Read-only Android search suggestions for LYN apps and HOME notes.
 * It answers search_suggest_query and returns an empty cursor for other paths.
 * It runs offline, returns only local data and never writes.
 */
class LynSearchProvider : ContentProvider() {

    override fun onCreate(): Boolean = true

    override fun query(
        uri: Uri,
        projection: Array<out String>?,
        selection: String?,
        selectionArgs: Array<out String>?,
        sortOrder: String?,
    ): Cursor {
        val context = context ?: return MatrixCursor(COLUMNS)
        val segments = uri.pathSegments.orEmpty()
        val path = segments.firstOrNull()?.lowercase()
        if (path != SearchManager.SUGGEST_URI_PATH_QUERY) {
            // Shortcut refresh and unknown paths have no rows.
            return MatrixCursor(COLUMNS)
        }
        val rawQuery = when {
            segments.size >= 2 -> segments.drop(1).joinToString("/")
            selectionArgs?.isNotEmpty() == true -> selectionArgs[0]
            else -> ""
        }
        val query = LynSearchIndex.cleanQuery(rawQuery)
        if (query.isEmpty()) return MatrixCursor(COLUMNS)
        val limit = uri.getQueryParameter(SearchManager.SUGGEST_PARAMETER_LIMIT)
            ?.trim()
            ?.toIntOrNull()
            ?.coerceIn(1, LynSearchIndex.MAX_RESULTS)
            ?: LynSearchIndex.DEFAULT_RESULTS
        val cursor = MatrixCursor(COLUMNS, limit)
        for (row in LynSearchIndex.suggest(context, query, limit)) {
            val data = row.intentData ?: continue
            cursor.addRow(
                arrayOf<Any?>(
                    cursor.count.toLong(),
                    row.title,
                    row.subtitle,
                    IntentAction,
                    data,
                ),
            )
        }
        return cursor
    }

    override fun getType(uri: Uri): String? {
        val path = uri.pathSegments?.firstOrNull()?.lowercase()
        return if (path == SearchManager.SUGGEST_URI_PATH_QUERY) {
            SearchManager.SUGGEST_MIME_TYPE
        } else {
            null
        }
    }

    // The provider is read-only: other apps cannot add, change or remove data.
    override fun insert(uri: Uri, values: ContentValues?): Uri? {
        throw UnsupportedOperationException("LYN search is read-only")
    }

    override fun update(
        uri: Uri,
        values: ContentValues?,
        selection: String?,
        selectionArgs: Array<out String>?,
    ): Int = 0

    override fun delete(uri: Uri, selection: String?, selectionArgs: Array<out String>?): Int = 0

    private companion object {
        const val IntentAction = "android.intent.action.VIEW"

        val COLUMNS = arrayOf(
            BaseColumns._ID,
            SearchManager.SUGGEST_COLUMN_TEXT_1,
            SearchManager.SUGGEST_COLUMN_TEXT_2,
            SearchManager.SUGGEST_COLUMN_INTENT_ACTION,
            SearchManager.SUGGEST_COLUMN_INTENT_DATA,
        )
    }
}
