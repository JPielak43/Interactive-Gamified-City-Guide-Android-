package com.example.test3.data

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.SnapshotStateList
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.google.android.gms.maps.model.LatLng
import kotlinx.coroutines.launch

class MapViewModel(app: Application) : AndroidViewModel(app) {

    private val repo = PlacesRepository(WarsawDb.get(app)) // entry point for db queries, use app context to get the room database instance

    val routePlaces: SnapshotStateList<Place> = mutableStateListOf() // list of places that define the current route shown on the map,  snapshotstatelist observable by compose, so ui updates when list changes

    var userLocation: LatLng? by mutableStateOf(null) // current user location (real gps or simulated), stored as compose state so map ui can react to changes
        private set

    fun updateUserLocation(latLng: LatLng?) { // called by map activity location updates, push new location into compose state
        userLocation = latLng
    }

    fun loadByTag(tag: String, limit: Int = 50) { // predefined route loading places
        viewModelScope.launch {
            val list = repo.byTag(tag, limit)
            routePlaces.clear()
            routePlaces.addAll(list)
        }
    }

    fun loadByIds(ids: List<Long>) { // custom route loading places
        viewModelScope.launch {
            val all = repo.listAllCore()
            val byId = all.associateBy { it.id }
            val ordered = ids.mapNotNull { byId[it] }
            routePlaces.clear()
            routePlaces.addAll(ordered)
        }
    }
}
