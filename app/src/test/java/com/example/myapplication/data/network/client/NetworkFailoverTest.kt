package com.example.myapplication.data.network.client

import com.example.myapplication.data.network.model.AnalyzeClaimRequest
import com.sun.net.httpserver.HttpServer
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.net.InetSocketAddress
import java.net.ServerSocket
import java.util.concurrent.atomic.AtomicInteger

class NetworkFailoverTest {

    private var server: HttpServer? = null
    private var previousBaseUrl: String = NetworkConfig.DEFAULT_USB_BASE_URL
    private var previousSavedUrl: String? = null

    @Before
    fun setUp() {
        previousBaseUrl = NetworkConfig.currentBaseUrl
        previousSavedUrl = NetworkConfig.savedCustomBaseUrl
    }

    @After
    fun tearDown() {
        server?.stop(0)
        NetworkConfig.savedCustomBaseUrl = previousSavedUrl
        RetrofitClient.updateBaseUrl(previousBaseUrl)
    }

    private fun findClosedLocalUrl(): String {
        val port = ServerSocket(0).use { it.localPort }
        return "http://127.0.0.1:$port/Truthlense_backened/"
    }

    @Test
    fun emulatorAndLanDefaultsAreConfiguredProperly() {
        assertEquals("http://10.0.2.2/Truthlense_backened/", NetworkConfig.DEFAULT_EMULATOR_BASE_URL)
        assertEquals("http://127.0.0.1/Truthlense_backened/", NetworkConfig.DEFAULT_USB_BASE_URL)
        assertEquals("http://172.23.49.188/Truthlense_backened/", NetworkConfig.DEFAULT_LAN_BASE_URL)
        assertEquals("172.23.49.188", NetworkConfig.getHostLabel(NetworkConfig.DEFAULT_LAN_BASE_URL))
        assertEquals("127.0.0.1", NetworkConfig.getHostLabel(NetworkConfig.DEFAULT_USB_BASE_URL))
    }

    @Test
    fun executeApiCall_succeedsWithSingleRequestWhenBackendIsReachable() = runBlocking {
        val claimCallCount = AtomicInteger(0)
        val liveServer = HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0).apply {
            createContext("/Truthlense_backened/analysis/analyze_claim.php") { ex ->
                claimCallCount.incrementAndGet()
                val body = """{"success":true,"message":"OK","data":{"verdict":"REAL","trust_score":90}}""".toByteArray()
                ex.responseHeaders.add("Content-Type", "application/json")
                ex.sendResponseHeaders(200, body.size.toLong())
                ex.responseBody.use { it.write(body) }
            }
            start()
        }
        server = liveServer

        val liveUrl = "http://127.0.0.1:${liveServer.address.port}/Truthlense_backened/"
        RetrofitClient.updateBaseUrl(liveUrl)

        val result = RetrofitClient.executeApiCall {
            it.analyzeClaim(AnalyzeClaimRequest(userId = 1, content = "Test claim"))
        }

        assertTrue(result.success)
        assertEquals("REAL", result.data?.verdict)
        assertEquals(90, result.data?.trustScore)
        assertEquals(1, claimCallCount.get())
    }

    @Test
    fun executeApiCall_failsOverOnConnectionRefusedAndRetriesOnceOnLiveCandidate() = runBlocking {
        val healthCallCount = AtomicInteger(0)
        val claimCallCount = AtomicInteger(0)
        val liveServer = HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0).apply {
            createContext("/Truthlense_backened/health.php") { ex ->
                healthCallCount.incrementAndGet()
                val body = """{"success":true,"message":"TruthLens backend reachable","data":{"status":"ok"}}""".toByteArray()
                ex.responseHeaders.add("Content-Type", "application/json")
                ex.sendResponseHeaders(200, body.size.toLong())
                ex.responseBody.use { it.write(body) }
            }
            createContext("/Truthlense_backened/analysis/analyze_claim.php") { ex ->
                claimCallCount.incrementAndGet()
                val body = """{"success":true,"message":"OK","data":{"verdict":"FALSE","trust_score":15}}""".toByteArray()
                ex.responseHeaders.add("Content-Type", "application/json")
                ex.sendResponseHeaders(200, body.size.toLong())
                ex.responseBody.use { it.write(body) }
            }
            start()
        }
        server = liveServer

        val deadUrl = findClosedLocalUrl()
        val liveUrl = "http://127.0.0.1:${liveServer.address.port}/Truthlense_backened/"

        NetworkConfig.savedCustomBaseUrl = liveUrl
        RetrofitClient.updateBaseUrl(deadUrl)

        val result = RetrofitClient.executeApiCall {
            it.analyzeClaim(AnalyzeClaimRequest(userId = 1, content = "Test failover claim"))
        }

        assertTrue(result.success)
        assertEquals("FALSE", result.data?.verdict)
        assertEquals(15, result.data?.trustScore)
        assertEquals(liveUrl, NetworkConfig.currentBaseUrl)
        assertEquals(1, claimCallCount.get())
        assertTrue(healthCallCount.get() >= 1)
    }

    @Test
    fun executeApiCall_doesNotDuplicatePostOnHttp400ValidationError() = runBlocking {
        val claimCallCount = AtomicInteger(0)
        val liveServer = HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0).apply {
            createContext("/Truthlense_backened/analysis/analyze_claim.php") { ex ->
                claimCallCount.incrementAndGet()
                val body = """{"success":false,"message":"Claim cannot be empty","data":null}""".toByteArray()
                ex.responseHeaders.add("Content-Type", "application/json")
                ex.sendResponseHeaders(400, body.size.toLong())
                ex.responseBody.use { it.write(body) }
            }
            start()
        }
        server = liveServer

        val liveUrl = "http://127.0.0.1:${liveServer.address.port}/Truthlense_backened/"
        RetrofitClient.updateBaseUrl(liveUrl)

        val result = RetrofitClient.executeApiCall {
            it.analyzeClaim(AnalyzeClaimRequest(userId = 1, content = ""))
        }

        assertFalse(result.success)
        assertEquals("Claim cannot be empty", result.message)
        assertEquals(1, claimCallCount.get())
    }
}
