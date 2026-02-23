// query layer, zapytania SQL w ramach Kotlina
/*
* get(id), listAll() - odczyty podstawowe
* byCategories(names) - filtrowanie według kategorii
* search(query) - FTS; użyj prefiksu „chopin*”
* closer(lat, lng) - Haversine w SQL
* topByTag(tag, limit), topByTagNear(tag, centerLat, centerLng, limit) - motywy
* Funkcje pomocnicze używane podczas seedowania - (insertPlaces, insertTags itp.)
 */
package com.example.test3.data

import androidx.room.*

// DAO = Data Access Object. Tu piszemy nasze query. Każda f-cja będzie jednym query w SQL. Wygenerujemy podczas Builda

@Dao
interface PlaceDao {

    // ---------- BASIC READS ----------

    /** Get one place by its ID. */
    @Query("SELECT * FROM places WHERE id = :id")
    suspend fun get(id: Long): Place

    /** List all places with their categories + tags. Useful for admin/debug. */
    @Transaction // ensures Room does the necessary joins atomically
    @Query("SELECT * FROM places ORDER BY name")
    suspend fun listAll(): List<PlaceWithMeta>

    // ---------- FILTERING BY CATEGORIES (many-to-many join) ----------

    /**
     * Get places that belong to any of the provided category names.
     * Example usage: byCategories(listOf("Museums", "Parks"))
     * Ordered by rating (desc) so "best" places float to the top.
     */
    @Transaction
    @Query("""
        SELECT p.* FROM places p
        JOIN place_category pc ON p.id = pc.placeId
        JOIN categories c ON c.id = pc.categoryId
        WHERE c.name IN (:categoryNames)
        GROUP BY p.id
        ORDER BY p.rating DESC, p.name ASC
    """)
    suspend fun byCategories(categoryNames: List<String>): List<PlaceWithMeta>

    // ---------- FULL-TEXT SEARCH (FTS) ----------

    /**
     * Text search over name + descriptions.
     * Pass something like "chopin*" for prefix search.
     */
    @Query("""
        SELECT p.* FROM places p
        JOIN places_fts f ON p.rowid = f.rowid
        WHERE places_fts MATCH :query
        LIMIT :limit
    """)
    suspend fun search(query: String, limit: Int = 50): List<Place>

    @Query("SELECT * FROM places ORDER BY name")
    suspend fun listAllCore(): List<Place>


    // ---------- NEAREST PLACES (by distance) ----------

    /**
     * Returns places ordered by distance from a point (lat, lng) in meters.
     * Uses the Haversine formula directly in SQL.
     */
    @Query("""
        SELECT * FROM places
        ORDER BY (
          6371000 * 2 * ASIN(
            sqrt(
              pow(sin(radians((:lat - lat) / 2)), 2) +
              cos(radians(:lat)) * cos(radians(lat)) *
              pow(sin(radians((:lng - lng) / 2)), 2)
            )
          )
        ) ASC
        LIMIT :limit
    """)
    suspend fun nearest(lat: Double, lng: Double, limit: Int = 50): List<Place>

    // ---------- THEMES VIA TAGS (for your 3 main buttons) ----------

    /**
     * Top N places for a tag (theme) ordered by rating.
     * Example tags: "GreatPoles", "Romanticism", "JewishWarsaw"
     */
    @Transaction
    @Query("""
        SELECT p.* FROM places p
        JOIN place_tag pt ON p.id = pt.placeId
        JOIN tags t ON pt.tagId = t.id
        WHERE t.label = :tag
        GROUP BY p.id
        ORDER BY p.rating DESC, p.name ASC
        LIMIT :limit
    """)
    suspend fun topByTag(tag: String, limit: Int): List<Place>

    /**
     * Same as above, but first sorts by closeness to a center point
     * (e.g., Pałac Kultury i Nauki) for a compact route.
     */
    @Query("""
        SELECT p.* FROM places p
        JOIN place_tag pt ON p.id = pt.placeId
        JOIN tags t ON pt.tagId = t.id
        WHERE t.label = :tag
        GROUP BY p.id
        ORDER BY (
          6371000 * 2 * ASIN(
            sqrt(
              pow(sin(radians((:centerLat - p.lat) / 2)), 2) +
              cos(radians(:centerLat)) * cos(radians(p.lat)) *
              pow(sin(radians((:centerLng - p.lng) / 2)), 2)
            )
          )
        ) ASC, p.rating DESC, p.name ASC
        LIMIT :limit
    """)
    suspend fun topByTagNear(
        tag: String,
        centerLat: Double,
        centerLng: Double,
        limit: Int
    ): List<Place>

    // ---------- INSERTS FOR SEEDING (we'll use these when loading JSON) ----------

    /** Insert many places at once. Returns generated IDs in the same order. */
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPlaces(places: List<Place>): List<Long>

    /** Insert many categories. */
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCategories(categories: List<Category>): List<Long>

    /** Connect places to categories (many-to-many). */
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPlaceCategory(refs: List<PlaceCategoryCrossRef>)

    /** Insert many tags (themes). */
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTags(tags: List<Tag>): List<Long>

    /** Connect places to tags (many-to-many). */
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPlaceTag(refs: List<PlaceTagCrossRef>)

    /** Insert the FTS mirror rows. */
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertFts(rows: List<PlaceFts>)
}
