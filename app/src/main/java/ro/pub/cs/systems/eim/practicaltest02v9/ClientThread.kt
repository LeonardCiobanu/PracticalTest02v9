package ro.pub.cs.systems.eim.practicaltest02v9

import android.os.Handler
import android.os.Looper
import android.util.Log
import android.widget.TextView
import android.widget.Toast
import ro.pub.cs.systems.eim.practicaltest02.Utilities
import java.net.Socket
import kotlin.concurrent.thread

class ClientThread(private val clientAddress: String,
                   private val clientPort: Int,
                   private val word: String,
                   private val minLettersParam: String,
                   private val resultTextView: TextView) {
    private val mainHandler = Handler(Looper.getMainLooper())

    fun execute() {
        mainHandler.post {
            resultTextView.text = "(waiting...)"
        }

        thread {
            var socket: Socket? = null
            try {
                socket = Socket(clientAddress, clientPort)
                Log.d(Constants.TAG, "Connected to server ${socket.inetAddress}:${socket.port}")
                val bufferedReader = Utilities.getReader(socket)
                val printWriter = Utilities.getWriter(socket)

                // send single-line request: <word>,<min_letters>
                val minLetters = minLettersParam.toIntOrNull() ?: 0
                val requestLine = "${word},${minLetters}"
                Log.v(Constants.TAG, "Client sending request: '$requestLine'")
                printWriter.println(requestLine)
                printWriter.flush()

                // read single-line response
                val response = bufferedReader.readLine()
                val finalResponse = if (response.isNullOrEmpty()) "(no anagrams found)" else response
                Log.v(Constants.TAG, "Client received response: '$finalResponse'")

                mainHandler.post {
                    resultTextView.text = finalResponse
                    // Also show a Toast so user sees the result immediately
                    Toast.makeText(resultTextView.context, finalResponse, Toast.LENGTH_LONG).show()
                }

            } catch (e: Exception) {
                e.printStackTrace()
                Log.e(Constants.TAG, "Client error", e)
                val msg = "Error: ${e::class.java.simpleName} - ${e.message}"
                mainHandler.post {
                    resultTextView.text = msg
                    Toast.makeText(resultTextView.context, msg, Toast.LENGTH_LONG).show()
                }
            } finally {
                try {
                    socket?.close()
                } catch (_: Exception) {
                }
            }
        }
    }
}