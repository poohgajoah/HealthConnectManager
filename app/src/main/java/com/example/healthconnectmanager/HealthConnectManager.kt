package com.example.healthconnectmanager

import android.content.Context
import androidx.health.connect.client.HealthConnectClient

class HealthConnectManager(
    context: Context
) {
    val client = HealthConnectClient.getOrCreate(context)
}