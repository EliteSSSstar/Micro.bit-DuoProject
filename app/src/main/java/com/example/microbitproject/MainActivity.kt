package com.example.microbitproject

import android.content.pm.PackageManager
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity

class MainActivity : AppCompatActivity() {

    private lateinit var gameView: Game
    private lateinit var bluetoothManager: BluetoothManager
    private lateinit var firebaseManager: FirebaseManager

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        bluetoothManager = BluetoothManager(this)
        firebaseManager = FirebaseManager()

        gameView = Game(this, bluetoothManager, firebaseManager)
        setContentView(gameView)

        bluetoothManager.onTilt = { x, y ->
            runOnUiThread {
                gameView.updateTilt(x, y)
            }
        }

        bluetoothManager.checkPermissions(this)
    }

    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<out String>, grantResults: IntArray) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == 1 && grantResults.all { it == PackageManager.PERMISSION_GRANTED }) {
            bluetoothManager.startScanning()
        } else {
            // Handle the case where the user denies permissions.
        }
    }

    override fun onResume() {
        super.onResume()
        bluetoothManager.startScanning()
    }

    override fun onPause() {
        super.onPause()
        bluetoothManager.disconnect()
    }
}
