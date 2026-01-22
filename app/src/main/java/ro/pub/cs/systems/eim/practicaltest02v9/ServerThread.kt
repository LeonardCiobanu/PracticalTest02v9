package ro.pub.cs.systems.eim.practicaltest02v9

import android.util.Log
import java.net.ServerSocket

class ServerThread(private val port: Int) : Thread() {
    private var isRunning = false

    private var serverSocket: ServerSocket? = null

    private val data = HashMap<String, WeatherForecastInformation>()

    @Synchronized
    fun setData(city: String, weatherForecastInformation: WeatherForecastInformation) {
        data[city] = weatherForecastInformation
    }

    @Synchronized
    fun getData(): HashMap<String, WeatherForecastInformation> {
        return data
    }

    fun startServer() {
        isRunning = true
        Log.e(Constants.TAG, "Starting server thread...")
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
                Log.e(Constants.TAG, "Accepted client: " + socket.inetAddress)

                val communicationThread = CommunicationThread(this, socket)
                communicationThread.start()
                Log.e(Constants.TAG, "Communication thread started")
            }
        } catch (e: Exception) {
            e.printStackTrace()
            Log.e(Constants.TAG, "An exception occurred on server side: ${e.message}")
        }
    }
}