package com.example.btvn1tuan4

import android.content.Context
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.GetCredentialRequest
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.firebase.auth.*
import com.google.firebase.database.*
import com.google.firebase.messaging.FirebaseMessaging
import kotlinx.coroutines.tasks.await

// ---------- Authentication ----------
object AuthRepo {
    val auth: FirebaseAuth = FirebaseAuth.getInstance()

    suspend fun email(email: String, pass: String, signUp: Boolean) {
        if (signUp) auth.createUserWithEmailAndPassword(email, pass).await()
        else auth.signInWithEmailAndPassword(email, pass).await()
    }

    suspend fun google(context: Context) {
        val option = GetSignInWithGoogleOption.Builder(context.getString(R.string.default_web_client_id)).build()
        val request = GetCredentialRequest.Builder().addCredentialOption(option).build()
        val result = CredentialManager.create(context).getCredential(context, request)
        val idToken = GoogleIdTokenCredential.createFrom(result.credential.data).idToken
        auth.signInWithCredential(GoogleAuthProvider.getCredential(idToken, null)).await()
    }

    suspend fun signOut(context: Context) {
        runCatching { CredentialManager.create(context).clearCredentialState(ClearCredentialStateRequest()) }
        auth.signOut()
    }
}

val FirebaseUser.name: String get() = displayName?.takeIf { it.isNotBlank() } ?: email.orEmpty()

fun Exception.toMessage(): String = when (this) {
    is IllegalArgumentException -> "Vui lòng nhập email và mật khẩu"
    is FirebaseAuthWeakPasswordException -> "Mật khẩu tối thiểu 6 ký tự"
    is FirebaseAuthUserCollisionException -> "Email này đã được đăng ký"
    is FirebaseAuthInvalidUserException, is FirebaseAuthInvalidCredentialsException -> "Email hoặc mật khẩu không đúng"
    else -> localizedMessage ?: "Đăng nhập thất bại"
}

// ---------- Realtime Database: users/{uid}/tasks ----------
data class Sub(var title: String = "", var done: Boolean = false)

/** Công việc. Giá trị mặc định giúp đọc được cả dữ liệu cũ thiếu trường. */
data class Todo(
    var id: String = "",
    var title: String = "",
    var note: String = "",
    var category: String = "study",   // study | life
    var date: String = "",            // yyyy-MM-dd
    var time: String = "",            // HH:mm
    var priority: String = "medium",  // low | medium | high
    var remind: Boolean = true,
    var done: Boolean = false,
    var subtasks: List<Sub> = emptyList()
)

class TodoRepo(private val uid: String) {
    private val ref = FirebaseDatabase.getInstance().getReference("users/$uid/tasks")

    /** Lắng nghe realtime (đã sắp xếp theo ngày, giờ); trả về hàm để huỷ lắng nghe. */
    fun listen(onChange: (List<Todo>) -> Unit, onError: (String) -> Unit): () -> Unit {
        val listener = object : ValueEventListener {
            override fun onDataChange(s: DataSnapshot) = onChange(
                s.children
                    .mapNotNull { c -> runCatching { c.getValue(Todo::class.java) }.getOrNull()?.also { it.id = c.key.orEmpty() } }
                    .sortedWith(compareBy({ it.date }, { it.time }))
            )
            override fun onCancelled(e: DatabaseError) = onError(e.message)
        }
        ref.addValueEventListener(listener)
        return { ref.removeEventListener(listener) }
    }

    /** Thêm mới (id rỗng) hoặc ghi đè công việc đã có. */
    fun save(todo: Todo) {
        val id = todo.id.ifBlank { ref.push().key.orEmpty() }
        ref.child(id).setValue(todo.copy(id = id))
    }

    fun delete(id: String) {
        ref.child(id).removeValue()
    }

    /** Lưu FCM token để gửi thông báo đến đúng thiết bị. */
    fun saveFcmToken() {
        FirebaseMessaging.getInstance().token.addOnSuccessListener {
            FirebaseDatabase.getInstance().getReference("users/$uid/fcmToken").setValue(it)
        }
    }
}
