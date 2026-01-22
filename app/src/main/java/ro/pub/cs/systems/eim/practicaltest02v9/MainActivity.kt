package ro.pub.cs.systems.eim.practicaltest02v9

import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.EditText
import android.widget.Spinner
import android.widget.TextView
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat

class MainActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_main)
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }
    }
    private lateinit var serverPortEditText: EditText
    private lateinit var startServerButton: Button
    private lateinit var wordEditText: EditText
    private lateinit var nrLettersEditText: EditText
    private lateinit var sendRequestButton: Button

    private var serverThread: ServerThread? = null

    private val connectButtonClickListener = ConnectButtonClickListener()
    private inner class ConnectButtonClickListener : View.OnClickListener {
        override fun onClick(view: View) {
            val serverPort = serverPortEditText.text.toString()
            if (serverPort.isEmpty()) {
                Toast.makeText(applicationContext, "[MAIN ACTIVITY] Server port should be filled!", Toast.LENGTH_SHORT).show()
                return
            }

            serverThread = ServerThread(serverPort.toInt())

            serverThread?.startServer()
        }
    }

    private val getWeatherForecastButtonClickListener = GetWeatherForecastButtonClickListener()
    private inner class GetWeatherForecastButtonClickListener : View.OnClickListener {
        override fun onClick(view: View) {
            val clientAddress = clientAddressEditText.text.toString()
            val clientPort = clientPortEditText.text.toString()
            if (clientAddress.isEmpty() || clientPort.isEmpty()) {
                Toast.makeText(applicationContext, "[MAIN ACTIVITY] Client connection parameters should be filled!", Toast.LENGTH_SHORT).show()
                return
            }

            if (serverThread == null) {
                Toast.makeText(applicationContext, "[MAIN ACTIVITY] There is no server to connect to!", Toast.LENGTH_SHORT).show()
                return
            }

            val city = cityEditText.text.toString()
            val informationType = informationTypeSpinner.selectedItem.toString()
            if (city.isEmpty()) {
                Toast.makeText(applicationContext, "[MAIN ACTIVITY] City should be filled!", Toast.LENGTH_SHORT).show()
                return
            }

            weatherForecastTextView.text = ""

            val clientThread = ClientThread(clientAddress, clientPort.toInt(), city, informationType, weatherForecastTextView)
            clientThread.execute()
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
        sendRequestButton = findViewById(R.id.startServerButton)
        sendRequestButton.setOnClickListener(connectButtonClickListener)
    }

    override fun onDestroy() {
        super.onDestroy()

        serverThread?.stopServer()
    }
}
