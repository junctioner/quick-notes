package com.junctioner.quicknotes.data

import android.database.sqlite.SQLiteDatabase
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.junctioner.quicknotes.data.database.QuickNotesDatabase
import com.junctioner.quicknotes.data.repository.NoteRepository
import com.junctioner.quicknotes.data.location.LocationSnapshot
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class NoteDatabaseIntegrationTest {
    private val context = ApplicationProvider.getApplicationContext<android.content.Context>()
    private lateinit var database: QuickNotesDatabase
    private lateinit var repository: NoteRepository

    @Before
    fun setUp() {
        database = Room.inMemoryDatabaseBuilder(
            context,
            QuickNotesDatabase::class.java
        ).allowMainThreadQueries().build()
        repository = NoteRepository(database)
    }

    @After
    fun tearDown() {
        if (::database.isInitialized) database.close()
    }

    @Test
    fun archiveUsesOneConsistentSnapshotAndDropsBlankBlocks() = runBlocking {
        repository.addFragment("active-draft", "第一块", 100L, null)
        repository.addFragment("active-draft", "   ", 200L, null)
        repository.addFragment("active-draft", "第二块", 300L, null)

        val note = repository.saveDraftAsGroup("active-draft", 400L, null)
        val grouped = repository.getFragmentsByGroup(note.id)
        val remainingDraft = database.noteDao()
            .observeDraftFragments("active-draft").first()

        assertEquals("第一块\n\n第二块", note.content)
        assertEquals(listOf("第一块", "第二块"), grouped.map { it.content })
        assertEquals(listOf(0, 2), grouped.map { it.sortOrder })
        assertEquals(emptyList<com.junctioner.quicknotes.data.database.NoteFragmentEntity>(), remainingDraft)
        assertEquals(listOf(note.id, note.id), grouped.map { it.groupId })
        assertEquals(note.content, grouped.joinToString("\n\n") { it.content })
    }

    @Test
    fun locationEnrichmentNeverOverwritesFragmentText() = runBlocking {
        val fragment = repository.addFragment("active-draft", "初始内容", 100L, null)
        repository.updateFragment(fragment.id, "用户最新输入", 200L, null)

        repository.updateFragmentCreatedLocation(
            fragment.id,
            LocationSnapshot(31.2, 121.5, "创建地点")
        )
        var stored = database.noteDao().getDraftFragments("active-draft").single()
        assertEquals("用户最新输入", stored.content)
        assertEquals(31.2, stored.createdLatitude!!, 0.000001)
        assertEquals("创建地点", stored.createdAddress)
        assertNull(stored.updatedLatitude)

        repository.updateFragmentUpdatedLocation(
            fragment.id,
            LocationSnapshot(31.3, 121.6, "修改地点")
        )
        stored = database.noteDao().getDraftFragments("active-draft").single()
        assertEquals("用户最新输入", stored.content)
        assertEquals(31.2, stored.createdLatitude!!, 0.000001)
        assertEquals(31.3, stored.updatedLatitude!!, 0.000001)
        assertEquals("修改地点", stored.updatedAddress)
    }

    @Test
    fun lateDraftUpdatesCannotMutateArchivedFragments() = runBlocking {
        val fragment = repository.addFragment("active-draft", "归档时的正文", 100L, null)
        val second = repository.addFragment("active-draft", "第二块", 150L, null)
        val note = repository.saveDraftAsGroup("active-draft", 200L, null)

        // Simulate autosave, location and reorder callbacks already queued at archive time.
        repository.updateFragment(fragment.id, "过期的草稿写入", 300L, null)
        repository.reorderDraftFragments(listOf(second.id, fragment.id))
        repository.updateFragmentCreatedLocation(
            fragment.id,
            LocationSnapshot(31.2, 121.5, "迟到的创建地点")
        )
        repository.updateFragmentUpdatedLocation(
            fragment.id,
            LocationSnapshot(31.3, 121.6, "迟到的修改地点")
        )

        val stored = repository.getFragmentsByGroup(note.id)
        assertEquals(listOf("归档时的正文", "第二块"), stored.map { it.content })
        assertEquals(listOf(0, 1), stored.map { it.sortOrder })
        assertNull(stored.first().createdLatitude)
        assertNull(stored.first().updatedLatitude)
        assertNull(stored.first().createdAddress)
        assertNull(stored.first().updatedAddress)
    }

    @Test
    fun unarchivedDraftSurvivesDatabaseCloseAndReopen() = runBlocking {
        val databaseName = "draft-recovery-test.db"
        context.deleteDatabase(databaseName)

        val firstDatabase = Room.databaseBuilder(
            context,
            QuickNotesDatabase::class.java,
            databaseName
        ).allowMainThreadQueries().build()
        val firstRepository = NoteRepository(firstDatabase)

        val first = firstRepository.addFragment("active-draft", "第一条灵感", 100L, null)
        val second = firstRepository.addFragment("active-draft", "第二条灵感", 200L, null)
        firstRepository.updateFragment(first.id, "修改后的第一条灵感", 300L, null)
        firstRepository.reorderDraftFragments(listOf(second.id, first.id))
        firstRepository.deleteDraftFragment(second.id)
        firstDatabase.close()

        val reopenedDatabase = Room.databaseBuilder(
            context,
            QuickNotesDatabase::class.java,
            databaseName
        ).allowMainThreadQueries().build()
        try {
            val recovered = reopenedDatabase.noteDao().getDraftFragments("active-draft")
            assertEquals(1, recovered.size)
            assertEquals(first.id, recovered.single().id)
            assertEquals("修改后的第一条灵感", recovered.single().content)
            assertEquals(1, recovered.single().sortOrder)
            assertEquals(null, recovered.single().groupId)
            assertEquals(0, reopenedDatabase.noteDao().observeCount().first())
        } finally {
            reopenedDatabase.close()
            context.deleteDatabase(databaseName)
        }
    }

    @Test
    fun failedEmptyArchiveDoesNotCreateNoteOrConsumeDraft() = runBlocking {
        repository.addFragment("active-draft", "   ", 100L, null)

        val error = runCatching {
            repository.saveDraftAsGroup("active-draft", 200L, null)
        }.exceptionOrNull()

        assertNotNull(error)
        assertEquals(0, database.noteDao().observeCount().first())
        assertEquals(1, database.noteDao().observeDraftFragments("active-draft").first().size)
    }

    @Test
    fun migrationPreservesLegacyNoteAndCreatesItsFragment() = runBlocking {
        val databaseName = "migration-test.db"
        context.deleteDatabase(databaseName)
        val file = context.getDatabasePath(databaseName)
        file.parentFile?.mkdirs()
        val legacy = SQLiteDatabase.openOrCreateDatabase(file, null)
        legacy.execSQL(
            """
            CREATE TABLE notes (
                id TEXT NOT NULL PRIMARY KEY,
                content TEXT NOT NULL,
                title TEXT NOT NULL,
                createdAt INTEGER NOT NULL,
                latitude REAL,
                longitude REAL,
                address TEXT,
                markdownStatus TEXT NOT NULL,
                gitStatus TEXT NOT NULL,
                commitHash TEXT,
                pushedAt INTEGER,
                lastError TEXT
            )
            """.trimIndent()
        )
        legacy.execSQL(
            """
            INSERT INTO notes (
                id, content, title, createdAt, latitude, longitude, address,
                markdownStatus, gitStatus, commitHash, pushedAt, lastError
            ) VALUES (
                'legacy-note-1', '旧正文', '旧标题', 123456, 31.2, 121.5,
                '旧地点', 'GENERATED', 'COMMITTED', 'abc123', 987654, NULL
            )
            """.trimIndent()
        )
        legacy.version = 1
        legacy.close()

        val migrated = Room.databaseBuilder(
            context,
            QuickNotesDatabase::class.java,
            databaseName
        ).addMigrations(QuickNotesDatabase.MIGRATION_1_2)
            .allowMainThreadQueries()
            .build()
        try {
            val fragments = migrated.noteDao().getFragmentsByGroup("legacy-note-1")
            val note = migrated.noteDao().observeById("legacy-note-1").first()

            assertNotNull(note)
            assertEquals("旧正文", fragments.single().content)
            assertEquals(123456L, fragments.single().createdAt)
            assertEquals("旧地点", fragments.single().createdAddress)
            assertEquals("GENERATED", note?.markdownStatus)
            assertEquals("COMMITTED", note?.gitStatus)
            assertEquals("abc123", note?.commitHash)
            assertEquals(987654L, note?.pushedAt)
        } finally {
            migrated.close()
            context.deleteDatabase(databaseName)
        }
    }
}
