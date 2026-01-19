package com.example.lab9

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.ServiceConnection
import android.os.Bundle
import android.os.IBinder
import androidx.appcompat.app.AppCompatActivity
import com.example.lab9.databinding.ActivityMainBinding

class MainActivity : AppCompatActivity() {
    private lateinit var binding: ActivityMainBinding
    private var socketService: SocketService? = null
    private var serviceBound = false

    private val connection = object : ServiceConnection {
        override fun onServiceConnected(name: ComponentName, service: IBinder) {
            socketService = (service as SocketService.LocalBinder).getService()
            serviceBound = true
            binding.txtStatus.text = getString(R.string.server_status_running)
            socketService?.setListener { message ->
                runOnUiThread {
                    binding.txtmsg.text = message
                }
            }
        }

        override fun onServiceDisconnected(name: ComponentName) {
            socketService?.setListener(null)
            socketService = null
            serviceBound = false
            binding.txtStatus.text = getString(R.string.server_status_stopped)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        binding.bind.setOnClickListener {
            if (!serviceBound) {
                val intent = Intent(this, SocketService::class.java)
                bindService(intent, connection, Context.BIND_AUTO_CREATE)
            }
        }

        binding.stopService.setOnClickListener {
            if (serviceBound) {
                socketService?.setListener(null)
                unbindService(connection)
                serviceBound = false
                socketService = null
                binding.txtStatus.text = getString(R.string.server_status_stopped)
            }
        }
    }

    override fun onDestroy() {
        if (serviceBound) {
            socketService?.setListener(null)
            unbindService(connection)
            serviceBound = false
        }
        super.onDestroy()
    }
}
