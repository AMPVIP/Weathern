package com.example.wethern

import android.content.Context
import android.content.SharedPreferences
import android.os.Bundle
import android.view.View
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.AdapterView
import android.widget.ArrayAdapter
import android.widget.Spinner
import androidx.appcompat.app.AppCompatActivity
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import android.widget.TextView
import java.text.SimpleDateFormat
import java.util.*
import java.util.Date

class MainActivity : AppCompatActivity() {
    private lateinit var sharedPreferences: SharedPreferences
    private lateinit var textViewMetar: TextView
    companion object {
        private const val PREFS_NAME = "MyPrefs"
        private const val KEY_SPINNER_POSITION = "spinner_position"
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        sharedPreferences = getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        textViewMetar = findViewById(R.id.textViewMetar)
        val webViewya: WebView = findViewById(R.id.webViewya)
        val webView: WebView = findViewById(R.id.webView)

        val spinner: Spinner = findViewById(R.id.spinner)

        val items = arrayOf("Анапа архив аэропорта", "Сочи архив аэропорта", "Ставрополь архив аэропорта", "Питер архив аэропорта")
        val adapter = ArrayAdapter(this, android.R.layout.simple_spinner_item, items)

        spinner.adapter = adapter

        val savedPosition = sharedPreferences.getInt(KEY_SPINNER_POSITION, 0)
        spinner.setSelection(savedPosition)

        webView.settings.javaScriptEnabled = true
        webViewya.settings.javaScriptEnabled = true


        //webViewya.settings.userAgentString = "Mozilla/5.0 (X11; U; Linux i686; en-US; rv:1.9.0.4) Gecko/20100101 Firefox/4.0";
        webViewya.webViewClient = object : WebViewClient() {
            override fun onPageFinished(view: WebView?, url: String?) {
                super.onPageFinished(view, url)
                //val scriptp = "document.getElementsByClassName('ksb')[0].scrollIntoView();"
                //webViewya.evaluateJavascript(scriptp, null)
                webViewya.setInitialScale(85)
                webViewya.scrollTo(0, 450)
            }}


        spinner.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>?, view: View?, position: Int, id: Long) {
                when (position) {
                    1 -> {
                        webView.loadUrl("https://earth.nullschool.net/ru/#current/wind/surface/level/orthographic=-319.26,43.40,2923/loc=40.323,43.296")
                        webViewya.loadUrl("https://www.google.com/search?q=354000+weather") //Sochi
                        fetchMetar("URSS")
                        sharedPreferences.edit().putInt(KEY_SPINNER_POSITION, position).apply()
                    }
                    2 -> {
                        webView.loadUrl("https://earth.nullschool.net/ru/#current/wind/surface/level/orthographic=-318.48,44.78,2537/loc=41.543,44.513")
                        webViewya.loadUrl("https://www.google.com/search?q=355000+weather") //Stav
                        fetchMetar("URMT")
                        sharedPreferences.edit().putInt(KEY_SPINNER_POSITION, position).apply()
                    }
                    3 -> {
                        webView.loadUrl("https://earth.nullschool.net/ru/#current/wind/surface/level/orthographic=-330.17,59.10,2042/loc=30.271,59.934")
                        webViewya.loadUrl("https://www.google.com/search?q=187015+weather") //Piter
                        fetchMetar("ULLI")
                        sharedPreferences.edit().putInt(KEY_SPINNER_POSITION, position).apply()
                    }
                    else -> {
                        webView.loadUrl("https://earth.nullschool.net/ru/#current/wind/surface/level/orthographic=-321.59,44.81,5146/loc=37.310,44.892")
                        webViewya.loadUrl("https://www.google.com/search?q=353430+weather") //Anapa
                        fetchMetar("URKA")
                        sharedPreferences.edit().putInt(KEY_SPINNER_POSITION, position).apply()
                    }
                }

            }

