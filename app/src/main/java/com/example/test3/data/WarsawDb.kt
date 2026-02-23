/*
1. Rola: Rzeczywista klasa bazy danych „Room” + jednorazowe seedowanie JSON z zasobów
2. Co się dzieje:
* @Database wyświetla wszystkie entities
* get(context) zwraca pojedynczą instancję bazy danych (warsaw.db)
* Tylko przy pierwszym utworzeniu, .addCallback(seedFromJson(...)) odczytuje assets/seed/places.json, a następnie:
    - wstawia unikalne kategorie/tagi,
    - wstawia miejsca,
    - tworzy cross-referenche,
    - wstawia wiersze FTS
 */
package com.example.test3.data

import android.content.Context
import androidx.room.*
import androidx.sqlite.db.SupportSQLiteDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import org.json.JSONArray
import java.io.BufferedReader

@Database(
    entities = [
        Place::class,
        Category::class,
        PlaceCategoryCrossRef::class,
        Tag::class,
        PlaceTagCrossRef::class,
        PlaceFts::class
    ],
    version = 2,
    exportSchema = true
)
abstract class WarsawDb : RoomDatabase() {

    // Access point for all Place-related queries
    abstract fun placeDao(): PlaceDao

    companion object {
        @Volatile private var INSTANCE: WarsawDb? = null

        /**
         * Singleton: only one DB instance exists
         */
        fun get(context: Context): WarsawDb =
            INSTANCE ?: synchronized(this) {
                Room.databaseBuilder(context, WarsawDb::class.java, "warsaw.db")
                    .fallbackToDestructiveMigration() // room drops and recreates on version change
                    .addCallback(seedFromJson(context.applicationContext)) // load JSON on first run
                    .build()
                    .also { INSTANCE = it }
            }

        /**
         * Called automatically the first time the DB is created.
         * Reads /assets/seed/places.json and fills tables.
         */
        private fun seedFromJson(appContext: Context) = object : Callback() {
            override fun onCreate(db: SupportSQLiteDatabase) {
                super.onCreate(db)

                CoroutineScope(Dispatchers.IO).launch {
                    try {
                        val instance = get(appContext)
                        val dao = instance.placeDao()

                        // ---- Read the JSON file from assets ----
                        val jsonText = appContext.assets
                            .open("seed/places.json")
                            .bufferedReader()
                            .use(BufferedReader::readText)

                        val rootArray = JSONArray(jsonText)

                        // Prepare containers for inserts
                        val places = mutableListOf<Place>()
                        val categories = linkedMapOf<String, Long>()
                        val tags = linkedMapOf<String, Long>()
                        val placeCatRefs = mutableListOf<PlaceCategoryCrossRef>()
                        val placeTagRefs = mutableListOf<PlaceTagCrossRef>()
                        val ftsRows = mutableListOf<PlaceFts>()

                        // ---- 1. Collect unique categories and tags ----
                        for (i in 0 until rootArray.length()) {
                            val obj = rootArray.getJSONObject(i)
                            obj.optJSONArray("categories")?.let { arr ->
                                for (j in 0 until arr.length()) categories.putIfAbsent(arr.getString(j), 0L)
                            }
                            obj.optJSONArray("tags")?.let { arr ->
                                for (j in 0 until arr.length()) tags.putIfAbsent(arr.getString(j), 0L)
                            }
                        }

                        // ---- 2. Insert categories and tags ----
                        if (categories.isNotEmpty()) {
                            val ids = dao.insertCategories(categories.keys.map { Category(name = it) })
                            categories.keys.toList().forEachIndexed { i, k -> categories[k] = ids[i] }
                        }
                        if (tags.isNotEmpty()) {
                            val ids = dao.insertTags(tags.keys.map { Tag(label = it) })
                            tags.keys.toList().forEachIndexed { i, k -> tags[k] = ids[i] }
                        }

                        // ---- 3. Insert places and build FTS ----
                        for (i in 0 until rootArray.length()) {
                            val o = rootArray.getJSONObject(i)
                            val p = Place(
                                name = o.getString("name"),
                                lat = o.getDouble("lat"),
                                lng = o.getDouble("lng"),
                                shortDescription = o.optString("shortDescription", ""),
                                longDescription = o.optString("longDescription", ""),
                                imageUri = o.optString("imageUri", null),
                                rating = o.optDouble("rating", 0.0).toFloat(),
                                timeToVisitMin = o.optInt("timeToVisitMin", 30),
                                ticketRequired = o.optBoolean("ticketRequired", false)
                            )
                            places += p
                            ftsRows += PlaceFts(p.name, p.shortDescription, p.longDescription)
                        }

                        val placeIds = dao.insertPlaces(places)

                        // ---- 4. Build cross-refs ----
                        for (i in 0 until rootArray.length()) {
                            val o = rootArray.getJSONObject(i)
                            val pid = placeIds[i]
                            o.optJSONArray("categories")?.let { arr ->
                                for (j in 0 until arr.length()) {
                                    val cid = categories[arr.getString(j)] ?: continue
                                    placeCatRefs += PlaceCategoryCrossRef(pid, cid)
                                }
                            }
                            o.optJSONArray("tags")?.let { arr ->
                                for (j in 0 until arr.length()) {
                                    val tid = tags[arr.getString(j)] ?: continue
                                    placeTagRefs += PlaceTagCrossRef(pid, tid)
                                }
                            }
                        }

                        // ---- 5. Write cross-refs and FTS ----
                        dao.insertPlaceCategory(placeCatRefs)
                        dao.insertPlaceTag(placeTagRefs)
                        dao.insertFts(ftsRows)
                    } catch (t: Throwable) {
                        t.printStackTrace()
                    }
                }
            }
        }
    }
}
