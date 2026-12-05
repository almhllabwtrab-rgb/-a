package com.lawfirm.manager.viewmodel

import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import com.lawfirm.manager.LawFirmApp
import com.lawfirm.manager.data.*
import com.lawfirm.manager.util.toMillis
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.time.LocalDate

@Composable
inline fun <reified T : ViewModel> appViewModel(key: String? = null, crossinline build: (CaseRepository) -> T): T {
    val repo = (LocalContext.current.applicationContext as LawFirmApp).container.repo
    return viewModel(key = key, factory = object : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <V : ViewModel> create(modelClass: Class<V>): V = build(repo) as V
    })
}

private fun <T> Flow<T>.state(scope: kotlinx.coroutines.CoroutineScope, initial: T) =
    stateIn(scope, SharingStarted.WhileSubscribed(5000), initial)

class DashboardViewModel(repo: CaseRepository) : ViewModel() {
    private val start = LocalDate.now().toMillis()
    val todayHearings = repo.hearings(start, LocalDate.now().plusDays(1).toMillis()).state(viewModelScope, emptyList())
    val weekHearings = repo.hearings(start, LocalDate.now().plusDays(8).toMillis()).state(viewModelScope, emptyList())
    val activeCases = repo.activeCount.state(viewModelScope, 0)
    val ledger = repo.ledger.state(viewModelScope, emptyList())
}

@OptIn(ExperimentalCoroutinesApi::class)
class ScheduleViewModel(private val repo: CaseRepository) : ViewModel() {
    /** 0 = today, 1 = next 7 days, 2 = all upcoming */
    val range = MutableStateFlow(1)
    val hearings = range.flatMapLatest { r ->
        val from = LocalDate.now().toMillis()
        val to = when (r) { 0 -> LocalDate.now().plusDays(1).toMillis(); 1 -> LocalDate.now().plusDays(8).toMillis(); else -> Long.MAX_VALUE }
        repo.hearings(from, to)
    }.state(viewModelScope, emptyList())
}

class CasesViewModel(private val repo: CaseRepository) : ViewModel() {
    val query = MutableStateFlow("")
    val typeFilter = MutableStateFlow<String?>(null)
    val cases = combine(repo.allCases, query, typeFilter) { list, q, t ->
        list.filter { c ->
            (t == null || c.caseType == t) &&
                (q.isBlank() || listOf(c.caseNumber, c.clientName, c.opponentName, c.court).any { it.contains(q.trim(), true) })
        }
    }.state(viewModelScope, emptyList())

    fun save(c: CaseEntity, onDone: (Long) -> Unit) = viewModelScope.launch { onDone(repo.saveCase(c)) }
    suspend fun load(id: Long) = repo.getCase(id)
}

class CaseDetailViewModel(private val repo: CaseRepository, val caseId: Long) : ViewModel() {
    val case = repo.case(caseId).state(viewModelScope, null)
    val sessions = repo.sessions(caseId).state(viewModelScope, emptyList())
    val payments = repo.payments(caseId).state(viewModelScope, emptyList())
    val documents = repo.documents(caseId).state(viewModelScope, emptyList())

    fun deleteCase(c: CaseEntity, onDone: () -> Unit) = viewModelScope.launch { repo.deleteCase(c); onDone() }
    fun saveSession(s: SessionEntity) = viewModelScope.launch { repo.saveSession(s) }
    fun deleteSession(s: SessionEntity) = viewModelScope.launch { repo.deleteSession(s) }
    fun addPayment(p: PaymentEntity) = viewModelScope.launch { repo.addPayment(p) }
    fun deletePayment(p: PaymentEntity) = viewModelScope.launch { repo.deletePayment(p) }
    fun updateFee(c: CaseEntity, fee: Double) = viewModelScope.launch { repo.saveCase(c.copy(agreedFee = fee)) }
    fun addDocument(d: DocumentEntity) = viewModelScope.launch { repo.addDocument(d) }
    fun deleteDocument(d: DocumentEntity) = viewModelScope.launch { repo.deleteDocument(d) }
}

class LedgerViewModel(repo: CaseRepository) : ViewModel() {
    val rows = repo.ledger.state(viewModelScope, emptyList())
}

class DeadlineViewModel(private val repo: CaseRepository) : ViewModel() {
    val cases = repo.allCases.state(viewModelScope, emptyList())
    fun saveToCase(id: Long, date: LocalDate, label: String) = viewModelScope.launch { repo.setDeadline(id, date.toMillis(), label) }
}
