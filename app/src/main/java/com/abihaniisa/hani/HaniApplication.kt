package com.abihaniisa.hani

import android.app.Application
import com.abihaniisa.hani.data.local.HaniDatabase
import com.abihaniisa.hani.data.repository.HaniRepository

class HaniApplication : Application() {
    val database by lazy { HaniDatabase.getInstance(this) }
    val repository by lazy { HaniRepository(database) }
}
