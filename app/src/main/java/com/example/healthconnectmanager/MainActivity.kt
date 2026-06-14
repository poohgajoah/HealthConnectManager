package com.example.healthconnectmanager

import android.os.Bundle
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.health.connect.client.HealthConnectClient
import androidx.health.connect.client.permission.HealthPermission
import androidx.health.connect.client.records.HeartRateRecord
import androidx.health.connect.client.records.StepsRecord
import androidx.health.connect.client.request.ReadRecordsRequest
import androidx.health.connect.client.time.TimeRangeFilter
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.temporal.ChronoUnit
import androidx.health.connect.client.request.AggregateRequest

import androidx.health.connect.client.records.OxygenSaturationRecord
import androidx.health.connect.client.records.BloodPressureRecord
import androidx.health.connect.client.records.SleepSessionRecord

class MainActivity : ComponentActivity() {

    private lateinit var healthConnectClient: HealthConnectClient

    private val permissions = setOf(
        HealthPermission.getReadPermission(StepsRecord::class),
        HealthPermission.getReadPermission(HeartRateRecord::class),
        HealthPermission.getReadPermission(OxygenSaturationRecord::class),
        HealthPermission.getReadPermission(BloodPressureRecord::class),
        HealthPermission.getReadPermission(SleepSessionRecord::class)
    )

    private val requestPermissionLauncher =
        registerForActivityResult(
            androidx.health.connect.client.PermissionController
                .createRequestPermissionResultContract()
        ) { grantedPermissions ->
            Log.d("HEALTH", "Granted = $grantedPermissions")

            lifecycleScope.launch {
                if (grantedPermissions.containsAll(permissions)) {
                    readData()
                } else {
                    Log.e("HEALTH", "권한 거부됨")
                }
            }
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val status = HealthConnectClient.getSdkStatus(this)
        Log.d("HEALTH", "SDK Status = $status")

        if (status == HealthConnectClient.SDK_AVAILABLE) {
            healthConnectClient = HealthConnectClient.getOrCreate(this)

            lifecycleScope.launch {
                val granted = healthConnectClient.permissionController
                    .getGrantedPermissions()

                Log.d("HEALTH", "Already granted = $granted")

                if (granted.containsAll(permissions)) {
                    Log.d("HEALTH", "이미 권한 있음 → 데이터 읽기")
                    readData()
                } else {
                    Log.d("HEALTH", "권한 없음 → 권한창 띄움")
                    requestPermissionLauncher.launch(permissions)
                }
            }
        }
    }

    private suspend fun readData() {
        try {
            readSteps()
            readHeartRate()
            readOxygenSaturation()
            readBloodPressure()
            readSleep()
        } catch (e: Exception) {
            Log.e("HEALTH_ERROR", "데이터 읽기 실패", e)
        }
    }

    private suspend fun readSteps() {
        val endTime = Instant.now()
        val startTime = endTime.minus(7, ChronoUnit.DAYS)

        val response = healthConnectClient.aggregate(
            AggregateRequest(
                metrics = setOf(StepsRecord.COUNT_TOTAL),
                timeRangeFilter = TimeRangeFilter.between(startTime, endTime)
            )
        )

        val totalSteps = response[StepsRecord.COUNT_TOTAL] ?: 0L

        Log.d("HEALTH_STEPS", "최근 7일 총 걸음 수 = $totalSteps")
    }


    private suspend fun readHeartRate() {
        val endTime = Instant.now()
        val startTime = endTime.minus(24, ChronoUnit.HOURS)

        val response = healthConnectClient.readRecords(
            ReadRecordsRequest(
                recordType = HeartRateRecord::class,
                timeRangeFilter = TimeRangeFilter.between(startTime, endTime)
            )
        )

        for (record in response.records) {
            for (sample in record.samples) {
                Log.d("HEALTH_HEART", "심박수 = ${sample.beatsPerMinute}, 시간 = ${sample.time}")
            }
        }
    }
    private suspend fun readOxygenSaturation() {
        val endTime = Instant.now()
        val startTime = endTime.minus(7, ChronoUnit.DAYS)

        val response = healthConnectClient.readRecords(
            ReadRecordsRequest(
                recordType = OxygenSaturationRecord::class,
                timeRangeFilter = TimeRangeFilter.between(startTime, endTime)
            )
        )

        for (record in response.records) {
            Log.d(
                "HEALTH_OXYGEN",
                "산소포화도 = ${record.percentage.value}%, 시간 = ${record.time}"
            )
        }
    }

    private suspend fun readBloodPressure() {
        val endTime = Instant.now()
        val startTime = endTime.minus(7, ChronoUnit.DAYS)

        val response = healthConnectClient.readRecords(
            ReadRecordsRequest(
                recordType = BloodPressureRecord::class,
                timeRangeFilter = TimeRangeFilter.between(startTime, endTime)
            )
        )

        for (record in response.records) {
            Log.d(
                "HEALTH_BP",
                "혈압 = ${record.systolic.inMillimetersOfMercury}/${record.diastolic.inMillimetersOfMercury} mmHg, 시간 = ${record.time}"
            )
        }
    }

    private suspend fun readSleep() {
        val endTime = Instant.now()
        val startTime = endTime.minus(7, ChronoUnit.DAYS)

        val response = healthConnectClient.readRecords(
            ReadRecordsRequest(
                recordType = SleepSessionRecord::class,
                timeRangeFilter = TimeRangeFilter.between(startTime, endTime)
            )
        )

        for (record in response.records) {
            Log.d(
                "HEALTH_SLEEP",
                "수면 시작 = ${record.startTime}, 종료 = ${record.endTime}"
            )
        }
    }
}