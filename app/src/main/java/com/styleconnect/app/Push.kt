package com.styleconnect.app

import com.google.firebase.messaging.FirebaseMessagingService

/** Receives the device token. Notifications themselves are shown by the system. */
class Push : FirebaseMessagingService() {
    override fun onNewToken(token: String) {
        Repo.newToken(token)
    }
}
