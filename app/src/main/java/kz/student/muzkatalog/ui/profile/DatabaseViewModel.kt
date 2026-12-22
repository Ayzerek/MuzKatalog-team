package kz.student.muzkatalog.ui.profile

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kz.student.muzkatalog.MuzKatalogApp
import kz.student.muzkatalog.data.local.DatabaseInspector
import kz.student.muzkatalog.data.local.DbRow
import kz.student.muzkatalog.data.local.DbTable

data class DatabaseUiState(
    val counts: Map<DbTable, Int> = emptyMap(),
    /** null – кестелер тізімі. */
    val table: DbTable? = null,
    /** null – әлі оқылып жатыр. */
    val rows: List<DbRow>? = null
)

class DatabaseViewModel(private val inspector: DatabaseInspector) : ViewModel() {

    private val _uiState = MutableStateFlow(DatabaseUiState())
    val uiState: StateFlow<DatabaseUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            val counts = inspector.counts()
            _uiState.update { it.copy(counts = counts) }
        }
    }

    fun open(table: DbTable) {
        _uiState.update { it.copy(table = table, rows = null) }
        viewModelScope.launch {
            val rows = inspector.rows(table)
            _uiState.update { if (it.table == table) it.copy(rows = rows) else it }
        }
    }

    fun close() = _uiState.update { it.copy(table = null, rows = null) }

    companion object {
        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val app = this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY] as MuzKatalogApp
                DatabaseViewModel(app.container.databaseInspector)
            }
        }
    }
}
