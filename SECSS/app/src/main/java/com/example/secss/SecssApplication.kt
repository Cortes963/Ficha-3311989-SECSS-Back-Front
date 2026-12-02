package com.example.secss

import android.app.Application
import com.example.secss.data.local.TokenManager
import com.example.secss.data.remote.SecssApiService
import com.example.secss.data.repository.AuthRepository
import com.example.secss.data.repository.InputOutputRepository
<<<<<<< HEAD
import com.example.secss.data.repository.QuotaRepository
import com.example.secss.data.repository.VehicleRepository
=======
import com.example.secss.data.repository.PqrsRepository
import com.example.secss.data.repository.QuotaRepository
import com.example.secss.data.repository.ReportRepository
import com.example.secss.data.repository.VehicleRepository
import com.example.secss.data.repository.UserRepository
>>>>>>> ad1521a5686839b1b313650d4ffd2fda4c649992

class SecssApplication : Application() {
    val container: AppContainer by lazy { AppContainer(this) }
}

class AppContainer(application: Application) {
    private val apiService = SecssApiService(application)
    val tokenManager = TokenManager(application)
    val authRepository = AuthRepository(apiService)
    val vehicleRepository = VehicleRepository(apiService)
    val inputOutputRepository = InputOutputRepository(apiService)
    val quotaRepository = QuotaRepository(apiService)
<<<<<<< HEAD
=======
    val pqrsRepository = PqrsRepository(apiService)
    val reportRepository = ReportRepository(apiService)
    val userRepository = UserRepository(apiService)
>>>>>>> ad1521a5686839b1b313650d4ffd2fda4c649992
}

