package com.example.microbitproject

import com.google.firebase.database.DataSnapshot
import com.google.firebase.database.DatabaseError
import com.google.firebase.database.ValueEventListener
import com.google.firebase.database.ktx.database
import com.google.firebase.database.ktx.getValue
import com.google.firebase.ktx.Firebase

data class GameStats(
    val bestTime: Long = Long.MAX_VALUE,
    val totalResets: Int = 0
)

class FirebaseManager {

    private val database = Firebase.database
    private val statsRef = database.getReference("gameStats")

    private var currentStats = GameStats()

    init {
        // Listen for the initial data and any subsequent changes.
        statsRef.addValueEventListener(object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                snapshot.getValue<GameStats>()?.let {
                    currentStats = it
                }
            }

            override fun onCancelled(error: DatabaseError) {
                // Failed to read value
            }
        })
    }

    fun incrementResets() {
        val newResetCount = currentStats.totalResets + 1
        statsRef.child("totalResets").setValue(newResetCount)
    }

    fun updateBestTime(newTime: Long) {
        if (newTime < currentStats.bestTime) {
            statsRef.child("bestTime").setValue(newTime)
        }
    }
}
