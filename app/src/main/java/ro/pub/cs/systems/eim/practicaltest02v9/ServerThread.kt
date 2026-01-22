package ro.pub.cs.systems.eim.practicaltest02v9

import android.content.Context
import android.util.Log
import java.net.ServerSocket

class ServerThread(private val context: Context, private val port: Int) : Thread() {
    private var isRunning = false

    private var serverSocket: ServerSocket? = null

    fun startServer() {
        isRunning = true
        Log.v(Constants.TAG, "Starting server thread...")
        start()
    }

    fun stopServer() {
        isRunning = false
        try {
            serverSocket?.close()
        } catch (e: Exception) {
            e.printStackTrace()
            Log.e(Constants.TAG, "Server already closed")
        }
    }

    override fun run() {
        try {
            serverSocket = ServerSocket(port)
            while (isRunning) {
                val socket = serverSocket!!.accept()
                Log.v(Constants.TAG, "Accepted client: " + socket.inetAddress)

                val communicationThread = CommunicationThread(context, socket)
                communicationThread.start()
                Log.v(Constants.TAG, "Communication thread started")
            }
        } catch (e: Exception) {
            e.printStackTrace()
            Log.e(Constants.TAG, "An exception occurred on server side: ${e.message}")
        }
    }
}