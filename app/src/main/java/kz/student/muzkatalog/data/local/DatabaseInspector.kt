package kz.student.muzkatalog.data.local

import android.database.Cursor
import androidx.annotation.StringRes
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kz.student.muzkatalog.R
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** Базаның барлық кестесі, қорғауда көрсетуге ыңғайлы ретпен. */
enum class DbTable(val sqlName: String, @StringRes val title: Int) {
    USERS("users", R.string.db_users),
    TRACKS("tracks", R.string.db_tracks),
    ALBUMS("albums", R.string.db_albums),
    ARTISTS("artists", R.string.db_artists),
    CATALOG("catalog_tracks", R.string.db_catalog),
    PLAYLISTS("playlists", R.string.db_playlists),
    PLAYLIST_TRACKS("playlist_tracks", R.string.db_playlist_tracks),
    REVIEWS("reviews", R.string.db_reviews),
    REACTIONS("track_reactions", R.string.db_reactions),
    HISTORY("listen_history", R.string.db_history),
    FOLLOWED("followed_artists", R.string.db_followed),
    SAVED("saved_tracks", R.string.db_saved),
    LYRICS("lyrics", R.string.db_lyrics),
    TRENDING("trending_tracks", R.string.db_trending),
    BATCHES("catalog_batches", R.string.db_batches),
    SEARCHES("search_results", R.string.db_searches)
}

/** Кестенің бір жолы: баған аты → мәні. */
typealias DbRow = List<Pair<String, String>>

/** Тек оқиды. Кесте аттары DbTable-дан ғана алынады, сондықтан SQL ішіне бөтен мәтін түспейді. */
class DatabaseInspector(private val database: AppDatabase) {

    suspend fun counts(): Map<DbTable, Int> = withContext(Dispatchers.IO) {
        DbTable.entries.associateWith { table ->
            database.query("SELECT COUNT(*) FROM ${table.sqlName}", null).use { if (it.moveToFirst()) it.getInt(0) else 0 }
        }
    }

    suspend fun rows(table: DbTable): List<DbRow> = withContext(Dispatchers.IO) {
        database.query("SELECT * FROM ${table.sqlName} LIMIT $MAX_ROWS", null).use { cursor ->
            List(cursor.count) { index ->
                cursor.moveToPosition(index)
                cursor.row()
            }
        }
    }

    private fun Cursor.row(): DbRow = (0 until columnCount).map { column ->
        val name = getColumnName(column)
        name to when {
            isNull(column) -> "NULL"
            name.endsWith("At") -> SimpleDateFormat("dd.MM.yyyy HH:mm", Locale.ROOT).format(Date(getLong(column)))
            else -> getString(column)
        }
    }

    companion object {
        const val MAX_ROWS = 500
    }
}
