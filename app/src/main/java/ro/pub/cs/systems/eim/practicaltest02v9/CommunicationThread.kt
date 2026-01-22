package ro.pub.cs.systems.eim.practicaltest02v9

import android.util.Log
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import org.json.JSONObject
import java.net.Socket

class CommunicationThread(private val serverThread: ServerThread, private val socket: Socket?) : Thread() {
    override fun run() {
        if (socket == null) {
            return
        }

        try {
            Log.v(Constants.TAG, "Connection opened to " + socket.localAddress + ":" + socket.localPort + " from " + socket.inetAddress)
            val bufferedReader = Utilities.getReader(socket)
            val printWriter = Utilities.getWriter(socket)

            val city = bufferedReader.readLine()
            val informationType = bufferedReader.readLine()

            val data = serverThread.getData()
            var weatherForecastInformation: WeatherForecastInformation

            if (data.containsKey(city)) {
                weatherForecastInformation = data[city]!!
            } else {
                val client = OkHttpClient()
                var request: Request? = null

                val getStr = Constants.WEB_SERVICE_ADDRESS + "?q=" + city + "&appid="+ Constants.WEB_SERVICE_API_KEY + "&units=" + Constants.UNITS
                request = Request.Builder().url(getStr).build()

                val response: Response = client.newCall(request).execute()
                val result = if (response.isSuccessful && response.body != null) {
                    response.body!!.string()
                } else {
                    "Error: ${response.code} - ${response.message}"
                }

                if (result.startsWith("Error:")) {
                    printWriter.println(result)
                    return
                } else {
                    val json = JSONObject(result)

                    val main = json.getJSONObject("main")
                    val wind = json.getJSONObject("wind")

                    val temperature = main.getString("temp")
                    val pressure = main.getString("pressure")
                    val humidity = main.getString("humidity")
                    val windSpeed = wind.getString("speed")

                    weatherForecastInformation = WeatherForecastInformation(temperature, windSpeed, pressure, humidity)

                    serverThread.setData(city, weatherForecastInformation)
                }
            }

            var result: String
            when (informationType) {
                Constants.ALL -> {
                    result = weatherForecastInformation.toString()
                }
                Constants.TEMPERATURE -> {
                    result = weatherForecastInformation.temperature
                }
                Constants.WIND_SPEED -> {
                    result = weatherForecastInformation.windSpeed
                }
                Constants.PRESSURE -> {
                    result = weatherForecastInformation.pressure
                }
                Constants.HUMIDITY -> {
                    result = weatherForecastInformation.humidity
                }
                else -> {
                    result = "Invalid information type"
                }
            }

            printWriter.println(result)
            printWriter.flush()
        } catch (e: Exception) {
            e.printStackTrace()
            Log.e(Constants.TAG, "Error on communication thread")
        } finally {
            socket.close()
        }
    }
}