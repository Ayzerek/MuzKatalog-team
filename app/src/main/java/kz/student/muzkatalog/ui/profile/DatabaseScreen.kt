package kz.student.muzkatalog.ui.profile

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import kz.student.muzkatalog.R
import kz.student.muzkatalog.data.local.DatabaseInspector
import kz.student.muzkatalog.data.local.DbRow
import kz.student.muzkatalog.data.local.DbTable
import kz.student.muzkatalog.ui.components.FullScreenLoading
import kz.student.muzkatalog.ui.components.ScreenTopBar
import kz.student.muzkatalog.ui.components.glass
import kz.student.muzkatalog.ui.theme.Radius
import kz.student.muzkatalog.ui.theme.Spacing
import kz.student.muzkatalog.ui.theme.TabularNumbers

/** SQLite базасын қорғауда көрсетуге арналған бет. Тек debug нұсқада ашылады: онда барлық аккаунт көрінеді. */
@Composable
fun DatabaseRoute(onBack: () -> Unit, viewModel: DatabaseViewModel = viewModel(factory = DatabaseViewModel.Factory)) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    BackHandler(enabled = state.table != null) { viewModel.close() }
    Column(
        Modifier
            .fillMaxSize()
            .statusBarsPadding()
    ) {
        val table = state.table
        ScreenTopBar(
            title = stringResource(table?.title ?: R.string.db_title),
            onBack = { if (table == null) onBack() else viewModel.close() }
        )
        val rows = state.rows
        when {
            table == null -> TableList(state.counts, viewModel::open)
            rows == null -> FullScreenLoading()
            else -> RowList(table, state.counts[table] ?: rows.size, rows)
        }
    }
}

@Composable
private fun TableList(counts: Map<DbTable, Int>, onOpen: (DbTable) -> Unit) {
    LazyColumn(contentPadding = PaddingValues(bottom = Spacing.xl)) {
        items(DbTable.entries, key = { it.name }) { table ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onOpen(table) }
                    .padding(horizontal = Spacing.l, vertical = Spacing.m),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(Modifier.weight(1f)) {
                    Text(stringResource(table.title), style = MaterialTheme.typography.titleSmall)
                    Text(
                        text = table.sqlName,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Text(counts[table]?.toString().orEmpty(), style = MaterialTheme.typography.titleMedium.merge(TabularNumbers))
            }
        }
    }
}

@Composable
private fun RowList(table: DbTable, total: Int, rows: List<DbRow>) {
    LazyColumn(
        contentPadding = PaddingValues(start = Spacing.l, end = Spacing.l, bottom = Spacing.xl),
        verticalArrangement = Arrangement.spacedBy(Spacing.s)
    ) {
        item {
            val muted = MaterialTheme.colorScheme.onSurfaceVariant
            Text(
                text = if (total > DatabaseInspector.MAX_ROWS) {
                    stringResource(R.string.db_rows_part, total, DatabaseInspector.MAX_ROWS)
                } else {
                    stringResource(R.string.db_rows, total)
                },
                style = MaterialTheme.typography.bodyMedium,
                color = muted
            )
            if (table == DbTable.USERS) {
                Text(stringResource(R.string.db_users_note), style = MaterialTheme.typography.bodyMedium, color = muted)
            }
        }
        items(rows) { row -> RowCard(row) }
    }
}

@Composable
private fun RowCard(row: DbRow) {
    Surface(shape = Radius.medium, color = glass(), modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(Spacing.m), verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
            row.forEach { (column, value) ->
                Row {
                    Text(
                        text = column,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.width(Spacing.dbColumn)
                    )
                    Text(
                        text = value,
                        style = MaterialTheme.typography.bodyMedium,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}
