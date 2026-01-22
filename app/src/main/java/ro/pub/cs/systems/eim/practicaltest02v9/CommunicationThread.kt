package ro.pub.cs.systems.eim.practicaltest02v9

import android.content.Context
import android.content.Intent
import android.util.Log
import androidx.localbroadcastmanager.content.LocalBroadcastManager
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import org.json.JSONArray
import org.json.JSONObject
import ro.pub.cs.systems.eim.practicaltest02.Utilities
import java.io.IOException
import java.net.Socket
import java.util.concurrent.TimeUnit

class CommunicationThread(private val context: Context, private val socket: Socket?) : Thread() {
    override fun run() {
        if (socket == null) {
            return
        }

        try {
            Log.v(Constants.TAG, "Connection opened to " + socket.localAddress + ":" + socket.localPort + " from " + socket.inetAddress)
            val bufferedReader = Utilities.getReader(socket)
            val printWriter = Utilities.getWriter(socket)

            // Expect a single line: <word>,<min_letters>
            val requestLine = bufferedReader.readLine()
            Log.v(Constants.TAG, "Received request line: '$requestLine'")
            if (requestLine == null) {
                printWriter.println("(no anagrams found)")
                printWriter.flush()
                return
            }

            val parts = requestLine.split(',')
            val word = parts.getOrNull(0)?.trim() ?: ""
            val minLetters = parts.getOrNull(1)?.trim()?.toIntOrNull() ?: 0

            Log.v(Constants.TAG, "Parsed word='$word', minLetters=$minLetters")

            if (word.isEmpty()) {
                printWriter.println("(no anagrams found)")
                printWriter.flush()
                return
            }

            // build OkHttpClient with increased timeouts and retry on connection failure
            val client = OkHttpClient.Builder()
                .connectTimeout(20, TimeUnit.SECONDS)
                .readTimeout(20, TimeUnit.SECONDS)
                .retryOnConnectionFailure(true)
                .build()

            // helper to fetch URL and return body or throw
            fun fetchUrlWithRetries(url: String): String {
                var lastEx: Exception? = null
                for (attempt in 1..3) {
                    try {
                        val request = Request.Builder()
                            .url(url)
                            .header("User-Agent", "Mozilla/5.0 (Android)")
                            .build()
                        val response: Response = client.newCall(request).execute()
                        if (!response.isSuccessful) {
                            throw IOException("HTTP ${response.code} - ${response.message}")
                        }
                        return response.body?.string() ?: ""
                    } catch (e: Exception) {
                        lastEx = e
                        Log.w(Constants.TAG, "Attempt $attempt failed for $url: ${e::class.java.simpleName} - ${e.message}")
                        if (attempt < 3) {
                            // exponential backoff: 500ms, 1000ms
                            try {
                                Thread.sleep(500L * (1 shl (attempt - 1)))
                            } catch (_: InterruptedException) {
                            }
                        }
                    }
                }
                throw lastEx ?: IOException("Unknown network error")
            }

            val encodedWord = java.net.URLEncoder.encode(word, "UTF-8")
            val httpsUrl = Constants.WEB_SERVICE_ADDRESS + encodedWord
            val httpUrl = httpsUrl.replaceFirst("^https://", "http://")

            var result: String
            try {
                result = fetchUrlWithRetries(httpsUrl)
            } catch (e: Exception) {
                Log.w(Constants.TAG, "HTTPS request failed: ${e::class.java.simpleName} - ${e.message}, trying HTTP fallback if available")
                try {
                    result = fetchUrlWithRetries(httpUrl)
                } catch (e2: Exception) {
                    val errMsg = "Error: cannot reach web service: ${e2::class.java.simpleName} - ${e2.message}"
                    Log.e(Constants.TAG, errMsg, e2)
                    try {
                        printWriter.println(errMsg)
                        printWriter.flush()
                        // broadcast error to activity as well
                        val intent = Intent(Constants.BROADCAST_ACTION).apply {
                            putExtra(Constants.BROADCAST_EXTRA_KEY, errMsg)
                        }
                        LocalBroadcastManager.getInstance(context).sendBroadcast(intent)
                    } catch (_: Exception) {
                    }
                    return
                }
            }

            Log.v(Constants.TAG, "Web service response: $result")

            if (result.isEmpty()) {
                printWriter.println("(no anagrams found)")
                printWriter.flush()
                val intentEmpty = Intent(Constants.BROADCAST_ACTION).apply { putExtra(Constants.BROADCAST_EXTRA_KEY, "(no anagrams found)") }
                LocalBroadcastManager.getInstance(context).sendBroadcast(intentEmpty)
                return
            }

            // anagramica returns a JSON object like { "all": ["...", "..."] }
            val jsonObject = JSONObject(result)
            val allArray = if (jsonObject.has(Constants.ALL)) jsonObject.getJSONArray(Constants.ALL) else JSONArray()

            Log.v(Constants.TAG, "All array length: ${allArray.length()}")

            val filtered = mutableListOf<String>()
            for (i in 0 until allArray.length()) {
                val anagram = allArray.optString(i)
                val include = (minLetters <= 0 || anagram.length >= minLetters)
                Log.v(Constants.TAG, "Candidate #$i: '$anagram' (len=${anagram.length}) include=$include")
                if (anagram != null && include) {
                    filtered.add(anagram)
                }
            }

            // If filtering removed everything but the service returned candidates, fallback to returning all (helps debugging / user visibility)
            val responseStr = if (filtered.isEmpty()) {
                if (allArray.length() > 0) {
                    val allList = mutableListOf<String>()
                    for (i in 0 until allArray.length()) {
                        allList.add(allArray.optString(i))
                    }
                    val fallback = allList.joinToString(" ") + " (no items matched minLetters=$minLetters; returning all)"
                    Log.w(Constants.TAG, "Filter removed all candidates; falling back to full list")
                    fallback
                } else {
                    "(no anagrams found)"
                }
            } else {
                filtered.joinToString(" ")
            }

            Log.v(Constants.TAG, "Filtered anagrams: $responseStr")

            // send back on socket
            printWriter.println(responseStr)
            printWriter.flush()

            // broadcast locally so Activity can update UI even if client fails
            try {
                val intent = Intent(Constants.BROADCAST_ACTION).apply {
                    putExtra(Constants.BROADCAST_EXTRA_KEY, responseStr)
                }
                LocalBroadcastManager.getInstance(context).sendBroadcast(intent)
            } catch (_: Exception) {
            }

        } catch (e: Exception) {
            Log.e(Constants.TAG, "Error on communication thread", e)
            // attempt to notify the client about the error
            try {
                socket?.let {
                    val pw = Utilities.getWriter(it)
                    pw.println("Error: ${e::class.java.simpleName} - ${e.message}")
                    pw.flush()
                }
            } catch (_: Exception) {
            }
            try {
                val intent = Intent(Constants.BROADCAST_ACTION).apply {
                    putExtra(Constants.BROADCAST_EXTRA_KEY, "Error: ${e::class.java.simpleName} - ${e.message}")
                }
                LocalBroadcastManager.getInstance(context).sendBroadcast(intent)
            } catch (_: Exception) {
            }
        } finally {
            try {
                socket.close()
            } catch (_: Exception) {
            }
        }
    }
}