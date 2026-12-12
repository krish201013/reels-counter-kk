package com.reelscounter.kk.ui

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.reelscounter.kk.data.DbProvider
import com.reelscounter.kk.data.ReelEvent
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate

class VM(app: Application) : AndroidViewModel(app) {
    private val dao = DbProvider.get(app).dao()
    private val prefs = app.getSharedPreferences("rc", 0)

    val today = MutableStateFlow(LocalDate.now().toEpochDay())

    @OptIn(ExperimentalCoroutinesApi::class)
    val events: StateFlow<List<ReelEvent>> = today.flatMapLatest { dao.since(it - 29) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val total: StateFlow<Int> = dao.total().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    var dark by mutableStateOf(prefs.getBoolean("dark", true)); private set
    var limit by mutableIntStateOf(prefs.getInt("limit", 100)); private set
    var loose by mutableStateOf(prefs.getBoolean("loose", false)); private set

    val installDay: Long = run {
        val saved = prefs.getLong("install", 0L)
        if (saved != 0L) saved else LocalDate.now().toEpochDay().also { prefs.edit().putLong("install", it).apply() }
    }

    init {
        viewModelScope.launch { while (true) { delay(30_000); today.value = LocalDate.now().toEpochDay() } }
    }

    fun changeDark(v: Boolean) { dark = v; prefs.edit().putBoolean("dark", v).apply() }
    fun changeLoose(v: Boolean) { loose = v; prefs.edit().putBoolean("loose", v).apply() }
    fun changeLimit(v: Int) { limit = v.coerceIn(10, 2000); prefs.edit().putInt("limit", limit).apply() }
    fun addOne() { viewModelScope.launch { dao.insert(ReelEvent(ts = System.currentTimeMillis(), day = today.value, app = "Manual", ms = 0L)) } }
    fun undoOne() { viewModelScope.launch { dao.undoOne(today.value) } }
    fun clearToday() { viewModelScope.launch { dao.clearDay(today.value) } }
    fun clearAll() { viewModelScope.launch { dao.clearAll() } }
}
