package com.arrowrush.game.data

import android.app.Activity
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
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Source
import java.util.concurrent.Executor

/** Google sign-in and cloud save (Firestore users/{uid}). Playing without sign-in still works. */
object CloudSync {
    var canApply: () -> Boolean = { true }
    var onChanged: (() -> Unit)? = null
    private var appContext: Context? = null

    private fun doc() = FirebaseAuth.getInstance().currentUser?.let {
        FirebaseFirestore.getInstance().collection("users").document(it.uid)
    }

    fun label(): String {
        val user = FirebaseAuth.getInstance().currentUser ?: return "Sign in with Google"
        return "Sign out (" + (user.email ?: "Google") + ")"
    }

    fun toggle(activity: Activity) {
        if (FirebaseAuth.getInstance().currentUser == null) {
            signIn(activity)
        } else {
            push()
            FirebaseAuth.getInstance().signOut()
            onChanged?.invoke()
        }
    }

    private fun signIn(activity: Activity) {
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
                        val token = GoogleIdTokenCredential.createFrom(c.data).idToken
                        FirebaseAuth.getInstance()
                            .signInWithCredential(GoogleAuthProvider.getCredential(token, null))
                            .addOnSuccessListener {
                                toast(activity, "Signed in")
                                onChanged?.invoke()
                                sync(activity)
                            }
                            .addOnFailureListener { toast(activity, "Sign in failed: " + it.message) }
                    } else {
                        toast(activity, "Sign in failed")
                    }
                }

                override fun onError(e: GetCredentialException) {
                    toast(activity, "Sign in failed: " + e.message)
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
    fun push() {
        val ref = doc() ?: return
        val local = GameData.capture()
        val json = GameDataJson.toJson(local)
        FirebaseFirestore.getInstance().runTransaction<Boolean> { tx ->
            val cloud = tx.get(ref).getString("save")?.let { GameDataJson.fromJson(it) }
            if (cloud == null || !ahead(cloud, local)) {
                tx.set(ref, mapOf("save" to json, "updatedAt" to System.currentTimeMillis()))
            }
            true
        }
    }
}
