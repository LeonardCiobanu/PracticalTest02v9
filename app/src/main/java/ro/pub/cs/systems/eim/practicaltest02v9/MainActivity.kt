package ro.pub.cs.systems.eim.practicaltest02v9

import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.EditText
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity

class MainActivity : AppCompatActivity() {
    private lateinit var serverPortEditText: EditText
    private lateinit var startServerButton: Button
    private lateinit var wordEditText: EditText
    private lateinit var nrLettersEditText: EditText
    private lateinit var sendRequestButton: Button
    private lateinit var rezultatTextView: TextView

    private var serverThread: ServerThread? = null

    private val connectButtonClickListener = ConnectButtonClickListener()
    private inner class ConnectButtonClickListener : View.OnClickListener {
        override fun onClick(view: View) {
            val serverPort = serverPortEditText.text.toString()
            if (serverPort.isEmpty()) {
                Toast.makeText(applicationContext, "[MAIN ACTIVITY] Server port should be filled!", Toast.LENGTH_SHORT).show()
                return
            }

            val port = serverPort.toIntOrNull()
            if (port == null) {
                Toast.makeText(applicationContext, "[MAIN ACTIVITY] Server port must be a number!", Toast.LENGTH_SHORT).show()
                return
            }

            serverThread = ServerThread(applicationContext, port)
            serverThread?.startServer()
        }
    }

    private val getAnagramsButtonClickListener = GetAnagramsButtonClickListener()
    private inner class GetAnagramsButtonClickListener : View.OnClickListener {
        override fun onClick(view: View) {
            val serverPort = serverPortEditText.text.toString()
            val word = wordEditText.text.toString()
            val minLettersText = nrLettersEditText.text.toString()

            if (serverPort.isEmpty()) {
                Toast.makeText(applicationContext, "[MAIN ACTIVITY] Server port should be filled!", Toast.LENGTH_SHORT).show()
                return
            }

            if (word.isEmpty()) {
                Toast.makeText(applicationContext, "[MAIN ACTIVITY] Word should be filled!", Toast.LENGTH_SHORT).show()
                return
            }

            val port = serverPort.toIntOrNull()
            if (port == null) {
                Toast.makeText(applicationContext, "[MAIN ACTIVITY] Server port must be a number!", Toast.LENGTH_SHORT).show()
                return
            }

            // Ensure the server is running. If not, start it.
            var justStartedServer = false
            if (serverThread == null || serverThread?.isAlive != true) {
                serverThread = ServerThread(applicationContext, port)
                serverThread?.startServer()
                justStartedServer = true
            }

            val startClient = {
                val clientThread = ClientThread("127.0.0.1", port, word, minLettersText, rezultatTextView)
                clientThread.execute()
            }

            if (justStartedServer) {
                // give the server a short moment to bind before attempting to connect
                sendRequestButton.postDelayed({ startClient() }, 200)
            } else {
                startClient()
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        setContentView(R.layout.activity_main)

        serverPortEditText = findViewById(R.id.port)
        startServerButton = findViewById(R.id.startServerButton)
        startServerButton.setOnClickListener(connectButtonClickListener)

        wordEditText = findViewById(R.id.word)
        nrLettersEditText = findViewById(R.id.nrLitere)
        sendRequestButton = findViewById(R.id.send)
        sendRequestButton.setOnClickListener(getAnagramsButtonClickListener)

        rezultatTextView = findViewById(R.id.rezultat)
    }

    override fun onDestroy() {
        super.onDestroy()

        serverThread?.stopServer()
    }
}
