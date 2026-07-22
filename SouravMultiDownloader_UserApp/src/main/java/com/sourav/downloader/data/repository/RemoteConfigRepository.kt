package com.sourav.downloader.data.repository

import com.google.firebase.firestore.FirebaseFirestore
import com.sourav.downloader.data.model.*
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow

class RemoteConfigRepository(
    private val firestore: FirebaseFirestore = FirebaseFirestore.getInstance()
) {

    fun observeConfigApp(): Flow<ConfigApp> = callbackFlow {
        val listener = firestore.collection("config").document("app")
            .addSnapshotListener { snapshot, error ->
                if (error != null) { close(error); return@addSnapshotListener }
                trySend(snapshot?.toObject(ConfigApp::class.java) ?: ConfigApp())
            }
        awaitClose { listener.remove() }
    }

    fun observeMaintenanceStatus(): Flow<MaintenanceStatus> = callbackFlow {
        val listener = firestore.collection("maintenance").document("status")
            .addSnapshotListener { snapshot, error ->
                if (error != null) { close(error); return@addSnapshotListener }
                trySend(snapshot?.toObject(MaintenanceStatus::class.java) ?: MaintenanceStatus())
            }
        awaitClose { listener.remove() }
    }

    fun observePopupCurrent(): Flow<PopupCurrent> = callbackFlow {
        val listener = firestore.collection("popup").document("current")
            .addSnapshotListener { snapshot, error ->
                if (error != null) { close(error); return@addSnapshotListener }
                trySend(snapshot?.toObject(PopupCurrent::class.java) ?: PopupCurrent())
            }
        awaitClose { listener.remove() }
    }

    fun observeUpdateLatest(): Flow<UpdateLatest> = callbackFlow {
        val listener = firestore.collection("update").document("latest")
            .addSnapshotListener { snapshot, error ->
                if (error != null) { close(error); return@addSnapshotListener }
                trySend(snapshot?.toObject(UpdateLatest::class.java) ?: UpdateLatest())
            }
        awaitClose { listener.remove() }
    }

    fun observeAdsSettings(): Flow<AdsSettings> = callbackFlow {
        val listener = firestore.collection("ads").document("settings")
            .addSnapshotListener { snapshot, error ->
                if (error != null) { close(error); return@addSnapshotListener }
                trySend(snapshot?.toObject(AdsSettings::class.java) ?: AdsSettings())
            }
        awaitClose { listener.remove() }
    }

    fun observeUserProfile(uid: String): Flow<UserProfile?> = callbackFlow {
        if (uid.isEmpty()) { trySend(null); awaitClose { }; return@callbackFlow }
        val listener = firestore.collection("users").document(uid)
            .addSnapshotListener { snapshot, error ->
                if (error != null) { close(error); return@addSnapshotListener }
                trySend(snapshot?.toObject(UserProfile::class.java))
            }
        awaitClose { listener.remove() }
    }
}
