package net.wastu.memoize.data

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MemosFilterTest {
    private val now = 1_800_000_000_000L

    private fun note(
        content: String = "hello world",
        tags: List<String> = emptyList(),
        pinned: Boolean = false,
        visibility: NoteVisibility = NoteVisibility.PRIVATE,
        space: String? = null,
        createdAt: Long = now - 3_600_000L,
        attachments: List<NoteAttachment> = emptyList(),
        location: NoteLocation? = null,
    ) = NotePreview(
        id = "n1",
        account = "users/1",
        content = content,
        createdAt = createdAt,
        updatedAt = createdAt,
        state = NoteState.NORMAL,
        visibility = visibility,
        remoteName = "memos/n1",
        error = null,
        attachments = attachments,
        tags = tags,
        pinned = pinned,
        location = location,
        space = space,
    )

    @Test fun evaluatesTagMembershipAndLogicalOperators() {
        val workNote = note(tags = listOf("work", "work/urgent"))
        val lifeNote = note(tags = listOf("life"))

        assertTrue(MemosFilter.matches(workNote, """tag in ["work", "study"]""", now))
        assertFalse(MemosFilter.matches(lifeNote, """tag in ["work", "study"]""", now))
        assertTrue(MemosFilter.matches(workNote, """"work/urgent" in tags && !("life" in tags)""", now))
        assertTrue(MemosFilter.matches(workNote, """tags.exists(t, t.startsWith("work"))""", now))
    }

    @Test fun evaluatesPropertyFlagsAndNullableSpace() {
        val taskNote = note(
            content = "- [ ] Buy milk\n- [x] Call Alice\nhttps://example.com `code` ![img](a.png)",
            pinned = true,
            visibility = NoteVisibility.PUBLIC,
            space = null,
            location = NoteLocation("Home", 1.0, 2.0),
        )
        assertTrue(MemosFilter.matches(taskNote, "has_task_list && has_incomplete_tasks && has_link && has_code && has_image && has_location", now))
        assertTrue(MemosFilter.matches(taskNote, """pinned == true && visibility == "PUBLIC" && space == null""", now))
        assertFalse(MemosFilter.matches(taskNote, """space == "spaces/abc"""", now))
        assertFalse(MemosFilter.matches(taskNote, "has_attachments", now))
    }

    @Test fun evaluatesTimestampsAndDurations() {
        val recent = note(createdAt = now - 2 * 3_600_000L)
        val old = note(createdAt = now - 10 * 86_400_000L)
        assertTrue(MemosFilter.matches(recent, """created_ts >= now - duration("24h")""", now))
        assertFalse(MemosFilter.matches(old, """created_ts >= now - duration("24h")""", now))
    }
}
