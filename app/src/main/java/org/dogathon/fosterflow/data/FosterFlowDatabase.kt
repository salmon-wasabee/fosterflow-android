package org.dogathon.fosterflow.data

import android.content.ContentValues
import android.content.Context
import android.database.Cursor
import android.database.sqlite.SQLiteConstraintException
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import org.dogathon.fosterflow.domain.Account
import org.dogathon.fosterflow.domain.AppSnapshot
import org.dogathon.fosterflow.domain.ContactPreference
import org.dogathon.fosterflow.domain.Conversation
import org.dogathon.fosterflow.domain.FosterHome
import org.dogathon.fosterflow.domain.HomeStatus
import org.dogathon.fosterflow.domain.MatchEngine
import org.dogathon.fosterflow.domain.MedicalLevel
import org.dogathon.fosterflow.domain.MedicalRecord
import org.dogathon.fosterflow.domain.MedicalRecordStatus
import org.dogathon.fosterflow.domain.Message
import org.dogathon.fosterflow.domain.NewPetRequest
import org.dogathon.fosterflow.domain.Pet
import org.dogathon.fosterflow.domain.PetSize
import org.dogathon.fosterflow.domain.PetStatus
import org.dogathon.fosterflow.domain.Placement
import org.dogathon.fosterflow.domain.PlacementStatus
import org.dogathon.fosterflow.domain.ProfileUpdateRequest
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
                notes TEXT NOT NULL,
                phone TEXT NOT NULL DEFAULT '',
                preferred_contact TEXT NOT NULL DEFAULT 'IN_APP',
                bio TEXT NOT NULL DEFAULT '',
                experience_years INTEGER NOT NULL DEFAULT 0,
                emergency_availability INTEGER NOT NULL DEFAULT 0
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
                notes TEXT NOT NULL,
                photo_resource_name TEXT NOT NULL DEFAULT ''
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
        createExtensionTables(db)
        seedDemoData(db)
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        if (oldVersion < 2) migrateToVersion2(db)
    }

    private fun migrateToVersion2(db: SQLiteDatabase) {
        db.execSQL("ALTER TABLE foster_homes ADD COLUMN phone TEXT NOT NULL DEFAULT ''")
        db.execSQL(
            "ALTER TABLE foster_homes ADD COLUMN preferred_contact TEXT NOT NULL DEFAULT 'IN_APP'",
        )
        db.execSQL("ALTER TABLE foster_homes ADD COLUMN bio TEXT NOT NULL DEFAULT ''")
        db.execSQL(
            "ALTER TABLE foster_homes ADD COLUMN experience_years INTEGER NOT NULL DEFAULT 0",
        )
        db.execSQL(
            "ALTER TABLE foster_homes ADD COLUMN emergency_availability INTEGER NOT NULL DEFAULT 0",
        )
        db.execSQL("ALTER TABLE pets ADD COLUMN photo_resource_name TEXT NOT NULL DEFAULT ''")
        createExtensionTables(db)
        ensureDemoFosterAccount(db)
        claimDemoFosterHomeIfAvailable(db)
        seedPetPhotos(db)
        seedExtensionData(db)
    }

    private fun createExtensionTables(db: SQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS medical_records (
                id TEXT PRIMARY KEY,
                pet_id TEXT NOT NULL REFERENCES pets(id) ON DELETE CASCADE,
                title TEXT NOT NULL,
                clinic TEXT NOT NULL,
                occurred_at INTEGER NOT NULL,
                summary TEXT NOT NULL,
                document_name TEXT NOT NULL,
                status TEXT NOT NULL
            )
            """.trimIndent(),
        )
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS conversations (
                id TEXT PRIMARY KEY,
                foster_home_id TEXT NOT NULL REFERENCES foster_homes(id) ON DELETE CASCADE,
                placement_id TEXT REFERENCES placements(id) ON DELETE SET NULL,
                pet_id TEXT REFERENCES pets(id) ON DELETE SET NULL,
                subject TEXT NOT NULL,
                updated_at INTEGER NOT NULL
            )
            """.trimIndent(),
        )
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS messages (
                id TEXT PRIMARY KEY,
                conversation_id TEXT NOT NULL REFERENCES conversations(id) ON DELETE CASCADE,
                sender_account_id TEXT NOT NULL REFERENCES accounts(id) ON DELETE CASCADE,
                body TEXT NOT NULL,
                sent_at INTEGER NOT NULL,
                is_read INTEGER NOT NULL
            )
            """.trimIndent(),
        )
        db.execSQL(
            "CREATE INDEX IF NOT EXISTS medical_records_by_pet " +
                "ON medical_records(pet_id, occurred_at DESC)",
        )
        db.execSQL(
            "CREATE INDEX IF NOT EXISTS conversations_by_home " +
                "ON conversations(foster_home_id, updated_at DESC)",
        )
        db.execSQL(
            "CREATE INDEX IF NOT EXISTS messages_by_conversation " +
                "ON messages(conversation_id, sent_at)",
        )
    }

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

    fun createPlacement(petId: String, homeId: String, coordinatorAccountId: String) {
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

            val placementId = UUID.randomUUID().toString()
            db.insertOrThrow("placements", null, ContentValues().apply {
                put("id", placementId)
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
            if (home.ownerAccountId != null) {
                val conversation = Conversation(
                    id = UUID.randomUUID().toString(),
                    fosterHomeId = homeId,
                    placementId = placementId,
                    petId = petId,
                    subject = "${pet.name} placement and care",
                    updatedAt = System.currentTimeMillis(),
                )
                db.insertOrThrow("conversations", null, conversationValues(conversation))
                db.insertOrThrow(
                    "messages",
                    null,
                    messageValues(
                        Message(
                            id = UUID.randomUUID().toString(),
                            conversationId = conversation.id,
                            senderAccountId = coordinatorAccountId,
                            body = "${pet.name}'s demo placement is confirmed. Use this private thread for care updates and questions.",
                            sentAt = conversation.updatedAt,
                            isRead = false,
                        ),
                    ),
                )
            }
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

    fun fosterHomeById(homeId: String): FosterHome? = homeById(readableDatabase, homeId)

    fun updateFosterProfile(homeId: String, request: ProfileUpdateRequest): FosterHome {
        val db = writableDatabase
        db.beginTransaction()
        try {
            val home = homeById(db, homeId)
                ?: throw IllegalArgumentException("Foster home no longer exists.")
            val activeCount = db.rawQuery(
                "SELECT COUNT(*) FROM placements WHERE foster_home_id = ? AND status = 'ACTIVE'",
                arrayOf(homeId),
            ).use { cursor -> cursor.moveToFirst(); cursor.getInt(0) }
            if (request.maxPets < activeCount) {
                throw IllegalStateException(
                    "Capacity cannot be lower than the home's $activeCount active placement(s).",
                )
            }
            val updatedHome = home.copy(
                displayName = request.displayName.trim(),
                phone = request.phone.trim(),
                preferredContact = request.preferredContact,
                bio = request.bio.trim(),
                experienceYears = request.experienceYears,
                emergencyAvailability = request.emergencyAvailability,
                maxPets = request.maxPets,
                acceptsSmall = request.acceptsSmall,
                acceptsMedium = request.acceptsMedium,
                acceptsLarge = request.acceptsLarge,
                acceptsMedicalNeeds = request.acceptsMedicalNeeds,
                hasResidentDogs = request.hasResidentDogs,
                hasResidentCats = request.hasResidentCats,
                hasChildren = request.hasChildren,
                hasTransport = request.hasTransport,
            )

            db.update(
                "foster_homes",
                ContentValues().apply {
                    put("display_name", updatedHome.displayName)
                    put("phone", updatedHome.phone)
                    put("preferred_contact", updatedHome.preferredContact.name)
                    put("bio", updatedHome.bio)
                    put("experience_years", updatedHome.experienceYears)
                    put("emergency_availability", updatedHome.emergencyAvailability.asInt())
                    put("max_pets", updatedHome.maxPets)
                    put("accepts_small", updatedHome.acceptsSmall.asInt())
                    put("accepts_medium", updatedHome.acceptsMedium.asInt())
                    put("accepts_large", updatedHome.acceptsLarge.asInt())
                    put("accepts_medical", updatedHome.acceptsMedicalNeeds.asInt())
                    put("has_dogs", updatedHome.hasResidentDogs.asInt())
                    put("has_cats", updatedHome.hasResidentCats.asInt())
                    put("has_children", updatedHome.hasChildren.asInt())
                    put("has_transport", updatedHome.hasTransport.asInt())
                },
                "id = ?",
                arrayOf(home.id),
            )
            recordActivePlacementConflicts(db, updatedHome)
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
        return fosterHomeById(homeId)
            ?: throw IllegalStateException("Foster profile update could not be loaded.")
    }

    private fun recordActivePlacementConflicts(db: SQLiteDatabase, home: FosterHome) {
        val senderAccountId = home.ownerAccountId ?: return
        val activePlacements = db.rawQuery(
            "SELECT id, pet_id FROM placements WHERE foster_home_id = ? AND status = 'ACTIVE'",
            arrayOf(home.id),
        ).use { cursor ->
            buildList {
                while (cursor.moveToNext()) add(cursor.getString(0) to cursor.getString(1))
            }
        }

        activePlacements.forEach { (placementId, petId) ->
            val pet = petById(db, petId) ?: return@forEach
            val reason = MatchEngine.careCompatibilityReason(pet, home) ?: return@forEach
            val conversationId = scalarString(
                db,
                "SELECT id FROM conversations WHERE placement_id = ? ORDER BY updated_at DESC LIMIT 1",
                placementId,
            ) ?: Conversation(
                id = UUID.randomUUID().toString(),
                fosterHomeId = home.id,
                placementId = placementId,
                petId = pet.id,
                subject = "${pet.name} placement and care",
                updatedAt = System.currentTimeMillis(),
            ).also { conversation ->
                db.insertOrThrow("conversations", null, conversationValues(conversation))
            }.id
            val alertBody = "A foster profile update may affect ${pet.name}'s current care: " +
                "$reason Please review this active placement with the shelter team."
            val alreadyReported = db.rawQuery(
                "SELECT 1 FROM messages WHERE conversation_id = ? AND sender_account_id = ? " +
                    "AND body = ? AND is_read = 0 LIMIT 1",
                arrayOf(conversationId, senderAccountId, alertBody),
            ).use { it.moveToFirst() }
            if (alreadyReported) return@forEach

            val sentAt = System.currentTimeMillis()
            db.insertOrThrow(
                "messages",
                null,
                messageValues(
                    Message(
                        id = UUID.randomUUID().toString(),
                        conversationId = conversationId,
                        senderAccountId = senderAccountId,
                        body = alertBody,
                        sentAt = sentAt,
                        isRead = false,
                    ),
                ),
            )
            db.update(
                "conversations",
                ContentValues().apply { put("updated_at", sentAt) },
                "id = ?",
                arrayOf(conversationId),
            )
        }
    }

    fun medicalRecords(petId: String): List<MedicalRecord> = readableDatabase.query(
        "medical_records",
        null,
        "pet_id = ?",
        arrayOf(petId),
        null,
        null,
        "occurred_at DESC, title COLLATE NOCASE",
    ).use { cursor -> buildList { while (cursor.moveToNext()) add(cursor.toMedicalRecord()) } }

    fun conversations(): List<Conversation> = queryConversations(null)

    fun conversationsForOwner(ownerAccountId: String): List<Conversation> =
        queryConversations(ownerAccountId)

    fun messages(conversationId: String): List<Message> = readableDatabase.query(
        "messages",
        null,
        "conversation_id = ?",
        arrayOf(conversationId),
        null,
        null,
        "sent_at, id",
    ).use { cursor -> buildList { while (cursor.moveToNext()) add(cursor.toMessage()) } }

    fun conversationHomeOwnerAccountId(conversationId: String): String? = readableDatabase.rawQuery(
        """
        SELECT h.owner_account_id
        FROM conversations c
        JOIN foster_homes h ON h.id = c.foster_home_id
        WHERE c.id = ?
        """.trimIndent(),
        arrayOf(conversationId),
    ).use { cursor ->
        if (!cursor.moveToFirst()) {
            throw IllegalArgumentException("Conversation no longer exists.")
        }
        if (cursor.isNull(0)) null else cursor.getString(0)
    }

    fun sendMessage(conversationId: String, senderAccountId: String, body: String): Message {
        val db = writableDatabase
        val message = Message(
            id = UUID.randomUUID().toString(),
            conversationId = conversationId,
            senderAccountId = senderAccountId,
            body = body.trim(),
            sentAt = System.currentTimeMillis(),
            isRead = false,
        )
        db.beginTransaction()
        try {
            db.insertOrThrow("messages", null, messageValues(message))
            db.update(
                "conversations",
                ContentValues().apply { put("updated_at", message.sentAt) },
                "id = ?",
                arrayOf(conversationId),
            )
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
        return message
    }

    fun markConversationRead(conversationId: String, readerAccountId: String) {
        writableDatabase.update(
            "messages",
            ContentValues().apply { put("is_read", 1) },
            "conversation_id = ? AND sender_account_id != ?",
            arrayOf(conversationId, readerAccountId),
        )
    }

    fun fosterOwnsActivePlacementForPet(ownerAccountId: String, petId: String): Boolean =
        readableDatabase.rawQuery(
            """
            SELECT 1
            FROM placements p
            JOIN foster_homes h ON h.id = p.foster_home_id
            WHERE h.owner_account_id = ? AND p.pet_id = ? AND p.status = 'ACTIVE'
            LIMIT 1
            """.trimIndent(),
            arrayOf(ownerAccountId, petId),
        ).use { it.moveToFirst() }

    fun resetDemoData() {
        val db = writableDatabase
        db.beginTransaction()
        try {
            db.delete("placements", null, null)
            db.delete("foster_homes", null, null)
            db.delete("pets", null, null)
            db.delete(
                "accounts",
                "id NOT IN (?, ?)",
                arrayOf(DEMO_ACCOUNT_ID, DEMO_FOSTER_ACCOUNT_ID),
            )
            ensureDemoFosterAccount(db)
            seedOperationalData(db)
            seedExtensionData(db)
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

        ensureDemoFosterAccount(db)
        seedOperationalData(db)
        seedExtensionData(db)
    }

    private fun ensureDemoFosterAccount(db: SQLiteDatabase) {
        val (hash, salt) = PasswordHasher.create("foster1234")
        db.insertWithOnConflict(
            "accounts",
            null,
            ContentValues().apply {
                put("id", DEMO_FOSTER_ACCOUNT_ID)
                put("name", "Jamie Foster")
                put("email", "foster@fosterflow.org")
                put("password_hash", hash)
                put("password_salt", salt)
                put("role", UserRole.FOSTER.name)
                put("created_at", System.currentTimeMillis())
            },
            SQLiteDatabase.CONFLICT_IGNORE,
        )
    }

    private fun claimDemoFosterHomeIfAvailable(db: SQLiteDatabase) {
        val demoAccountExists = db.rawQuery(
            "SELECT 1 FROM accounts WHERE id = ? LIMIT 1",
            arrayOf(DEMO_FOSTER_ACCOUNT_ID),
        ).use { it.moveToFirst() }
        val demoAccountAlreadyOwnsHome = db.rawQuery(
            "SELECT 1 FROM foster_homes WHERE owner_account_id = ? LIMIT 1",
            arrayOf(DEMO_FOSTER_ACCOUNT_ID),
        ).use { it.moveToFirst() }
        if (!demoAccountExists || demoAccountAlreadyOwnsHome) return

        db.update(
            "foster_homes",
            ContentValues().apply {
                put("owner_account_id", DEMO_FOSTER_ACCOUNT_ID)
                put("display_name", "Jamie's Sunset Foster Home")
                put("phone", "(415) 555-0137")
                put("preferred_contact", ContactPreference.TEXT.name)
                put("bio", "Weekend foster experienced with shy dogs. Fictional demo profile.")
                put("experience_years", 3)
                put("emergency_availability", 1)
            },
            "id = ? AND owner_account_id IS NULL",
            arrayOf("home-sunset"),
        )
    }

    private fun seedOperationalData(db: SQLiteDatabase) {
        listOf(
            FosterHome(
                "home-sunset",
                DEMO_FOSTER_ACCOUNT_ID,
                "Jamie's Sunset Foster Home",
                "San Francisco",
                "94122",
                37.758,
                -122.487,
                2,
                true,
                true,
                false,
                false,
                false,
                true,
                true,
                true,
                HomeStatus.AVAILABLE,
                "Calm home with a fenced yard",
                "(415) 555-0137",
                ContactPreference.TEXT,
                "Weekend foster experienced with shy dogs. Fictional demo profile.",
                3,
                true,
            ),
            FosterHome(
                "home-oakland",
                null,
                "Oakland Care Crew",
                "Oakland",
                "94610",
                37.812,
                -122.248,
                3,
                true,
                true,
                true,
                true,
                true,
                false,
                false,
                true,
                HomeStatus.AVAILABLE,
                "Experienced with medication and recovery",
                "",
                ContactPreference.IN_APP,
                "Comfortable supporting recovery plans. Fictional demo profile.",
                7,
                true,
            ),
            FosterHome("home-daly", null, "Daly City Quiet Home", "Daly City", "94015", 37.687, -122.470, 1, true, true, false, false, false, false, false, true, HomeStatus.AVAILABLE, "Quiet apartment, best for small or medium dogs"),
            FosterHome("home-berkeley", null, "Berkeley Dog Haven", "Berkeley", "94703", 37.869, -122.274, 2, false, true, true, false, true, false, false, true, HomeStatus.AVAILABLE, "Resident social dog; weekend transport available"),
            FosterHome("home-mission", null, "Mission Pet Loft", "San Francisco", "94110", 37.755, -122.420, 1, true, true, false, true, false, false, false, false, HomeStatus.PAUSED, "Temporarily away until next week"),
        ).forEach { insertHome(db, it) }

        listOf(
            Pet("pet-milo", "Milo", "Terrier mix", 22, PetSize.MEDIUM, MedicalLevel.NONE, true, true, true, 37.799, -122.466, PetStatus.NEEDS_FOSTER, true, "Gentle, playful, and ready today", "pet_milo"),
            Pet("pet-luna", "Luna", "German Shepherd", 48, PetSize.LARGE, MedicalLevel.SPECIAL, true, false, true, 37.799, -122.466, PetStatus.NEEDS_FOSTER, true, "Needs daily medication and a confident foster", "pet_luna"),
            Pet("pet-pepper", "Pepper", "Chihuahua mix", 72, PetSize.SMALL, MedicalLevel.ROUTINE, true, false, false, 37.799, -122.466, PetStatus.NEEDS_FOSTER, false, "Prefers a quiet, adult-only home", "pet_pepper"),
            Pet("pet-teddy", "Teddy", "Labrador mix", 14, PetSize.LARGE, MedicalLevel.NONE, true, true, false, 37.799, -122.466, PetStatus.NEEDS_FOSTER, false, "Energetic adolescent; no young children", "pet_teddy"),
            Pet("pet-daisy", "Daisy", "Beagle mix", 36, PetSize.MEDIUM, MedicalLevel.NONE, true, true, true, 37.799, -122.466, PetStatus.NEEDS_FOSTER, false, "Easygoing and house trained", "pet_daisy"),
        ).forEach { db.insert("pets", null, petValues(it)) }
    }

    private fun seedPetPhotos(db: SQLiteDatabase) {
        mapOf(
            "pet-milo" to "pet_milo",
            "pet-luna" to "pet_luna",
            "pet-pepper" to "pet_pepper",
            "pet-teddy" to "pet_teddy",
            "pet-daisy" to "pet_daisy",
        ).forEach { (petId, resourceName) ->
            db.update(
                "pets",
                ContentValues().apply { put("photo_resource_name", resourceName) },
                "id = ? AND photo_resource_name = ''",
                arrayOf(petId),
            )
        }
    }

    private fun seedExtensionData(db: SQLiteDatabase) {
        val now = System.currentTimeMillis()
        listOf(
            MedicalRecord(
                id = "medical-luna-medication",
                petId = "pet-luna",
                title = "FICTIONAL SAMPLE — Daily medication plan",
                clinic = "FosterFlow Demo Veterinary Clinic",
                occurredAt = now - 2L * DAY_MILLIS,
                summary = "FICTIONAL SAMPLE ONLY. Give the labeled demo medication with food " +
                    "once daily and contact the demo coordinator if appetite changes.",
                documentName = "luna_medication_plan.pdf",
                status = MedicalRecordStatus.CURRENT,
            ),
            MedicalRecord(
                id = "medical-pepper-vaccine",
                petId = "pet-pepper",
                title = "FICTIONAL SAMPLE — Wellness summary",
                clinic = "FosterFlow Demo Veterinary Clinic",
                occurredAt = now - 45L * DAY_MILLIS,
                summary = "FICTIONAL SAMPLE ONLY. This wellness summary is shown as completed " +
                    "for demonstration and is not a real veterinary record.",
                documentName = "pepper_wellness_summary.pdf",
                status = MedicalRecordStatus.COMPLETED,
            ),
            MedicalRecord(
                id = "medical-milo-wellness",
                petId = "pet-milo",
                title = "FICTIONAL SAMPLE — Intake exam",
                clinic = "FosterFlow Demo Veterinary Clinic",
                occurredAt = now - DAY_MILLIS,
                summary = "FICTIONAL SAMPLE ONLY. Demo intake findings show Milo ready for " +
                    "routine foster care; this is not a real veterinary record.",
                documentName = "milo_intake_exam.pdf",
                status = MedicalRecordStatus.COMPLETED,
            ),
        ).forEach { record ->
            db.insertWithOnConflict(
                "medical_records",
                null,
                medicalRecordValues(record),
                SQLiteDatabase.CONFLICT_IGNORE,
            )
        }

        val conversation = Conversation(
            id = "conversation-sunset-milo",
            fosterHomeId = "home-sunset",
            placementId = null,
            petId = "pet-milo",
            subject = "Milo foster introduction",
            updatedAt = now - 20L * MINUTE_MILLIS,
        )
        db.insertWithOnConflict(
            "conversations",
            null,
            conversationValues(conversation),
            SQLiteDatabase.CONFLICT_IGNORE,
        )
        buildList {
            add(
                Message(
                    id = "message-sunset-1",
                    conversationId = conversation.id,
                    senderAccountId = DEMO_ACCOUNT_ID,
                    body = "Hi Jamie! Milo may be a good match for your home. Are you available " +
                        "for a meet-and-greet tomorrow? This is fictional demo messaging.",
                    sentAt = now - 50L * MINUTE_MILLIS,
                    isRead = true,
                ),
            )
            val demoFosterExists = db.rawQuery(
                "SELECT 1 FROM accounts WHERE id = ? LIMIT 1",
                arrayOf(DEMO_FOSTER_ACCOUNT_ID),
            ).use { it.moveToFirst() }
            if (demoFosterExists) {
                add(
                    Message(
                        id = "message-sunset-2",
                        conversationId = conversation.id,
                        senderAccountId = DEMO_FOSTER_ACCOUNT_ID,
                        body = "Yes, tomorrow afternoon works. I can also provide transport. " +
                            "This is a fictional demo reply.",
                        sentAt = conversation.updatedAt,
                        isRead = false,
                    ),
                )
            }
        }.forEach { message ->
            db.insertWithOnConflict(
                "messages",
                null,
                messageValues(message),
                SQLiteDatabase.CONFLICT_IGNORE,
            )
        }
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
            put("phone", home.phone)
            put("preferred_contact", home.preferredContact.name)
            put("bio", home.bio)
            put("experience_years", home.experienceYears)
            put("emergency_availability", home.emergencyAvailability.asInt())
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
        put("photo_resource_name", pet.photoResourceName)
    }

    private fun medicalRecordValues(record: MedicalRecord) = ContentValues().apply {
        put("id", record.id)
        put("pet_id", record.petId)
        put("title", record.title)
        put("clinic", record.clinic)
        put("occurred_at", record.occurredAt)
        put("summary", record.summary)
        put("document_name", record.documentName)
        put("status", record.status.name)
    }

    private fun conversationValues(conversation: Conversation) = ContentValues().apply {
        put("id", conversation.id)
        put("foster_home_id", conversation.fosterHomeId)
        put("placement_id", conversation.placementId)
        put("pet_id", conversation.petId)
        put("subject", conversation.subject)
        put("updated_at", conversation.updatedAt)
    }

    private fun messageValues(message: Message) = ContentValues().apply {
        put("id", message.id)
        put("conversation_id", message.conversationId)
        put("sender_account_id", message.senderAccountId)
        put("body", message.body)
        put("sent_at", message.sentAt)
        put("is_read", message.isRead.asInt())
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
        phone = string("phone"),
        preferredContact = ContactPreference.valueOf(string("preferred_contact")),
        bio = string("bio"),
        experienceYears = int("experience_years"),
        emergencyAvailability = bool("emergency_availability"),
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
        photoResourceName = string("photo_resource_name"),
    )

    private fun Cursor.toMedicalRecord() = MedicalRecord(
        id = string("id"),
        petId = string("pet_id"),
        title = string("title"),
        clinic = string("clinic"),
        occurredAt = long("occurred_at"),
        summary = string("summary"),
        documentName = string("document_name"),
        status = MedicalRecordStatus.valueOf(string("status")),
    )

    private fun Cursor.toConversation() = Conversation(
        id = string("id"),
        fosterHomeId = string("foster_home_id"),
        placementId = nullableString("placement_id"),
        petId = nullableString("pet_id"),
        subject = string("subject"),
        updatedAt = long("updated_at"),
    )

    private fun Cursor.toMessage() = Message(
        id = string("id"),
        conversationId = string("conversation_id"),
        senderAccountId = string("sender_account_id"),
        body = string("body"),
        sentAt = long("sent_at"),
        isRead = bool("is_read"),
    )

    private fun Cursor.toPlacement() = Placement(
        id = string("id"),
        petId = string("pet_id"),
        fosterHomeId = string("foster_home_id"),
        startedAt = long("started_at"),
        status = PlacementStatus.valueOf(string("status")),
    )

    private fun queryConversations(ownerAccountId: String?): List<Conversation> {
        val sql = buildString {
            append(
                """
                SELECT c.*
                FROM conversations c
                JOIN foster_homes h ON h.id = c.foster_home_id
                """.trimIndent(),
            )
            if (ownerAccountId != null) append(" WHERE h.owner_account_id = ?")
            append(" ORDER BY c.updated_at DESC, c.subject COLLATE NOCASE")
        }
        val args = ownerAccountId?.let { arrayOf(it) } ?: emptyArray()
        return readableDatabase.rawQuery(sql, args).use { cursor ->
            buildList { while (cursor.moveToNext()) add(cursor.toConversation()) }
        }
    }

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
        private const val DATABASE_VERSION = 2
        private const val DEMO_ACCOUNT_ID = "account-demo-coordinator"
        private const val DEMO_FOSTER_ACCOUNT_ID = "account-demo-foster"
        private const val MINUTE_MILLIS = 60_000L
        private const val DAY_MILLIS = 24L * 60L * MINUTE_MILLIS
    }
}
