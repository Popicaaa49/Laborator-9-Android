package com.example.lab9

import android.app.Service
import android.content.Intent
import android.os.Binder
import android.os.IBinder
import android.util.Log
import java.io.BufferedReader
import java.io.IOException
import java.io.InputStreamReader
import java.net.ServerSocket
import java.net.Socket
import java.util.concurrent.atomic.AtomicBoolean

class SocketService : Service() {
    companion object {
        private const val LOG_TAG = "SocketService"
        private const val SERVER_PORT = 8089
    }

    private val binder = LocalBinder()
    private val running = AtomicBoolean(false)
    @Volatile
    private var serverSocket: ServerSocket? = null
    @Volatile
    private var listener: ((String) -> Unit)? = null

    inner class LocalBinder : Binder() {
        fun getService(): SocketService = this@SocketService
    }

    override fun onBind(intent: Intent): IBinder {
        return binder
    }

    override fun onCreate() {
        super.onCreate()
        startServer()
    }

    override fun onDestroy() {
        stopServer()
        super.onDestroy()
    }

    fun setListener(listener: ((String) -> Unit)?) {
        this.listener = listener
    }

    private fun startServer() {
        if (running.getAndSet(true)) {
            return
        }
        val thread = Thread {
            try {
                serverSocket = ServerSocket(SERVER_PORT)
                Log.i(LOG_TAG, "Server started on port $SERVER_PORT")
                while (running.get()) {
                    val socket = try {
                        serverSocket?.accept()
                    } catch (e: IOException) {
                        if (running.get()) {
                            Log.e(LOG_TAG, "Accept failed", e)
                        }
                        null
                    }
                    if (socket != null) {
                        handleClient(socket)
                    }
                }
            } catch (e: IOException) {
                Log.e(LOG_TAG, "Server error", e)
            } finally {
                try {
                    serverSocket?.close()
                } catch (e: IOException) {
                    Log.e(LOG_TAG, "ServerSocket close failed", e)
                }
                serverSocket = null
            }
        }
        thread.start()
    }

    private fun stopServer() {
        running.set(false)
        try {
            serverSocket?.close()
        } catch (e: IOException) {
            Log.e(LOG_TAG, "ServerSocket close failed", e)
        }
        serverSocket = null
    }

    private fun handleClient(socket: Socket) {
        Thread {
            socket.use { client ->
                try {
                    val reader = BufferedReader(InputStreamReader(client.getInputStream(), Charsets.UTF_8))
                    while (running.get()) {
                        val line = reader.readLine() ?: break
                        Log.i(LOG_TAG, "Received: $line")
                        listener?.invoke(line)
                    }
                } catch (e: IOException) {
                    if (running.get()) {
                        Log.e(LOG_TAG, "Client error", e)
                    }
                }
            }
        }.start()
    }
}
