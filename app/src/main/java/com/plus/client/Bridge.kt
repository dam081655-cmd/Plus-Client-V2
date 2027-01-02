package com.plus.client

import java.net.InetSocketAddress
import java.net.Socket
import java.util.concurrent.Semaphore
import java.util.concurrent.TimeUnit

/** Link to the PlusClient mod running inside Minecraft (localhost only). */
object Bridge {
    private const val PORT = 47533

    // Positions in the Rust module list.
    const val FPS = 0
    const val ZOOM = 10
    const val FULLBRIGHT = 12

    @Volatile var connected = false
        private set
    @Volatile var fps = 0
        private set
    @Volatile private var fullbrightReady = false
    @Volatile private var zoomReady = false
    @Volatile private var zoomHeld = false
    private var thread: Thread? = null
    private val wake = Semaphore(0)

    fun zoom(held: Boolean) {
        zoomHeld = held
        wake.release()
    }

    /** Send changes now instead of at the next tick. */
    fun push() = wake.release()

    /** What to tell the user about a module that runs inside the game, or null for other modules. */
    fun status(i: Int): String? {
        if (i != FPS && i != ZOOM && i != FULLBRIGHT) return null
        val ready = when (i) {
            ZOOM -> zoomReady
            FULLBRIGHT -> fullbrightReady
            else -> true
        }
        return when {
            !connected -> "Open Minecraft from LeviLauncher with the PlusClient mod enabled."
            !ready -> "Not found in this Minecraft version."
            i == ZOOM -> "Connected. Hold the zoom button to zoom."
            else -> "Connected to Minecraft."
        }
    }

    @Synchronized
    fun start() {
        if (thread != null) return
        thread = Thread(::run, "plus-bridge").apply {
            isDaemon = true
            start()
        }
    }

    @Synchronized
    fun stop() {
        thread?.interrupt()
        thread = null
        zoomHeld = false
        connected = false
    }

    private fun run() {
        val me = Thread.currentThread()
        while (!me.isInterrupted) {
            try {
                Socket().use { socket ->
                    socket.connect(InetSocketAddress("127.0.0.1", PORT), 500)
                    socket.soTimeout = 2000
                    val input = socket.getInputStream().bufferedReader()
                    val output = socket.getOutputStream()
                    while (!me.isInterrupted) {
                        val fullbright = Core.get(FULLBRIGHT, Core.ENABLED)
                        val zoom = if (zoomHeld && Core.get(ZOOM, Core.ENABLED) == 1) 1 else 0
                        output.write("$fullbright $zoom ${Core.get(ZOOM, Core.STRENGTH)}\n".toByteArray())
                        val reply = input.readLine()?.split(" ") ?: break
                        if (reply.size < 3) break
                        fps = reply[0].toIntOrNull() ?: 0
                        fullbrightReady = reply[1] == "1"
                        zoomReady = reply[2] == "1"
                        connected = true
                        wake.tryAcquire(500, TimeUnit.MILLISECONDS)
                        wake.drainPermits()
                    }
                }
            } catch (e: InterruptedException) {
                return
            } catch (e: java.io.IOException) {
                // The game is not running yet; try again shortly.
            }
            connected = false
            try {
                Thread.sleep(1000)
            } catch (e: InterruptedException) {
                return
            }
        }
    }
}
