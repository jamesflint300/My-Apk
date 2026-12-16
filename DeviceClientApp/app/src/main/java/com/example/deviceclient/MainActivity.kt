package com.example.deviceclient

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.Intent
import android.media.projection.MediaProjectionManager
import android.os.Build
import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity

class MainActivity : AppCompatActivity() {

    private lateinit var tvStatus: TextView
    private lateinit var etServerUrl: EditText

    private val permissionsLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) {
        val mpm = getSystemService(Context.MEDIA_PROJECTION_SERVICE) as MediaProjectionManager
        screenCaptureLauncher.launch(mpm.createScreenCaptureIntent())
    }

    private val screenCaptureLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        val serverUrl = etServerUrl.text.toString().trim()
        getSharedPreferences("cfg", MODE_PRIVATE).edit().putString("url", serverUrl).apply()

        val serviceIntent = Intent(this, CloudClientService::class.java).apply {
            putExtra(CloudClientService.EXTRA_SERVER_URL, serverUrl)
            if (result.resultCode == Activity.RESULT_OK && result.data != null) {
                putExtra(CloudClientService.EXTRA_RESULT_CODE, result.resultCode)
                putExtra(CloudClientService.EXTRA_DATA, result.data)
            }
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            startForegroundService(serviceIntent)
        } else {
            startService(serviceIntent)
        }
        tvStatus.text = "অনলাইনে কানেক্ট হয়েছে! এখন মোবাইল ডেটা বা Wi-Fi দিয়ে কন্ট্রোলার অ্যাপ থেকে এই ডিভাইসটি ব্যবহার করা যাবে।"
        Toast.makeText(this, "অনলাইন সার্ভিস চালু হয়েছে!", Toast.LENGTH_SHORT).show()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        tvStatus = findViewById(R.id.tvStatus)
        etServerUrl = findViewById(R.id.etServerUrl)
        val btnConnect = findViewById<Button>(R.id.btnConnect)
        val btnStop = findViewById<Button>(R.id.btnStop)

        val savedUrl = getSharedPreferences("cfg", MODE_PRIVATE).getString("url", "") ?: ""
        etServerUrl.setText(savedUrl)

        btnConnect.setOnClickListener {
            if (etServerUrl.text.toString().trim().isEmpty()) {
                Toast.makeText(this, "আগে আপনার ক্লাউড সার্ভার URL দিন", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            val perms = mutableListOf(
                Manifest.permission.CAMERA,
                Manifest.permission.RECORD_AUDIO
            )
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                perms.add(Manifest.permission.POST_NOTIFICATIONS)
            }
            permissionsLauncher.launch(perms.toTypedArray())
        }

        btnStop.setOnClickListener {
            val stopIntent = Intent(this, CloudClientService::class.java).apply {
                action = CloudClientService.ACTION_STOP
            }
            startService(stopIntent)
            tvStatus.text = "সার্ভিস বন্ধ করা হয়েছে।"
        }
    }
}
