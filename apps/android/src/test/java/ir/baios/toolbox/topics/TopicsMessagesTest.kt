package ir.baios.toolbox.topics

import ir.baios.toolbox.rooms.AppRoom
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class TopicsMessagesTest {
    @Test fun optInByDefaultShowsZeroUnsolicitedMessages() {
        assertTrue(TopicsMessagesOps.messagesFor(AppRoom.LIFE, emptySet()).isEmpty())
        assertTrue(TopicsMessagesOps.messagesFor(AppRoom.BUSINESS, emptySet()).isEmpty())
    }

    @Test fun toggleSelectAllClearAllAndFilteringWorkPerRoom() {
        val selected = TopicsMessagesOps.toggleTopic(emptySet(), "daily-plan", AppRoom.LIFE)
        assertEquals(setOf("daily-plan"), selected)

        val msgs = TopicsMessagesOps.messagesFor(AppRoom.LIFE, selected)
        assertTrue(msgs.isNotEmpty())
        assertTrue(msgs.all { it.room == AppRoom.LIFE && it.topicId == "daily-plan" && it.isDemo })

        // Toggling a business topic inside LIFE room must be ignored.
        val ignored = TopicsMessagesOps.toggleTopic(selected, "shop-day", AppRoom.LIFE)
        assertEquals(selected, ignored)

        val toggledOff = TopicsMessagesOps.toggleTopic(selected, "daily-plan", AppRoom.LIFE)
        assertTrue(toggledOff.isEmpty())

        val allBiz = TopicsMessagesOps.selectAll(AppRoom.BUSINESS)
        val filteredBiz = TopicsMessagesOps.messagesFor(AppRoom.BUSINESS, allBiz, filterTopicId = "club-demo")
        assertTrue(filteredBiz.isNotEmpty())
        assertTrue(filteredBiz.all { it.topicId == "club-demo" && it.isDemo && it.room == AppRoom.BUSINESS })
    }

    @Test fun allDemoMessagesBelongToKnownTopicAndAreTaggedDemo() {
        AppRoom.entries.forEach { room ->
            val topicIds = TopicsMessagesOps.topicsFor(room).map { it.id }.toSet()
            val msgs = TopicsMessagesOps.allMessagesFor(room)
            assertTrue(topicIds.isNotEmpty())
            assertTrue(msgs.isNotEmpty())
            assertTrue(msgs.all { it.room == room && it.isDemo && it.topicId in topicIds })
        }
    }

    @Test fun codecRoundTripIsolatesPersonalAndBusiness() {
        val lifeIds = setOf("daily-plan", "personal-money")
        val encoded = TopicsMessagesOps.encodeSelected(AppRoom.LIFE, lifeIds)
        assertEquals(lifeIds, TopicsMessagesOps.decodeSelected(encoded, AppRoom.LIFE))
        assertTrue(TopicsMessagesOps.decodeSelected(encoded, AppRoom.BUSINESS).isEmpty())

        val bizEncoded = TopicsMessagesOps.encodeSelected(AppRoom.BUSINESS, setOf("shop-day", "club-demo"))
        assertEquals(setOf("shop-day", "club-demo"), TopicsMessagesOps.decodeSelected(bizEncoded, AppRoom.BUSINESS))
        assertTrue(TopicsMessagesOps.decodeSelected(bizEncoded, AppRoom.LIFE).isEmpty())
        assertTrue(TopicsMessagesOps.decodeSelected("life|unknown-topic", AppRoom.LIFE).isEmpty())
    }
}