            override fun onNothingSelected(parent: AdapterView<*>?) {
                // Handle the case when nothing is selected
            }
        }

    }

    private val httpClient = OkHttpClient.Builder()
        .connectTimeout(30, java.util.concurrent.TimeUnit.SECONDS) // Время на подключение (включая SSL)
        .readTimeout(30, java.util.concurrent.TimeUnit.SECONDS)    // Время на чтение данных
        .writeTimeout(30, java.util.concurrent.TimeUnit.SECONDS)   // Время на запись
        .retryOnConnectionFailure(true)                            // Автоматический повтор при сбое
        .build()

    private fun getWindDirection(wdir: Int): String {
        if (wdir == -1 || wdir == 0) return "Переменный"

        // Определяем сектор (каждые 45 градусов)
        val dirName = when {
            wdir >= 338 || wdir < 23  -> "С"
            wdir >= 23  && wdir < 68  -> "СВ"
            wdir >= 68  && wdir < 113 -> "В"
            wdir >= 113 && wdir < 158 -> "ЮВ"
            wdir >= 158 && wdir < 203 -> "Ю"
            wdir >= 203 && wdir < 248 -> "ЮЗ"
            wdir >= 248 && wdir < 293 -> "З"
            wdir >= 293 && wdir < 338 -> "СЗ"
            else -> "С" // Страховка
        }
        return "$dirName($wdir°)" // Возвращаем, например: "В(90°)"
    }
    private fun fetchMetar(icao: String) {
        Thread {
            try {
                val url = "https://aviationweather.gov/api/data/metar?ids=$icao&format=json&hours=3"
                val request = Request.Builder().url(url).build()
                val response = httpClient.newCall(request).execute()
                val body = response.body?.string()

                // Заголовок таблицы (ширина колонок подобрана под экран)
                val sb = StringBuilder()
                sb.append(String.format("%-6s %-5s %-15s %-10s %s\n", "Вр", "Т", "Ветер", "Погода", "Облачность"))
                sb.append("--------------------------------------------------\n")

                if (!body.isNullOrBlank() && body != "null") {
                    val jsonArray = JSONArray(body)
                    val inputFormat = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.getDefault())
                    inputFormat.timeZone = TimeZone.getTimeZone("UTC")
                    val outputFormat = SimpleDateFormat("HH:mm", Locale.getDefault())
                    outputFormat.timeZone = TimeZone.getTimeZone("Europe/Moscow")

                    for (i in 0 until jsonArray.length()) {
                        val obj = jsonArray.getJSONObject(i)

                        // Время (надежный парсинг)
                        val timeStr = try {
                            // Пытаемся получить как число (Unix Timestamp в секундах)
                            val obsTimeLong = obj.optLong("obsTime", 0L)
                            if (obsTimeLong > 0) {
                                val date = Date(obsTimeLong * 1000L) // переводим секунды в миллисекунды
                                outputFormat.format(date)
                            } else {
                                // Если это не число, пытаемся получить как строку (ISO 8601)
                                val obsTimeStr = obj.optString("obsTime", "")
                                if (obsTimeStr.isNotEmpty()) {
                                    val date = inputFormat.parse(obsTimeStr)
                                    if (date != null) outputFormat.format(date) else "--:--"
                                } else {
                                    "--:--"
                                }
                            }
                        } catch (e: Exception) {
                            "--:--"
                        }

                        // Температура
                        val temp = obj.optString("temp", "—") + "°"

                        // Ветер
                        val wdir = obj.optInt("wdir", -1)
                        val wspd = obj.optInt("wspd", -1)
                        val windStr = if (wspd == -1) {
                            "---"
                        } else {
                            val dirStr = getWindDirection(wdir)
                            "$dirStr/${wspd}м/с"
                        }

                        // Погода
                        val wxString = obj.optString("wxString", "").trim()
                        val weatherStr = when {
                            wxString.isBlank() -> "Нет"

                            // Комбинированные явления (проверяем сначала самые длинные)
                            wxString.contains("VCTS") && wxString.contains("SHRA") -> "Гроза, ливень"
                            wxString.contains("TSRA") -> "Гроза с дождём"
                            wxString.contains("VCTS") -> "Гроза рядом"
                            wxString.contains("SHRA") -> "Ливень"
                            wxString.contains("BLSN") -> "Позёмок"
                            wxString.contains("SN") -> "Снег"
                            wxString.contains("RA") -> "Дождь"
                            wxString.contains("BR") -> "Дымка"
                            wxString.contains("FG") -> "Туман"

                            // Если код неизвестен, выводим как есть (на английском)
                            else -> wxString
                        }

                        // Облачность (берем самый нижний слой)
                        val cloudsArray = obj.optJSONArray("clouds")
                        var cloudStr = "—"
                        if (cloudsArray != null && cloudsArray.length() > 0) {
                            val cloud = cloudsArray.getJSONObject(0)
                            val cover = cloud.optString("cover", "")
                            val base = cloud.optInt("base", 0)
                            val coverShort = when(cover) {
                                "FEW" -> "Рассеян"
                                "SCT" -> "Значит"
                                "BKN" -> "Сплошн"
                                "OVC" -> "Полная"
                                else -> cover
                            }
                            cloudStr = "$coverShort/$base"
                        }

                        // Сборка строки
                        sb.append(String.format("%-6s %-5s %-15s %-10s %s\n",
                            timeStr, temp, windStr, weatherStr, cloudStr))
                    }
                } else {
                    sb.append("Нет данных за последние 3 часа\n")
                }

                runOnUiThread {
                    textViewMetar.text = sb.toString()
                }
            } catch (e: Exception) {
                runOnUiThread {
                    textViewMetar.text = "Ошибка запроса: ${e.message}"
                }
            }
        }.start()
    }
}