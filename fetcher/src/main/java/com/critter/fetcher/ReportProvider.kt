package com.critter.fetcher

import android.content.ContentProvider
import android.content.ContentValues
import android.database.Cursor
import android.database.MatrixCursor
import android.net.Uri
import com.critter.contract.ReportContract
import com.critter.contract.reportToRows

/**
 * Hands the report to Critter, read-only. Android lets only apps signed with the same key read it
 * (the READ_FETCHED permission in the manifest). Whatever the reader sends with its question is
 * ignored, so nothing can come in this way, and nothing here can be changed from outside.
 */
class ReportProvider : ContentProvider() {
    override fun onCreate(): Boolean = true

    override fun query(
        uri: Uri,
        projection: Array<out String>?,
        selection: String?,
        selectionArgs: Array<out String>?,
        sortOrder: String?,
    ): Cursor {
        val cursor = MatrixCursor(ReportContract.COLUMNS)
        val context = context ?: return cursor
        val report = Fetching.currentReport(context) ?: return cursor
        for (row in reportToRows(report)) {
            cursor.addRow(arrayOf<Any>(row.kind, row.text, row.detail, row.link, row.time))
        }
        return cursor
    }

    override fun getType(uri: Uri): String = "vnd.android.cursor.dir/vnd.com.critter.report"

    override fun insert(uri: Uri, values: ContentValues?): Uri? = throw UnsupportedOperationException("read-only")

    override fun delete(uri: Uri, selection: String?, selectionArgs: Array<out String>?): Int =
        throw UnsupportedOperationException("read-only")

    override fun update(uri: Uri, values: ContentValues?, selection: String?, selectionArgs: Array<out String>?): Int =
        throw UnsupportedOperationException("read-only")
}
