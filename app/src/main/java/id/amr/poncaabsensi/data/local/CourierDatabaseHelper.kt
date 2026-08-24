package id.amr.poncaabsensi.data.local

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import id.amr.poncaabsensi.data.dto.DeviationBatchItem
import id.amr.poncaabsensi.data.dto.LocationBatchItem

data class BufferedLocationRecord(
    val id: Long,
    val assignmentId: Int?,
    val latitude: Double,
    val longitude: Double,
    val speed: Float?,
    val recordedAt: String
)

data class BufferedDeviationRecord(
    val id: Long,
    val assignmentId: Int?,
    val latitude: Double,
    val longitude: Double,
    val distance: Double,
    val recordedAt: String
)

data class BufferedVisitRecord(
    val id: Long,
    val assignmentId: Int,
    val routeStopId: Int,
    val checkinTime: String,
    val notes: String?
)

class CourierDatabaseHelper(context: Context) : SQLiteOpenHelper(
    context,
    DATABASE_NAME,
    null,
    DATABASE_VERSION
) {
    companion object {
        private const val DATABASE_NAME = "ponca_courier_buffer.db"
        private const val DATABASE_VERSION = 1

        private const val TABLE_LOCATIONS = "buffered_locations"
        private const val TABLE_DEVIATIONS = "buffered_deviations"
        private const val TABLE_VISITS = "buffered_visits"
        private const val TABLE_CACHE = "cached_assignment"
    }

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE $TABLE_LOCATIONS (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                assignment_id INTEGER,
                latitude REAL NOT NULL,
                longitude REAL NOT NULL,
                speed REAL,
                recorded_at TEXT NOT NULL,
                is_synced INTEGER DEFAULT 0
            )
            """.trimIndent()
        )

        db.execSQL(
            """
            CREATE TABLE $TABLE_DEVIATIONS (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                assignment_id INTEGER,
                latitude REAL NOT NULL,
                longitude REAL NOT NULL,
                distance REAL NOT NULL,
                recorded_at TEXT NOT NULL,
                is_synced INTEGER DEFAULT 0
            )
            """.trimIndent()
        )

        db.execSQL(
            """
            CREATE TABLE $TABLE_VISITS (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                assignment_id INTEGER NOT NULL,
                route_stop_id INTEGER NOT NULL,
                checkin_time TEXT NOT NULL,
                notes TEXT,
                is_synced INTEGER DEFAULT 0
            )
            """.trimIndent()
        )

        db.execSQL(
            """
            CREATE TABLE $TABLE_CACHE (
                id INTEGER PRIMARY KEY,
                json_data TEXT NOT NULL,
                updated_at TEXT NOT NULL
            )
            """.trimIndent()
        )
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        db.execSQL("DROP TABLE IF EXISTS $TABLE_LOCATIONS")
        db.execSQL("DROP TABLE IF EXISTS $TABLE_DEVIATIONS")
        db.execSQL("DROP TABLE IF EXISTS $TABLE_VISITS")
        db.execSQL("DROP TABLE IF EXISTS $TABLE_CACHE")
        onCreate(db)
    }

    // ==========================================
    // LOCATIONS
    // ==========================================

    @Synchronized
    fun insertLocation(assignmentId: Int?, lat: Double, lng: Double, speed: Float?, recordedAt: String): Long {
        val db = writableDatabase
        val values = ContentValues().apply {
            put("assignment_id", assignmentId)
            put("latitude", lat)
            put("longitude", lng)
            put("speed", speed)
            put("recorded_at", recordedAt)
            put("is_synced", 0)
        }
        return db.insert(TABLE_LOCATIONS, null, values)
    }

    @Synchronized
    fun getUnsyncedLocations(limit: Int = 100): List<BufferedLocationRecord> {
        val result = mutableListOf<BufferedLocationRecord>()
        val db = readableDatabase
        val cursor = db.query(
            TABLE_LOCATIONS,
            null,
            "is_synced = 0",
            null,
            null,
            null,
            "id ASC",
            limit.toString()
        )
        cursor.use {
            val colId = it.getColumnIndexOrThrow("id")
            val colAssId = it.getColumnIndexOrThrow("assignment_id")
            val colLat = it.getColumnIndexOrThrow("latitude")
            val colLng = it.getColumnIndexOrThrow("longitude")
            val colSpeed = it.getColumnIndexOrThrow("speed")
            val colRec = it.getColumnIndexOrThrow("recorded_at")

            while (it.moveToNext()) {
                val assignmentId = if (it.isNull(colAssId)) null else it.getInt(colAssId)
                val speed = if (it.isNull(colSpeed)) null else it.getFloat(colSpeed)
                result.add(
                    BufferedLocationRecord(
                        id = it.getLong(colId),
                        assignmentId = assignmentId,
                        latitude = it.getDouble(colLat),
                        longitude = it.getDouble(colLng),
                        speed = speed,
                        recordedAt = it.getString(colRec)
                    )
                )
            }
        }
        return result
    }

    @Synchronized
    fun markLocationsSynced(ids: List<Long>) {
        if (ids.isEmpty()) return
        val db = writableDatabase
        val idList = ids.joinToString(",")
        db.execSQL("UPDATE $TABLE_LOCATIONS SET is_synced = 1 WHERE id IN ($idList)")
    }

    // ==========================================
    // DEVIATIONS
    // ==========================================

    @Synchronized
    fun insertDeviation(assignmentId: Int?, lat: Double, lng: Double, distance: Double, recordedAt: String): Long {
        val db = writableDatabase
        val values = ContentValues().apply {
            put("assignment_id", assignmentId)
            put("latitude", lat)
            put("longitude", lng)
            put("distance", distance)
            put("recorded_at", recordedAt)
            put("is_synced", 0)
        }
        return db.insert(TABLE_DEVIATIONS, null, values)
    }

    @Synchronized
    fun getUnsyncedDeviations(limit: Int = 50): List<BufferedDeviationRecord> {
        val result = mutableListOf<BufferedDeviationRecord>()
        val db = readableDatabase
        val cursor = db.query(
            TABLE_DEVIATIONS,
            null,
            "is_synced = 0",
            null,
            null,
            null,
            "id ASC",
            limit.toString()
        )
        cursor.use {
            val colId = it.getColumnIndexOrThrow("id")
            val colAssId = it.getColumnIndexOrThrow("assignment_id")
            val colLat = it.getColumnIndexOrThrow("latitude")
            val colLng = it.getColumnIndexOrThrow("longitude")
            val colDist = it.getColumnIndexOrThrow("distance")
            val colRec = it.getColumnIndexOrThrow("recorded_at")

            while (it.moveToNext()) {
                val assignmentId = if (it.isNull(colAssId)) null else it.getInt(colAssId)
                result.add(
                    BufferedDeviationRecord(
                        id = it.getLong(colId),
                        assignmentId = assignmentId,
                        latitude = it.getDouble(colLat),
                        longitude = it.getDouble(colLng),
                        distance = it.getDouble(colDist),
                        recordedAt = it.getString(colRec)
                    )
                )
            }
        }
        return result
    }

    @Synchronized
    fun markDeviationsSynced(ids: List<Long>) {
        if (ids.isEmpty()) return
        val db = writableDatabase
        val idList = ids.joinToString(",")
        db.execSQL("UPDATE $TABLE_DEVIATIONS SET is_synced = 1 WHERE id IN ($idList)")
    }

    // ==========================================
    // STORE VISITS
    // ==========================================

    @Synchronized
    fun insertVisit(assignmentId: Int, stopId: Int, checkinTime: String, notes: String?): Long {
        val db = writableDatabase
        val values = ContentValues().apply {
            put("assignment_id", assignmentId)
            put("route_stop_id", stopId)
            put("checkin_time", checkinTime)
            put("notes", notes)
            put("is_synced", 0)
        }
        return db.insert(TABLE_VISITS, null, values)
    }

    @Synchronized
    fun getUnsyncedVisits(): List<BufferedVisitRecord> {
        val result = mutableListOf<BufferedVisitRecord>()
        val db = readableDatabase
        val cursor = db.query(
            TABLE_VISITS,
            null,
            "is_synced = 0",
            null,
            null,
            null,
            "id ASC",
            null
        )
        cursor.use {
            val colId = it.getColumnIndexOrThrow("id")
            val colAssId = it.getColumnIndexOrThrow("assignment_id")
            val colStopId = it.getColumnIndexOrThrow("route_stop_id")
            val colTime = it.getColumnIndexOrThrow("checkin_time")
            val colNotes = it.getColumnIndexOrThrow("notes")

            while (it.moveToNext()) {
                result.add(
                    BufferedVisitRecord(
                        id = it.getLong(colId),
                        assignmentId = it.getInt(colAssId),
                        routeStopId = it.getInt(colStopId),
                        checkinTime = it.getString(colTime),
                        notes = if (it.isNull(colNotes)) null else it.getString(colNotes)
                    )
                )
            }
        }
        return result
    }

    @Synchronized
    fun markVisitsSynced(ids: List<Long>) {
        if (ids.isEmpty()) return
        val db = writableDatabase
        val idList = ids.joinToString(",")
        db.execSQL("UPDATE $TABLE_VISITS SET is_synced = 1 WHERE id IN ($idList)")
    }

    // ==========================================
    // CACHE & STATS
    // ==========================================

    @Synchronized
    fun saveCachedAssignment(json: String) {
        val db = writableDatabase
        val values = ContentValues().apply {
            put("id", 1)
            put("json_data", json)
            put("updated_at", System.currentTimeMillis().toString())
        }
        db.insertWithOnConflict(TABLE_CACHE, null, values, SQLiteDatabase.CONFLICT_REPLACE)
    }

    @Synchronized
    fun getCachedAssignment(): String? {
        val db = readableDatabase
        val cursor = db.query(
            TABLE_CACHE,
            arrayOf("json_data"),
            "id = 1",
            null,
            null,
            null,
            null
        )
        cursor.use {
            if (it.moveToFirst()) {
                return it.getString(0)
            }
        }
        return null
    }

    @Synchronized
    fun getPendingCount(): Int {
        val db = readableDatabase
        var count = 0
        val cursor1 = db.rawQuery("SELECT COUNT(*) FROM $TABLE_LOCATIONS WHERE is_synced = 0", null)
        cursor1.use { if (it.moveToFirst()) count += it.getInt(0) }

        val cursor2 = db.rawQuery("SELECT COUNT(*) FROM $TABLE_DEVIATIONS WHERE is_synced = 0", null)
        cursor2.use { if (it.moveToFirst()) count += it.getInt(0) }

        val cursor3 = db.rawQuery("SELECT COUNT(*) FROM $TABLE_VISITS WHERE is_synced = 0", null)
        cursor3.use { if (it.moveToFirst()) count += it.getInt(0) }

        return count
    }
}
