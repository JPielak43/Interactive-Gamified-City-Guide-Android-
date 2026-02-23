// Rola: warstwa, z którą komunikuje się UI (dzięki czemu interfejs nie importuje bezpośrednio obiektów DAO)
package com.example.test3.data

class PlacesRepository(private val db: WarsawDb) {
    private val dao = db.placeDao()

    // test seeding all places
    suspend fun listAllPlaces(): List<PlaceWithMeta> = dao.listAll()

    // return only the core place rows (names/coords, whatever)
    // suspend fun listAllCore(): List<Place> = dao.search(query = "*", limit = 999) // FTS wildcard
    suspend fun listAllCore(): List<Place> = dao.listAllCore()

    // places for chosen tag
    suspend fun byTag(tag: String, limit: Int = 50): List<Place> =
        dao.topByTag(tag, limit)

}
