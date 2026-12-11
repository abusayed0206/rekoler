package com.chooloo.www.chooloolib.interactor.telecom

import android.Manifest
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.telecom.PhoneAccount
import android.telecom.TelecomManager
import android.telephony.TelephonyManager
import android.widget.Toast
import com.chooloo.www.chooloolib.R
import androidx.annotation.RequiresPermission
import com.chooloo.www.chooloolib.data.model.SimAccount
import com.chooloo.www.chooloolib.util.CallUtils
import com.chooloo.www.chooloolib.util.PhoneNumberUtils
import com.chooloo.www.chooloolib.util.baseobservable.BaseObservable
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class TelecomInteractorImpl @Inject constructor(
    private val telecomManager: TelecomManager,
    private val telephonyManager: TelephonyManager,
    @ApplicationContext private val context: Context
) : BaseObservable<TelecomInteractor.Listener>(), TelecomInteractor {
    private val SECRET_CODE_ACTION = "android.provider.Telephony.SECRET_CODE"

    override fun handleMmi(code: String): Boolean = try {
        telecomManager.handleMmi(code)
    } catch (_: SecurityException) {
        false
    }

    override fun handleSecretCode(code: String): Boolean {
        if (!PhoneNumberUtils.isSecretCode(code)) {
            return false
        }

        val secretCode: String = code.substring(4, code.length - 4)
        return try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                telephonyManager.sendDialerSpecialCode(secretCode)
            } else {
                val intent = Intent(SECRET_CODE_ACTION, Uri.parse("android_secret_code://$secretCode"))
                context.sendBroadcast(intent)
            }
            true
        } catch (_: SecurityException) {
            false
        }
    }

    override fun handleSpecialChars(code: String) = handleMmi(code) || handleSecretCode(code)

    @RequiresPermission(Manifest.permission.CALL_PHONE)
    override fun callVoicemail() {
        placeCall(Uri.fromParts(PhoneAccount.SCHEME_VOICEMAIL, "", null), Bundle())
    }

    @RequiresPermission(allOf = [Manifest.permission.READ_PHONE_STATE, Manifest.permission.CALL_PHONE])
    override fun callNumber(number: String, simAccount: SimAccount?) {
        val extras = Bundle()
        simAccount?.phoneAccountHandle?.let {
            extras.putParcelable(TelecomManager.EXTRA_PHONE_ACCOUNT_HANDLE, it)
        }
        placeCall(CallUtils.getCallURI(number), extras)
    }

    private fun placeCall(uri: Uri, extras: Bundle) {
        try {
            telecomManager.placeCall(uri, extras)
        } catch (_: SecurityException) {
            Toast.makeText(context, R.string.error_no_permissions_make_call, Toast.LENGTH_SHORT).show()
        }
    }
}
