package com.billsplitter.app

import android.app.Application

class BillSplitterApp : Application() {
    override fun onCreate() {
        super.onCreate()
        startAppKoin(this)
    }
}
