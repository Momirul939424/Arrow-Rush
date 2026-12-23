package com.arrowrush.game.data

import android.app.Activity
import android.app.AlertDialog
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.os.CancellationSignal
import android.os.Handler
import android.os.Looper
import android.widget.Toast
import androidx.credentials.CredentialManager
import androidx.credentials.CredentialManagerCallback
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.GetCredentialResponse
import androidx.credentials.exceptions.GetCredentialException
import com.arrowrush.game.R
import com.arrowrush.game.util.SoundManager
import com.google.android.gms.tasks.Task
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Source
import java.security.MessageDigest
import java.util.concurrent.Executor

/** Google sign-in and cloud save (Firestore users/{uid}). Playing without sign-in still works. */
object CloudSync {
    var canApply: () -> Boolean = { true }
    var onChanged: (() -> Unit)? = null
    private var appContext: Context? = null

    private fun doc() = FirebaseAuth.getInstance().currentUser?.let {
        FirebaseFirestore.getInstance().collection("users").document(it.uid)
    }

    /** True while the account is being deleted, so nothing gets uploaded again. */
    private var deleting = false

    fun label(): String =
        if (FirebaseAuth.getInstance().currentUser == null) "Save Your Progress"
        else "Save Your Progress \u2713"

    /** Short public id made from the Firebase uid: the same on every phone. */
    private fun gameId(uid: String): String {
        val hash = MessageDigest.getInstance("SHA-256").digest(uid.toByteArray())
        return "AR-" + hash.take(4).joinToString("") { "%02X".format(it.toInt() and 0xFF) }
    }

    fun gameIdSuffix(): String {
        val user = FirebaseAuth.getInstance().currentUser ?: return ""
        return "  \u2022  ID: " + gameId(user.uid)
    }

    fun toggle(activity: Activity) {
        if (FirebaseAuth.getInstance().currentUser == null) signIn(activity)
        else accountDialog(activity)
    }

    private fun accountDialog(activity: Activity) {
        val user = FirebaseAuth.getInstance().currentUser ?: return
        val id = gameId(user.uid)
        AlertDialog.Builder(activity)
            .setTitle("Game ID: " + id)
            .setItems(arrayOf("Copy Game ID", "Sign out", "Delete account")) { _, which ->
                when (which) {
                    0 -> {
                        val cb = activity.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                        cb.setPrimaryClip(ClipData.newPlainText("Game ID", id))
                        toast(activity, "Copied")
                    }
                    1 -> signOut()
                    2 -> confirmDelete(activity)
                }
            }
            .show()
    }

    private fun signOut() {
        val done = {
            FirebaseAuth.getInstance().signOut()
            onChanged?.invoke()
            Unit
        }
        val task = push()
        if (task == null) done() else task.addOnCompleteListener { done() }
    }

