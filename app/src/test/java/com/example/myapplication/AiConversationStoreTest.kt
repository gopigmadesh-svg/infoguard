package com.example.myapplication

import com.example.myapplication.data.AiConversationManager
import com.example.myapplication.data.InMemoryAiBacking
import com.example.myapplication.data.StoredAiMessage
import com.example.myapplication.data.network.model.AiConversationDetailDto
import com.example.myapplication.data.network.model.AiConversationMessageDto
import com.example.myapplication.data.network.model.AiConversationSummaryDto
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AiConversationStoreTest {

    @Test
    fun newChatAutoSaveReopenContinueAndRestartPersistenceWork() {
        val sharedBacking = InMemoryAiBacking()
        val managerSession1 = AiConversationManager(sharedBacking)
        val userId = 101

        // 1. Start Chat 1 & send turns
        val conv1 = "conv_apollo_1"
        managerSession1.appendTurn(
            userId,
            conv1,
            StoredAiMessage(id = "u1", text = "[Focus: Fact-Checking]\n\nDid Apollo 11 land on the Moon?", isUser = true, timestamp = "2:00 PM")
        )
        managerSession1.appendTurn(
            userId,
            conv1,
            StoredAiMessage(id = "a1", text = "Yes, Apollo 11 landed on the Moon on July 20, 1969.", isUser = false, timestamp = "2:01 PM")
        )
        managerSession1.setActiveConversationId(userId, conv1)

        // 2. Start New Chat (Chat 2) & keep separate from Chat 1
        val conv2 = "conv_moon_2"
        managerSession1.appendTurn(
            userId,
            conv2,
            StoredAiMessage(id = "u2", text = "Is the Great Wall visible from the Moon?", isUser = true, timestamp = "2:05 PM")
        )
        managerSession1.appendTurn(
            userId,
            conv2,
            StoredAiMessage(id = "a2", text = "No, NASA confirms it is not visible from lunar orbit with the naked eye.", isUser = false, timestamp = "2:05 PM")
        )
        managerSession1.setActiveConversationId(userId, conv2)

        // 3. Simulate full app restart by constructing a new AiConversationManager on the persisted backing
        val managerAfterRestart = AiConversationManager(sharedBacking)
        val allAfterRestart = managerAfterRestart.loadConversations(userId)
        assertEquals(2, allAfterRestart.size)
        assertEquals(conv2, managerAfterRestart.getActiveConversationId(userId))

        // 4. Reopen Chat 1 and verify its turns stayed isolated from Chat 2
        val reopened1 = managerAfterRestart.loadConversation(userId, conv1)
        assertNotNull(reopened1)
        assertEquals("Did Apollo 11 land on the Moon?", reopened1!!.title)
        assertEquals(2, reopened1.messages.size)
        assertEquals("Did Apollo 11 land on the Moon?".take(10), reopened1.messages[0].text.substringAfter("\n\n").take(10))

        // 5. Continue Chat 1 with a follow-up turn & verify Chat 2 remains untouched (still 2 messages)
        managerAfterRestart.appendTurn(
            userId,
            conv1,
            StoredAiMessage(id = "u3", text = "Who stepped onto the Moon first?", isUser = true, timestamp = "2:10 PM")
        )
        managerAfterRestart.appendTurn(
            userId,
            conv1,
            StoredAiMessage(id = "a3", text = "Neil Armstrong was the first person to walk on the Moon.", isUser = false, timestamp = "2:10 PM")
        )

        assertEquals(4, managerAfterRestart.loadConversation(userId, conv1)!!.messages.size)
        assertEquals(2, managerAfterRestart.loadConversation(userId, conv2)!!.messages.size)
    }

    @Test
    fun renameAndDeleteConversationPreserveOtherConversations() {
        val backing = InMemoryAiBacking()
        val manager = AiConversationManager(backing)
        val userId = 202

        manager.appendTurn(userId, "conv_a", StoredAiMessage(id = "m1", text = "First question", isUser = true))
        manager.appendTurn(userId, "conv_b", StoredAiMessage(id = "m2", text = "Second question", isUser = true))
        manager.setActiveConversationId(userId, "conv_a")

        // Rename conv_a
        val renamed = manager.renameConversation(userId, "conv_a", "Apollo Verification Thread")
        assertNotNull(renamed)
        assertEquals("Apollo Verification Thread", renamed!!.title)
        assertTrue(renamed.isCustomTitle)

        // Appending another turn keeps the custom renamed title
        manager.appendTurn(userId, "conv_a", StoredAiMessage(id = "m3", text = "Follow up", isUser = true))
        assertEquals("Apollo Verification Thread", manager.loadConversation(userId, "conv_a")!!.title)

        // Delete active conv_a -> clears active ID, preserves conv_b
        assertTrue(manager.deleteConversation(userId, "conv_a"))
        assertNull(manager.loadConversation(userId, "conv_a"))
        assertNull(manager.getActiveConversationId(userId))

        val remaining = manager.loadConversations(userId)
        assertEquals(1, remaining.size)
        assertEquals("conv_b", remaining[0].id)
    }

    @Test
    fun remoteSummaryMergePreservesLocalMessagesAndHydratesServerOnlyChats() {
        val backing = InMemoryAiBacking()
        val manager = AiConversationManager(backing)
        val userId = 303

        manager.appendTurn(userId, "conv_local", StoredAiMessage(id = "lu1", text = "Local prompt", isUser = true))
        manager.renameConversation(userId, "conv_local", "My Custom Local Title")

        val merged = manager.mergeRemoteSummaries(
            userId,
            listOf(
                AiConversationSummaryDto(
                    id = "conv_local",
                    title = "Server Title",
                    isCustomTitle = false,
                    messageCount = 2,
                    lastMessagePreview = "Server preview"
                ),
                AiConversationSummaryDto(
                    id = "conv_remote",
                    title = "Remote Chat",
                    isCustomTitle = false,
                    messageCount = 2,
                    lastMessagePreview = "Remote reply"
                )
            )
        )

        assertEquals(2, merged.size)
        val localMerged = merged.first { it.id == "conv_local" }
        assertEquals("My Custom Local Title", localMerged.title)
        assertEquals(1, localMerged.messages.size)

        val remoteOnly = merged.first { it.id == "conv_remote" }
        assertEquals(0, remoteOnly.messages.size)
        assertEquals(2, remoteOnly.remoteMessageCount)

        // Reopen remoteOnly with hydrated messages
        val hydrated = manager.applyRemoteDetail(
            userId,
            AiConversationDetailDto(
                id = "conv_remote",
                title = "Remote Chat",
                messages = listOf(
                    AiConversationMessageDto(id = "rm1", text = "Hi", isUser = true, timestamp = "1:00 PM"),
                    AiConversationMessageDto(id = "rm2", text = "Hello!", isUser = false, timestamp = "1:00 PM")
                )
            )
        )
        assertEquals(2, hydrated.messages.size)
        assertEquals("Hello!", manager.loadConversation(userId, "conv_remote")!!.messages[1].text)
    }
}
