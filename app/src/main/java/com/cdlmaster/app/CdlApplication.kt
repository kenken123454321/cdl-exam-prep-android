package com.cdlmaster.app

import android.app.Application
import com.cdlmaster.app.data.loader.AssetContentLoader
import com.cdlmaster.app.data.repository.CdlRepository
import com.cdlmaster.app.data.store.DataStoreProgressStorage

class CdlApplication : Application() {
    val repository: CdlRepository by lazy {
        val loader = AssetContentLoader(assets)
        val bundles = loader.loadAllBundles()
        val serviceMatrix = loader.loadServiceMatrix()
        CdlRepository(
            bundles = bundles,
            storage = DataStoreProgressStorage(applicationContext),
            serviceMatrix = serviceMatrix
        )
    }
}
