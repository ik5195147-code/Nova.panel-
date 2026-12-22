package com.novaguard

import android.app.Application
import android.content.Context
import com.novaguard.data.local.DataStoreAppLimitsRepository
import com.novaguard.data.local.DataStoreNotificationRepository
import com.novaguard.data.local.novaDataStore
import com.novaguard.data.remote.FirebaseAppsCatalogRepository
import com.novaguard.data.remote.FirebaseDeviceStatusRepository
import com.novaguard.data.remote.FirebaseEventSync
import com.novaguard.data.remote.FirebasePairedLinkWatcher
import com.novaguard.data.remote.FirebasePairingRepository
import com.novaguard.data.remote.FirebaseSupport
import com.novaguard.data.remote.NoBackendAppsCatalogRepository
import com.novaguard.data.remote.NoBackendDeviceStatusRepository
import com.novaguard.data.remote.NoBackendPairingRepository
import com.novaguard.data.remote.ParentLinkStore
import com.novaguard.domain.repository.AppLimitsRepository
import com.novaguard.domain.repository.AppLimitsSyncService
import com.novaguard.domain.repository.AppsCatalogRepository
import com.novaguard.domain.repository.DeviceStatusRepository
import com.novaguard.domain.repository.InteractionService
import com.novaguard.domain.repository.NotificationRepository
import com.novaguard.domain.repository.PairingRepository
import com.novaguard.services.FirebaseAppLimitsSyncService
import com.novaguard.services.NoBackendAppLimitsSyncService
import com.novaguard.services.NoBackendInteractionService

/**
 * Manual dependency container. When google-services.json is part of the build, the real Firebase
 * implementations connect this app to the child app. Without it, the honest NoBackend stubs are
 * used and the app says that no server is configured.
 */
class AppContainer(context: Context) {
    private val appContext = context.applicationContext

    val appLimitsRepository: AppLimitsRepository =
        DataStoreAppLimitsRepository(appContext.novaDataStore)
    val notificationRepository: NotificationRepository =
        DataStoreNotificationRepository(appContext.novaDataStore)

    private val firebase = FirebaseSupport(appContext)
    private val linkStore = ParentLinkStore(appContext)
    private val firebaseReady = firebase.isConfigured

    val deviceStatusRepository: DeviceStatusRepository =
        if (firebaseReady) FirebaseDeviceStatusRepository(firebase, linkStore)
        else NoBackendDeviceStatusRepository()
    val pairingRepository: PairingRepository =
        if (firebaseReady) FirebasePairingRepository(firebase, linkStore)
        else NoBackendPairingRepository()
    val appLimitsSyncService: AppLimitsSyncService =
        if (firebaseReady) FirebaseAppLimitsSyncService(firebase, linkStore)
        else NoBackendAppLimitsSyncService()
    val appsCatalogRepository: AppsCatalogRepository =
        if (firebaseReady) FirebaseAppsCatalogRepository(firebase, linkStore)
        else NoBackendAppsCatalogRepository()
    val interactionService: InteractionService = NoBackendInteractionService()

    init {
        if (firebaseReady) {
            FirebasePairedLinkWatcher(firebase, linkStore).start()
            FirebaseEventSync(firebase, linkStore, notificationRepository).start()
        }
    }
}

class NovaGuardApp : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }
}
