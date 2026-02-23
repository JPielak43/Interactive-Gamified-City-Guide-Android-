/*
* Ten plik definiuje wszystkie „entities” danych (tabelki), które Room będzie przechowywać w lokalnej bazie
* Każdy @Entity = 1 tabela
* Każdy @PrimaryKey = unikalny identyfikator dla każdego wiersza
 */

package com.example.test3.data

import androidx.room.*

// -------------------- MAIN TABLE --------------------
/*
 * Table: places
 * Stores information about one interesting location in Warsaw.
 */
@Entity(tableName = "places")
data class Place(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,  // auto-generated ID
    val name: String,                                   // place name (e.g. "Pałac Kultury i Nauki")
    val lat: Double,                                    // latitude
    val lng: Double,                                    // longitude
    val shortDescription: String,                       // one-sentence summary
    val longDescription: String,                        // longer background text
    val imageUri: String?,                              // link or file path to image
    val rating: Float = 0f,                             // optional user/author rating
    val timeToVisitMin: Int = 30,                       // how long to stay (minutes)
    val ticketRequired: Boolean = false                 // whether a ticket is needed
)

// -------------------- CATEGORIES --------------------
/*
 * Table: categories
 * Each category represents a group type (e.g. "Museums", "Parks").
 */
@Entity(tableName = "categories")
data class Category(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String
)

/*
 * Table: place_category
 * Connects many-to-many relationship:
 *  - a place can have several categories
 *  - a category can contain several places
 */
@Entity(
    tableName = "place_category",
    primaryKeys = ["placeId", "categoryId"], // composite primary key (both columns combined)
    indices = [Index("categoryId")],
    foreignKeys = [
        // "ForeignKey" defines how tables are linked together
        ForeignKey(
            entity = Place::class, parentColumns = ["id"], childColumns = ["placeId"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = Category::class, parentColumns = ["id"], childColumns = ["categoryId"],
            onDelete = ForeignKey.CASCADE
        )
    ]
)
data class PlaceCategoryCrossRef(
    val placeId: Long,
    val categoryId: Long
)

// -------------------- TAGS (for THEMES) --------------------
/*
 * Table: tags
 * Each tag represents a theme, like "GreatPoles", "Romanticism", "JewishWarsaw".
 * Tags let you group places into logical routes.
 */
@Entity(tableName = "tags")
data class Tag(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val label: String                              // e.g. "GreatPoles"
)

/*
 * Table: place_tag
 * Another many-to-many connection.
 * A place can belong to many tags (themes),
 * and a tag can include many places.
 */
@Entity(
    tableName = "place_tag",
    primaryKeys = ["placeId", "tagId"],
    indices = [Index("tagId")],
    foreignKeys = [
        ForeignKey(
            entity = Place::class, parentColumns = ["id"], childColumns = ["placeId"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = Tag::class, parentColumns = ["id"], childColumns = ["tagId"],
            onDelete = ForeignKey.CASCADE
        )
    ]
)
data class PlaceTagCrossRef(
    val placeId: Long,
    val tagId: Long
)

// -------------------- FTS (Full-Text Search) --------------------
/*
 * Table: places_fts
 * "FTS" = Full-Text Search
 * It’s a special mirror of the "places" table optimized for text searching.
 * Room keeps it in sync with the main table automatically.
 */
@Fts4(contentEntity = Place::class)
@Entity(tableName = "places_fts")
data class PlaceFts(
    val name: String,
    val shortDescription: String,
    val longDescription: String
)

// -------------------- RELATION MODEL --------------------
/*
 * This is not a real table in the database.
 * It’s a data class used to easily fetch a place together with its
 * categories and tags (joins tables together automatically).
 */
data class PlaceWithMeta(
    @Embedded val place: Place,   // embeds all Place fields
    @Relation(
        parentColumn = "id",
        entityColumn = "id",
        associateBy = Junction(
            value = PlaceCategoryCrossRef::class,   // how to join
            parentColumn = "placeId",
            entityColumn = "categoryId"
        )
    )
    val categories: List<Category>,  // list of categories linked to this place

    @Relation(
        parentColumn = "id",
        entityColumn = "id",
        associateBy = Junction(
            value = PlaceTagCrossRef::class,
            parentColumn = "placeId",
            entityColumn = "tagId"
        )
    )
    val tags: List<Tag>              // list of tags linked to this place
)
