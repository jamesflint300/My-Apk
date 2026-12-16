package com.example.devicecontroller

import android.content.Intent
import android.os.Bundle
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.EditText
import android.widget.ListView
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import okhttp3.Call
import okhttp3.Callback
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import org.json.JSONObject
import java.io.IOException

class MainActivity : AppCompatActivity() {

    private val client = OkHttpClient()
    private val displayList = ArrayList<String>()
    private val deviceIdList = ArrayList<String>()
    private lateinit var adapter: ArrayAdapter<String>
    private lateinit var etServerUrl: EditText
    private lateinit var tvCount: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        etServerUrl = findViewById(R.id.etServerUrl)
        tvCount = findViewById(R.id.tvCount)
        val btnRefresh = findViewById<Button>(R.id.btnRefresh)
        val lvDevices = findViewById<ListView>(R.id.lvDevices)

        val savedUrl = getSharedPreferences("cfg", MODE_PRIVATE).getString("url", "") ?: ""
        etServerUrl.setText(savedUrl)

        adapter = ArrayAdapter(this, android.R.layout.simple_list_item_1, displayList)
        lvDevices.adapter = adapter

        lvDevices.setOnItemClickListener { _, _, position, _ ->
            val baseUrl = etServerUrl.text.toString().trim().trimEnd('/')
            val deviceId = deviceIdList[position]
            val intent = Intent(this, DeviceControlActivity::class.java).apply {
                putExtra("CONTROL_URL", "$baseUrl/control/$deviceId")
            }
            startActivity(intent)
        }

        btnRefresh.setOnClickListener {
            fetchOnlineDevices()
        }

        if (savedUrl.isNotEmpty()) {
            fetchOnlineDevices()
        }
    }

    private fun fetchOnlineDevices() {
        val baseUrl = etServerUrl.text.toString().trim().trimEnd('/')
        if (baseUrl.isEmpty()) {
            Toast.makeText(this, "ক্লাউড সার্ভারের URL লিখুন", Toast.LENGTH_SHORT).show()
            return
        }
        getSharedPreferences("cfg", MODE_PRIVATE).edit().putString("url", baseUrl).apply()

        val req = Request.Builder().url("$baseUrl/api/devices").build()
        client.newCall(req).enqueue(object : Callback {
            override fun onFailure(call: Call, e: IOException) {
                runOnUiThread {
                    Toast.makeText(this@MainActivity, "সার্ভারে কানেক্ট করা যায়নি: ${e.message}", Toast.LENGTH_LONG).show()
                }
            }

            override fun onResponse(call: Call, response: Response) {
                val body = response.body?.string() ?: return
                try {
                    val arr = JSONObject(body).getJSONArray("devices")
                    runOnUiThread {
                        displayList.clear()
                        deviceIdList.clear()
                        for (i in 0 until arr.length()) {
                            val item = arr.getJSONObject(i)
                            val id = item.getString("id")
                            val model = item.optString("model", id)
                            val androidVer = item.optString("android", "")
                            deviceIdList.add(id)
                            displayList.add("$model (Android $androidVer)")
                        }
                        tvCount.text = "অনলাইন ডিভাইস: ${displayList.size}টি"
                        adapter.notifyDataSetChanged()
                    }
                } catch (e: Exception) {
                    runOnUiThread {
                        Toast.makeText(this@MainActivity, "ডেটা লোড ব্যর্থ হয়েছে", Toast.LENGTH_SHORT).show()
                    }
                }
            }
        })
    }
}
