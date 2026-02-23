// Life cycle awareness holder dla mojego UI. Przechowuje obiekt SnapshotStateList<Place> o nazwie places
// funkcja loadAll() pobiera dane z repozytorium i udostępnia je interfejsowi usera
package com.example.test3.data

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.launch
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.snapshots.SnapshotStateList

/**
 * ViewModel lives across recompositions and is lifecycle-aware.
 * We’ll pull data once and expose it to the UI as a state list.
 */
class PlacesViewModel(app: Application) : AndroidViewModel(app) {
    private val repo = PlacesRepository(WarsawDb.get(app))

    // Public state the UI can read
    val places: SnapshotStateList<Place> = mutableStateListOf()

    /** Load all places once (good enough to test seeding). */
    fun loadAll() = viewModelScope.launch {
        val data = repo.listAllCore()
        places.clear()
        places.addAll(data)
    }
}