    private fun confirmDelete(activity: Activity) {
        AlertDialog.Builder(activity)
            .setTitle("Delete account?")
            .setMessage("Your account and cloud save will be deleted forever. " +
                "All levels and coins will be erased. You will be asked to choose your Google account again.")
            .setPositiveButton("Delete") { _, _ -> deleteAccount(activity) }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun deleteAccount(activity: Activity) {
        val user = FirebaseAuth.getInstance().currentUser ?: return
        val ref = doc() ?: return
        deleting = true
        val fail = { msg: String? ->
            deleting = false
            toast(activity, "Delete failed: " + msg)
        }
        googleToken(activity, fail) { token ->
            user.reauthenticate(GoogleAuthProvider.getCredential(token, null))
                .addOnFailureListener { fail(it.message) }
                .addOnSuccessListener {
                    ref.delete()
                        .addOnFailureListener { e -> fail(e.message) }
                        .addOnSuccessListener {
                            user.delete()
                                .addOnFailureListener { e -> fail(e.message) }
                                .addOnSuccessListener {
                                    deleting = false
                                    resetAfterDelete(activity)
                                    onChanged?.invoke()
                                }
                        }
                }
        }
    }

    private fun signIn(activity: Activity) {
        val fail = { msg: String? -> toast(activity, "Sign in failed: " + msg) }
        googleToken(activity, fail) { token ->
            FirebaseAuth.getInstance()
                .signInWithCredential(GoogleAuthProvider.getCredential(token, null))
                .addOnSuccessListener {
                    toast(activity, "Signed in")
                    onChanged?.invoke()
                    sync(activity)
                }
                .addOnFailureListener { fail(it.message) }
        }
    }

    /** Shows the Google account chooser and returns the ID token. */
    private fun googleToken(activity: Activity, fail: (String?) -> Unit, ok: (String) -> Unit) {
        val option = GetSignInWithGoogleOption
            .Builder(activity.getString(R.string.default_web_client_id)).build()
        val request = GetCredentialRequest.Builder().addCredentialOption(option).build()
        val main = Handler(Looper.getMainLooper())
        CredentialManager.create(activity).getCredentialAsync(
            activity, request, CancellationSignal(), Executor { main.post(it) },
            object : CredentialManagerCallback<GetCredentialResponse, GetCredentialException> {
                override fun onResult(result: GetCredentialResponse) {
                    val c = result.credential
                    if (c is CustomCredential &&
                        c.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                        ok(GoogleIdTokenCredential.createFrom(c.data).idToken)
                    } else {
                        fail("unknown credential")
                    }
                }

                override fun onError(e: GetCredentialException) {
                    fail(e.message?.toString())
                }
            })
    }

    private fun toast(context: Context, msg: String) {
        Toast.makeText(context.applicationContext, msg, Toast.LENGTH_LONG).show()
    }

    /** True if [a] has more progress than [b]. */
    private fun ahead(a: GameData, b: GameData): Boolean =
        a.currentLevel > b.currentLevel ||
            (a.currentLevel == b.currentLevel && a.totalScore > b.totalScore)

    /** Called at start and after sign-in: takes the cloud save if it is further ahead. */
    fun sync(context: Context) {
        val app = context.applicationContext
        appContext = app
        val ref = doc() ?: return
        ref.get(Source.SERVER)
            .addOnSuccessListener { snap ->
                val cloud = snap.getString("save")?.let { GameDataJson.fromJson(it) }
                if (cloud != null && ahead(cloud, GameData.capture())) {
                    if (canApply()) {
                        GameData.apply(cloud)
                        Storage.save(app)
                        SoundManager.refreshMusic()
                        toast(app, "Progress restored")
                        onChanged?.invoke()
                    }
                } else {
                    push()
                }
            }
            .addOnFailureListener { toast(app, "Cloud sync failed: " + it.message) }
    }

    /** Uploads the local save, but never over a cloud save that is further ahead. */
    fun push(): Task<Boolean>? {
        if (deleting) return null
        val user = FirebaseAuth.getInstance().currentUser ?: return null
        val ref = doc() ?: return null
        val local = GameData.capture()
        val json = GameDataJson.toJson(local)
        return FirebaseFirestore.getInstance().runTransaction<Boolean> { tx ->
            val cloud = tx.get(ref).getString("save")?.let { GameDataJson.fromJson(it) }
            if (cloud == null || !ahead(cloud, local)) {
                tx.set(ref, mapOf("save" to json, "gameId" to gameId(user.uid),
                    "updatedAt" to System.currentTimeMillis()))
            }
            true
        }
    }
}

private fun resetAfterDelete(activity: Activity) {
    val old = GameData.capture()
    val fresh = GameData()
    fresh.soundOn = old.soundOn
    fresh.vibrationOn = old.vibrationOn
    fresh.musicOn = old.musicOn
    fresh.voiceOn = old.voiceOn
    fresh.guideline = old.guideline
    fresh.themeIndex = old.themeIndex
    GameData.apply(fresh)
    Storage.save(activity.applicationContext)
    AlertDialog.Builder(activity)
        .setTitle("Account deleted")
        .setMessage("Your account, cloud save and game progress have been deleted.")
        .setPositiveButton("OK", null)
        .show()
}
