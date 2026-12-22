@file:OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)

package com.schaubeck.waddeln.online

import com.schaubeck.waddeln.platform.OnlineSocket
import com.schaubeck.waddeln.protocol.CLOSE_NORMAL
import com.schaubeck.waddeln.protocol.CLOSE_REPLACED
import com.schaubeck.waddeln.protocol.ClientMessage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Test

class OnlineClientTest {
    private class FakeSocket(val listener: OnlineSocket.Listener) : OnlineSocket {
        override fun send(text: String) = true
        override fun close() {}
    }

    private val sockets = mutableListOf<FakeSocket>()
    private var replaced = 0

    private fun TestScope.connected(): OnlineClient {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        val client = OnlineClient(
            sockets = { _, listener -> FakeSocket(listener).also { sockets += it } },
            scope = this,
            onConnected = {},
            onMessage = {},
            onReplaced = { replaced++ },
        )
        client.start("ws://test", ClientMessage.Hello("id", "Name"))
        sockets.last().let { it.listener.onOpen(it) }
        runCurrent()
        return client
    }

    private fun TestScope.closeLast(code: Int?) {
        sockets.last().let { it.listener.onClosed(it, code, null) }
        advanceTimeBy(60_000)
    }

    @After
    fun tearDown() = Dispatchers.resetMain()

    @Test
    fun `a lost connection is made again`() = runTest {
        val client = connected()
        closeLast(CLOSE_NORMAL)
        assertEquals(2, sockets.size)
        assertEquals(0, replaced)
        client.stop()
    }

    @Test
    fun `replaced by another tab it waits until the player is back`() = runTest {
        val client = connected()
        closeLast(CLOSE_REPLACED)
        assertEquals(1, sockets.size)
        assertEquals(1, replaced)
        client.reconnectNow()
        assertEquals(2, sockets.size)
        client.stop()
    }
}
