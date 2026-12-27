package com.example.data.cloud

import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import org.json.JSONArray
import org.json.JSONObject

enum class OperationType(val value: String) {
    CREATE("create"),
    UPDATE("update"),
    DELETE("delete"),
    LIST("list"),
    GET("get"),
    WRITE("write"),
}

fun handleFirestoreError(
    exception: Throwable,
    operationType: OperationType,
    path: String?
): String {
    val causes = generateSequence(exception) { it.cause }
    val rootError = causes.firstOrNull { it is FirebaseFirestoreException }
        ?: causes.firstOrNull { it !is CancellationException }
        ?: exception

    val currentUser = try {
        Firebase.auth.currentUser
    } catch (_: Throwable) {
        null
    }

    val providerInfoList = currentUser?.providerData?.map { provider ->
        JSONObject().apply {
            put("providerId", provider.providerId)
            put("email", provider.email)
        }
    } ?: emptyList()

    val authInfoJson = JSONObject().apply {
        put("userId", currentUser?.uid)
        put("email", currentUser?.email)
        put("emailVerified", currentUser?.isEmailVerified)
        put("tenantId", currentUser?.tenantId)
        put("providerInfo", JSONArray(providerInfoList))
    }

    val errorInfoJson = JSONObject().apply {
        put("error", rootError.message ?: rootError.toString())
        put("operationType", operationType.value)
        put("path", path)
        put("authInfo", authInfoJson)
    }

    val jsonString = errorInfoJson.toString()
    Log.e("FirestoreError", "Firestore Error: $jsonString")
    return jsonString
}

fun friendlyCloudErrorAr(exception: Throwable): String {
    val msg = exception.message.orEmpty()
    return when {
        msg.contains("PERMISSION_DENIED", ignoreCase = true) ||
            msg.contains("permission", ignoreCase = true) ->
            "ليس لديك صلاحية تنفيذ هذا الإجراء حالياً"
        msg.contains("UNAVAILABLE", ignoreCase = true) ||
            msg.contains("network", ignoreCase = true) ->
            "لا يوجد اتصال بالإنترنت، سيتم المحاولة عند عودة الشبكة"
        msg.contains("ALREADY_RESERVED", ignoreCase = true) ->
            "هذا الجزء تم حجزه بالفعل من عضو آخر ولا يمكن التعديل عليه"
        msg.contains("NOT_OWNER", ignoreCase = true) ->
            "هذا الجزء محجوز لعضو آخر، صاحبه فقط يمكنه قراءته وإنهاؤه"
        msg.contains("ALREADY_COMPLETED", ignoreCase = true) ->
            "هذا الجزء مكتمل ومغلق نهائياً ولا يمكن التعديل عليه"
        msg.contains("Quota exceeded", ignoreCase = true) ->
            "تم تجاوز حد الاستخدام اليومي لقاعدة البيانات السحابية"
        else -> "حدث خطأ أثناء الاتصال بالسحابة، حاول مرة أخرى"
    }
}
