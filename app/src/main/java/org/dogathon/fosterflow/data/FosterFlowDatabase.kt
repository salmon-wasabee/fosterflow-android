package org.dogathon.fosterflow.data

import android.content.ContentValues
import android.content.Context
import android.database.Cursor
import android.database.sqlite.SQLiteConstraintException
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import org.dogathon.fosterflow.domain.Account
import org.dogathon.fosterflow.domain.AppSnapshot
import org.dogathon.fosterflow.domain.FosterHome
import org.dogathon.fosterflow.domain.HomeStatus
import org.dogathon.fosterflow.domain.MatchEngine
import org.dogathon.fosterflow.domain.MedicalLevel
import org.dogathon.fosterflow.domain.NewPetRequest
import org.dogathon.fosterflow.domain.Pet
import org.dogathon.fosterflow.domain.PetSize
import org.dogathon.fosterflow.domain.PetStatus
import org.dogathon.fosterflow.domain.Placement
import org.dogathon.fosterflow.domain.PlacementStatus
import org.dogathon.fosterflow.domain.SignUpRequest
import org.dogathon.fosterflow.domain.UserRole
import java.util.UUID

class FosterFlowDatabase(context: Context) : SQLiteOpenHelper(
    context,
    DATABASE_NAME,
    null,
    DATABASE_VERSION,
) {
    override fun onConfigure(db: SQLiteDatabase) {
        super.onConfigure(db)
        db.setForeignKeyConstraintsEnabled(true)
    }

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE accounts (
                id TEXT PRIMARY KEY,
                name TEXT NOT NULL,
                email TEXT NOT NULL UNIQUE COLLATE NOCASE,
                password_hash TEXT NOT NULL,
                password_salt TEXT NOT NULL,
                role TEXT NOT NULL,
                created_at INTEGER NOT NULL
            )
            """.trimIndent(),
        )
        db.execSQL(
            """
            CREATE TABLE foster_homes (
                id TEXT PRIMARY KEY,
                owner_account_id TEXT UNIQUE REFERENCES accounts(id) ON DELETE SET NULL,
                display_name TEXT NOT NULL,
                city TEXT NOT NULL,
                postal_code TEXT NOT NULL,
                latitude REAL NOT NULL,
                longitude REAL NOT NULL,
                max_pets INTEGER NOT NULL,
                accepts_small INTEGER NOT NULL,
                accepts_medium INTEGER NOT NULL,
                accepts_large INTEGER NOT NULL,
                accepts_medical INTEGER NOT NULL,
                has_dogs INTEGER NOT NULL,
                has_cats INTEGER NOT NULL,
                has_children INTEGER NOT NULL,
                has_transport INTEGER NOT NULL,
                status TEXT NOT NULL,
                notes TEXT NOT NULL
            )
            """.trimIndent(),
        )
        db.execSQL(
            """
            CREATE TABLE pets (
                id TEXT PRIMARY KEY,
                name TEXT NOT NULL,
                breed TEXT NOT NULL,
                age_months INTEGER NOT NULL,
                size TEXT NOT NULL,
                medical_level TEXT NOT NULL,
                dog_friendly INTEGER NOT NULL,
                cat_friendly INTEGER NOT NULL,
                child_friendly INTEGER NOT NULL,
                shelter_latitude REAL NOT NULL,
                shelter_longitude REAL NOT NULL,
                status TEXT NOT NULL,
                urgent INTEGER NOT NULL,
                notes TEXT NOT NULL
            )
            """.trimIndent(),
        )
        db.execSQL(
            """
            CREATE TABLE placements (
                id TEXT PRIMARY KEY,
                pet_id TEXT NOT NULL REFERENCES pets(id),
                foster_home_id TEXT NOT NULL REFERENCES foster_homes(id),
                started_at INTEGER NOT NULL,
                status TEXT NOT NULL
            )
            """.trimIndent(),
        )
        db.execSQL(
            "CREATE UNIQUE INDEX one_active_placement_per_pet " +
                "ON placements(pet_id) WHERE status = 'ACTIVE'",
        )
        seedDemoData(db)
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit

    fun authenticate(email: String, password: String): Account? {
        readableDatabase.query(
            "accounts",
            null,
            "email = ?",
            arrayOf(email.trim().lowercase()),
            null,
            null,
            null,
            "1",
        ).use { cursor ->
            if (!cursor.moveToFirst()) return null
            val valid = PasswordHasher.verify(
                password,
                cursor.string("password_hash"),
                cursor.string("password_salt"),
            )
            return if (valid) cursor.toAccount() else null
        }
    }

    fun accountById(id: String): Account? {
        readableDatabase.query("accounts", null, "id = ?", arrayOf(id), null, null, null, "1").use {
            return if (it.moveToFirst()) it.toAccount() else null
        }
    }

    fun createAccount(request: SignUpRequest): Account {
        val db = writableDatabase
        val accountId = UUID.randomUUID().toString()
        val normalizedEmail = request.email.trim().lowercase()
        val (hash, salt) = PasswordHasher.create(request.password)
        val account = Account(accountId, request.name.trim(), normalizedEmail, request.role)

        try {
            db.beginTransaction()
            db.insertOrThrow("accounts", null, ContentValues().apply {
                put("id", accountId)
                put("name", account.name)
                put("email", normalizedEmail)
                put("password_hash", hash)
                put("password_salt", salt)
                put("role", request.role.name)
                put("created_at", System.currentTimeMillis())
            })
            if (request.role == UserRole.FOSTER) {
                val (latitude, longitude) = coordinatesFor(request.city)
                insertHome(
                    db = db,
                    home = FosterHome(
                        id = UUID.randomUUID().toString(),
                        ownerAccountId = accountId,
                        displayName = "New ${request.city} foster home",
                        city = request.city,
                        postalCode = request.postalCode.trim(),
                        latitude = latitude,
                        longitude = longitude,
                        maxPets = request.maxPets.coerceIn(1, 5),
                        acceptsSmall = request.acceptsSmall,
                        acceptsMedium = request.acceptsMedium,
                        acceptsLarge = request.acceptsLarge,
                        acceptsMedicalNeeds = request.acceptsMedicalNeeds,
                        hasResidentDogs = request.hasResidentDogs,
                        hasResidentCats = request.hasResidentCats,
                        hasChildren = request.hasChildren,
                        hasTransport = request.hasTransport,
                        status = HomeStatus.AVAILABLE,
                        notes = "Newly registered through FosterFlow",
                    ),
                )
            }
            db.setTransactionSuccessful()
            return account
        } catch (_: SQLiteConstraintException) {
            throw IllegalArgumentException("An account with that email already exists.")
        } finally {
            if (db.inTransaction()) db.endTransaction()
        }
    }

    fun snapshot(): AppSnapshot {
        val db = readableDatabase
        db.beginTransaction()
        try {
            val snapshot = AppSnapshot(
                fosterHomes = fosterHomes(),
                pets = pets(),
                placements = placements(),
            )
            db.setTransactionSuccessful()
            return snapshot
        } finally {
            db.endTransaction()
        }
    }

    fun addPet(request: NewPetRequest): String {
        val id = UUID.randomUUID().toString()
        writableDatabase.insertOrThrow("pets", null, petValues(
            Pet(
                id = id,
                name = request.name.trim(),
                breed = request.breed.trim(),
                ageMonths = request.ageMonths.coerceAtLeast(0),
                size = request.size,
                medicalLevel = request.medicalLevel,
                dogFriendly = request.dogFriendly,
                catFriendly = request.catFriendly,
                childFriendly = request.childFriendly,
                shelterLatitude = 37.7989,
                shelterLongitude = -122.4662,
                status = PetStatus.NEEDS_FOSTER,
                urgent = request.urgent,
                notes = request.notes.trim(),
            ),
        ))
        return id
    }

    fun createPlacement(petId: String, homeId: String) {
        val db = writableDatabase
        db.beginTransaction()
        try {
            val pet = petById(db, petId)
                ?: throw IllegalStateException("Pet no longer exists.")
            if (pet.status != PetStatus.NEEDS_FOSTER) {
                throw IllegalStateException("This pet already has a foster placement.")
            }
            val home = homeById(db, homeId)
                ?: throw IllegalStateException("Foster home no longer exists.")
            val activeCount = db.rawQuery(
                "SELECT COUNT(*) FROM placements WHERE foster_home_id = ? AND status = 'ACTIVE'",
                arrayOf(homeId),
            ).use { cursor -> cursor.moveToFirst(); cursor.getInt(0) }
            MatchEngine.incompatibilityReason(pet, home, activeCount)?.let { reason ->
                throw IllegalStateException(reason)
            }

            db.insertOrThrow("placements", null, ContentValues().apply {
                put("id", UUID.randomUUID().toString())
                put("pet_id", petId)
                put("foster_home_id", homeId)
                put("started_at", System.currentTimeMillis())
                put("status", PlacementStatus.ACTIVE.name)
            })
            db.update(
                "pets",
                ContentValues().apply { put("status", PetStatus.PLACED.name) },
                "id = ?",
                arrayOf(petId),
            )
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
    }

    fun completePlacement(placementId: String) {
        val db = writableDatabase
        db.beginTransaction()
        try {
            val petId = scalarString(
                db,
                "SELECT pet_id FROM placements WHERE id = ? AND status = 'ACTIVE'",
                placementId,
            ) ?: throw IllegalStateException("Placement is already complete.")
            db.update(
                "placements",
                ContentValues().apply { put("status", PlacementStatus.COMPLETED.name) },
                "id = ?",
                arrayOf(placementId),
            )
            db.update(
                "pets",
                ContentValues().apply { put("status", PetStatus.NEEDS_FOSTER.name) },
                "id = ?",
                arrayOf(petId),
            )
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
    }

    fun toggleHomeAvailability(homeId: String) {
        val current = scalarString(
            readableDatabase,
            "SELECT status FROM foster_homes WHERE id = ?",
            homeId,
        ) ?: return
        val next = if (current == HomeStatus.AVAILABLE.name) HomeStatus.PAUSED else HomeStatus.AVAILABLE
        writableDatabase.update(
            "foster_homes",
            ContentValues().apply { put("status", next.name) },
            "id = ?",
            arrayOf(homeId),
        )
    }

    fun homeOwnerAccountId(homeId: String): String? = scalarString(
        readableDatabase,
        "SELECT owner_account_id FROM foster_homes WHERE id = ?",
        homeId,
    )

    fun resetDemoData() {
        val db = writableDatabase
        db.beginTransaction()
        try {
            db.delete("placements", null, null)
            db.delete("foster_homes", null, null)
            db.delete("pets", null, null)
            db.delete("accounts", "id != ?", arrayOf(DEMO_ACCOUNT_ID))
            seedOperationalData(db)
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
    }

    private fun fosterHomes(): List<FosterHome> = readableDatabase.query(
        "foster_homes",
        null,
        null,
        null,
        null,
        null,
        "display_name COLLATE NOCASE",
    ).use { cursor -> buildList { while (cursor.moveToNext()) add(cursor.toFosterHome()) } }

    private fun pets(): List<Pet> = readableDatabase.query(
        "pets",
        null,
        null,
        null,
        null,
        null,
        "urgent DESC, name COLLATE NOCASE",
    ).use { cursor -> buildList { while (cursor.moveToNext()) add(cursor.toPet()) } }

    private fun placements(): List<Placement> = readableDatabase.query(
        "placements",
        null,
        null,
        null,
        null,
        null,
        "started_at DESC",
    ).use { cursor -> buildList { while (cursor.moveToNext()) add(cursor.toPlacement()) } }

    private fun seedDemoData(db: SQLiteDatabase) {
        val demoId = DEMO_ACCOUNT_ID
        val (hash, salt) = PasswordHasher.create("demo1234")
        db.insert("accounts", null, ContentValues().apply {
            put("id", demoId)
            put("name", "Demo Coordinator")
            put("email", "demo@fosterflow.org")
            put("password_hash", hash)
            put("password_salt", salt)
            put("role", UserRole.COORDINATOR.name)
            put("created_at", System.currentTimeMillis())
        })

        seedOperationalData(db)
    }

    private fun seedOperationalData(db: SQLiteDatabase) {
        listOf(
            FosterHome("home-sunset", null, "Sunset Family", "San Francisco", "94122", 37.758, -122.487, 2, true, true, false, false, false, true, true, true, HomeStatus.AVAILABLE, "Calm home with a fenced yard"),
            FosterHome("home-oakland", null, "Oakland Care Crew", "Oakland", "94610", 37.812, -122.248, 3, true, true, true, true, true, false, false, true, HomeStatus.AVAILABLE, "Experienced with medication and recovery"),
            FosterHome("home-daly", null, "Daly City Quiet Home", "Daly City", "94015", 37.687, -122.470, 1, true, true, false, false, false, false, false, true, HomeStatus.AVAILABLE, "Quiet apartment, best for small or medium dogs"),
            FosterHome("home-berkeley", null, "Berkeley Dog Haven", "Berkeley", "94703", 37.869, -122.274, 2, false, true, true, false, true, false, false, true, HomeStatus.AVAILABLE, "Resident social dog; weekend transport available"),
            FosterHome("home-mission", null, "Mission Pet Loft", "San Francisco", "94110", 37.755, -122.420, 1, true, true, false, true, false, false, false, false, HomeStatus.PAUSED, "Temporarily away until next week"),
        ).forEach { insertHome(db, it) }

        listOf(
            Pet("pet-milo", "Milo", "Terrier mix", 22, PetSize.MEDIUM, MedicalLevel.NONE, true, true, true, 37.799, -122.466, PetStatus.NEEDS_FOSTER, true, "Gentle, playful, and ready today"),
            Pet("pet-luna", "Luna", "German Shepherd", 48, PetSize.LARGE, MedicalLevel.SPECIAL, true, false, true, 37.799, -122.466, PetStatus.NEEDS_FOSTER, true, "Needs daily medication and a confident foster"),
            Pet("pet-pepper", "Pepper", "Chihuahua mix", 72, PetSize.SMALL, MedicalLevel.ROUTINE, true, false, false, 37.799, -122.466, PetStatus.NEEDS_FOSTER, false, "Prefers a quiet, adult-only home"),
            Pet("pet-teddy", "Teddy", "Labrador mix", 14, PetSize.LARGE, MedicalLevel.NONE, true, true, false, 37.799, -122.466, PetStatus.NEEDS_FOSTER, false, "Energetic adolescent; no young children"),
            Pet("pet-daisy", "Daisy", "Beagle mix", 36, PetSize.MEDIUM, MedicalLevel.NONE, true, true, true, 37.799, -122.466, PetStatus.NEEDS_FOSTER, false, "Easygoing and house trained"),
        ).forEach { db.insert("pets", null, petValues(it)) }
    }

    private fun petById(db: SQLiteDatabase, id: String): Pet? = db.query(
        "pets",
        null,
        "id = ?",
        arrayOf(id),
        null,
        null,
        null,
        "1",
    ).use { cursor -> if (cursor.moveToFirst()) cursor.toPet() else null }

    private fun homeById(db: SQLiteDatabase, id: String): FosterHome? = db.query(
        "foster_homes",
        null,
        "id = ?",
        arrayOf(id),
        null,
        null,
        null,
        "1",
    ).use { cursor -> if (cursor.moveToFirst()) cursor.toFosterHome() else null }

    private fun insertHome(db: SQLiteDatabase, home: FosterHome) {
        db.insertOrThrow("foster_homes", null, ContentValues().apply {
            put("id", home.id)
            put("owner_account_id", home.ownerAccountId)
            put("display_name", home.displayName)
            put("city", home.city)
            put("postal_code", home.postalCode)
            put("latitude", home.latitude)
            put("longitude", home.longitude)
            put("max_pets", home.maxPets)
            put("accepts_small", home.acceptsSmall.asInt())
            put("accepts_medium", home.acceptsMedium.asInt())
            put("accepts_large", home.acceptsLarge.asInt())
            put("accepts_medical", home.acceptsMedicalNeeds.asInt())
            put("has_dogs", home.hasResidentDogs.asInt())
            put("has_cats", home.hasResidentCats.asInt())
            put("has_children", home.hasChildren.asInt())
            put("has_transport", home.hasTransport.asInt())
            put("status", home.status.name)
            put("notes", home.notes)
        })
    }

    private fun petValues(pet: Pet) = ContentValues().apply {
        put("id", pet.id)
        put("name", pet.name)
        put("breed", pet.breed)
        put("age_months", pet.ageMonths)
        put("size", pet.size.name)
        put("medical_level", pet.medicalLevel.name)
        put("dog_friendly", pet.dogFriendly.asInt())
        put("cat_friendly", pet.catFriendly.asInt())
        put("child_friendly", pet.childFriendly.asInt())
        put("shelter_latitude", pet.shelterLatitude)
        put("shelter_longitude", pet.shelterLongitude)
        put("status", pet.status.name)
        put("urgent", pet.urgent.asInt())
        put("notes", pet.notes)
    }

    private fun Cursor.toAccount() = Account(
        id = string("id"),
        name = string("name"),
        email = string("email"),
        role = UserRole.valueOf(string("role")),
    )

    private fun Cursor.toFosterHome() = FosterHome(
        id = string("id"),
        ownerAccountId = nullableString("owner_account_id"),
        displayName = string("display_name"),
        city = string("city"),
        postalCode = string("postal_code"),
        latitude = double("latitude"),
        longitude = double("longitude"),
        maxPets = int("max_pets"),
        acceptsSmall = bool("accepts_small"),
        acceptsMedium = bool("accepts_medium"),
        acceptsLarge = bool("accepts_large"),
        acceptsMedicalNeeds = bool("accepts_medical"),
        hasResidentDogs = bool("has_dogs"),
        hasResidentCats = bool("has_cats"),
        hasChildren = bool("has_children"),
        hasTransport = bool("has_transport"),
        status = HomeStatus.valueOf(string("status")),
        notes = string("notes"),
    )

    private fun Cursor.toPet() = Pet(
        id = string("id"),
        name = string("name"),
        breed = string("breed"),
        ageMonths = int("age_months"),
        size = PetSize.valueOf(string("size")),
        medicalLevel = MedicalLevel.valueOf(string("medical_level")),
        dogFriendly = bool("dog_friendly"),
        catFriendly = bool("cat_friendly"),
        childFriendly = bool("child_friendly"),
        shelterLatitude = double("shelter_latitude"),
        shelterLongitude = double("shelter_longitude"),
        status = PetStatus.valueOf(string("status")),
        urgent = bool("urgent"),
        notes = string("notes"),
    )

    private fun Cursor.toPlacement() = Placement(
        id = string("id"),
        petId = string("pet_id"),
        fosterHomeId = string("foster_home_id"),
        startedAt = long("started_at"),
        status = PlacementStatus.valueOf(string("status")),
    )

    private fun scalarString(db: SQLiteDatabase, sql: String, arg: String): String? =
        db.rawQuery(sql, arrayOf(arg)).use { if (it.moveToFirst()) it.getString(0) else null }

    private fun coordinatesFor(city: String): Pair<Double, Double> = when (city.lowercase()) {
        "oakland" -> 37.804 to -122.271
        "berkeley" -> 37.872 to -122.273
        "daly city" -> 37.687 to -122.470
        "san jose" -> 37.338 to -121.886
        else -> 37.775 to -122.419
    }

    private fun Cursor.string(name: String) = getString(getColumnIndexOrThrow(name))
    private fun Cursor.nullableString(name: String): String? = getColumnIndexOrThrow(name).let {
        if (isNull(it)) null else getString(it)
    }
    private fun Cursor.int(name: String) = getInt(getColumnIndexOrThrow(name))
    private fun Cursor.long(name: String) = getLong(getColumnIndexOrThrow(name))
    private fun Cursor.double(name: String) = getDouble(getColumnIndexOrThrow(name))
    private fun Cursor.bool(name: String) = int(name) == 1
    private fun Boolean.asInt() = if (this) 1 else 0

    companion object {
        private const val DATABASE_NAME = "fosterflow.db"
        private const val DATABASE_VERSION = 1
        private const val DEMO_ACCOUNT_ID = "account-demo-coordinator"
    }
}
