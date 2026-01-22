package ro.pub.cs.systems.eim.practicaltest02v9

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.EditText
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.localbroadcastmanager.content.LocalBroadcastManager

class MainActivity : AppCompatActivity() {
    private lateinit var serverPortEditText: EditText
    private lateinit var startServerButton: Button
    private lateinit var wordEditText: EditText
    private lateinit var nrLettersEditText: EditText
    private lateinit var sendRequestButton: Button
    private lateinit var rezultatTextView: TextView

    private var serverThread: ServerThread? = null

    private val resultBroadcastReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            intent?.let {
                val result = it.getStringExtra(Constants.BROADCAST_EXTRA_KEY) ?: "(no anagrams found)"
                rezultatTextView.text = result
                Toast.makeText(this@MainActivity, result, Toast.LENGTH_LONG).show()
            }
        }
    }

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
            // disable the button to indicate server started
            startServerButton.isEnabled = false
            Toast.makeText(applicationContext, "Server started on port $port", Toast.LENGTH_SHORT).show()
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
                // disable the start button
                startServerButton.isEnabled = false
            }

            val startClient = {
                val clientThread = ClientThread("127.0.0.1", port, word, minLettersText, rezultatTextView)
                clientThread.execute()
            }

            if (justStartedServer) {
                // give the server a short moment to bind before attempting to connect
                sendRequestButton.postDelayed({ startClient() }, 500)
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

    override fun onResume() {
        super.onResume()
        val filter = IntentFilter(Constants.BROADCAST_ACTION)
        LocalBroadcastManager.getInstance(this).registerReceiver(resultBroadcastReceiver, filter)
    }

    override fun onPause() {
        super.onPause()
        LocalBroadcastManager.getInstance(this).unregisterReceiver(resultBroadcastReceiver)
    }

    override fun onDestroy() {
        super.onDestroy()

        serverThread?.stopServer()
    }
}
