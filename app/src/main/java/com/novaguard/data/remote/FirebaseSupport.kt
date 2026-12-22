package com.novaguard.data.remote

import android.content.Context
import android.content.SharedPreferences
import com.google.firebase.FirebaseApp
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthException
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.novaguard.domain.model.PairingFailure
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.tasks.await

/** Names shared with the child app. Both apps must use exactly these collections and fields. */
object Protocol {
    const val PAIRINGS = "pairings"
    const val LINKS = "links"
    const val CONFIG = "config"
    const val STATE = "state"
    const val EVENTS = "events"
    const val APPS = "apps"
    const val DOC_LIMITS = "limits"
    const val DOC_DEVICE = "device"
    const val DOC_LIMITS_ACK = "limitsAck"
    const val STATUS_WAITING = "waiting"
    const val STATUS_PAIRED = "paired"
}

/** Firebase access that never crashes when the project is not configured. */
class FirebaseSupport(private val context: Context) {

    val isConfigured: Boolean
        get() = FirebaseApp.getApps(context).isNotEmpty()

    val db: FirebaseFirestore get() = FirebaseFirestore.getInstance()
    private val auth: FirebaseAuth get() = FirebaseAuth.getInstance()

    suspend fun ensureSignedIn(): String {
        auth.currentUser?.uid?.let { return it }
        val result = auth.signInAnonymously().await()
        return result.user?.uid ?: throw IllegalStateException("Anonymous sign-in returned no user.")
    }

    /** Turns a Firebase exception into a pairing failure type and a message that says what to fix. */
    fun describe(e: Throwable): Pair<PairingFailure, String> {
        val raw = e.message.orEmpty()
        val code = (e as? FirebaseAuthException)?.errorCode
            ?: (e as? FirebaseFirestoreException)?.code?.name
        val detail = "(${e.javaClass.simpleName}${if (code != null) ": $code" else ""})"
        return when {
            raw.contains("CONFIGURATION_NOT_FOUND") ->
                PairingFailure.UNKNOWN to ("Firebase Authentication is not set up yet. In the Firebase " +
                    "console open Build > Authentication > Get started, then enable Anonymous sign-in. $detail")
            raw.contains("ADMIN_ONLY_OPERATION") || code == "ERROR_OPERATION_NOT_ALLOWED" ->
                PairingFailure.UNKNOWN to ("Anonymous sign-in is turned off. In the Firebase console open " +
                    "Build > Authentication > Sign-in method and enable Anonymous. $detail")
            raw.contains("API key not valid") || raw.contains("API_KEY") ->
                PairingFailure.UNKNOWN to ("google-services.json does not match this app. Download it again " +
                    "for the package com.novaguard.controlpanel. $detail")
            e is FirebaseFirestoreException && e.code == FirebaseFirestoreException.Code.NOT_FOUND ->
                PairingFailure.UNKNOWN to ("The Firestore database does not exist yet. Create it in the " +
                    "Firebase console under Build > Firestore Database. $detail")
            e is FirebaseFirestoreException && e.code == FirebaseFirestoreException.Code.PERMISSION_DENIED ->
                PairingFailure.UNKNOWN to ("The server refused the request. Publish the rules from " +
                    "firestore.rules in the Firebase console. $detail")
            e is FirebaseFirestoreException && e.code == FirebaseFirestoreException.Code.UNAVAILABLE ->
                PairingFailure.NETWORK to "Could not reach the server. Check the internet connection. $detail"
            e is FirebaseNetworkException ->
                PairingFailure.NETWORK to "No internet connection. $detail"
            else -> PairingFailure.UNKNOWN to "${raw.ifBlank { "Something went wrong." }} $detail"
        }
    }

    companion object {
        const val NOT_CONFIGURED_MESSAGE =
            "The server is not set up yet: google-services.json is missing from this build. " +
                "Follow FIREBASE_SETUP.md, then build again."
    }
}

data class ParentLink(val sessionId: String, val childName: String)

/** Remembers which child this parent phone is paired with, and which events were already imported. */
class ParentLinkStore(context: Context) {

    private val sp: SharedPreferences =
        context.applicationContext.getSharedPreferences("nova_parent_link", Context.MODE_PRIVATE)

    private val _link = MutableStateFlow(read())
    val link: StateFlow<ParentLink?> = _link.asStateFlow()

    private fun read(): ParentLink? {
        val sid = sp.getString("session_id", null) ?: return null
        return ParentLink(sid, sp.getString("child_name", "") ?: "")
    }

    fun save(link: ParentLink) {
        sp.edit()
            .putString("session_id", link.sessionId)
            .putString("child_name", link.childName)
            .remove("imported_ids")
            .apply()
        _link.value = link
    }

    fun clear() {
        sp.edit().clear().apply()
        _link.value = null
    }

    /** Returns true the first time an event id is seen. Keeps the most recent 500 ids. */
    @Synchronized
    fun markImported(eventId: String): Boolean {
        val ids = (sp.getString("imported_ids", "") ?: "").split(',').filter { it.isNotEmpty() }.toMutableList()
        if (eventId in ids) return false
        ids += eventId
        val trimmed = if (ids.size > 500) ids.takeLast(500) else ids
        sp.edit().putString("imported_ids", trimmed.joinToString(",")).apply()
        return true
    }
}
