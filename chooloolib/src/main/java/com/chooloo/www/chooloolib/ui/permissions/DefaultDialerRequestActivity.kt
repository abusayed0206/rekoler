package com.chooloo.www.chooloolib.ui.permissions

import android.app.role.RoleManager
import android.content.ActivityNotFoundException
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.telecom.TelecomManager
import android.view.View
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import com.chooloo.www.chooloolib.interactor.permission.PermissionsInteractor
import com.chooloo.www.chooloolib.ui.base.BaseActivity
import com.chooloo.www.chooloolib.ui.base.BaseViewState
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

@AndroidEntryPoint
class DefaultDialerRequestActivity : BaseActivity<BaseViewState>() {
    override val contentView: View? = null
    override val viewState: BaseViewState by viewModels()

    @Inject lateinit var permissions: PermissionsInteractor

    private val requestDefaultDialer = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        finishRequest(result.resultCode == RESULT_OK)
    }


    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (savedInstanceState == null) {
            checkDefaultDialer()
        }
    }

    override fun onSetup() {}

    private fun finishRequest(granted: Boolean) {
        permissions.entryDefaultDialerResult(granted)
        finish()
    }


    private fun checkDefaultDialer() {
        if (permissions.isDefaultDialer) {
            finishRequest(true)
            return
        }

        val intent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            getSystemService(RoleManager::class.java)
                ?.takeIf { it.isRoleAvailable(RoleManager.ROLE_DIALER) }
                ?.createRequestRoleIntent(RoleManager.ROLE_DIALER)
        } else {
            Intent(TelecomManager.ACTION_CHANGE_DEFAULT_DIALER).putExtra(
                TelecomManager.EXTRA_CHANGE_DEFAULT_DIALER_PACKAGE_NAME,
                packageName
            )
        }
        if (intent == null) {
            finishRequest(false)
            return
        }
        try {
            requestDefaultDialer.launch(intent)
        } catch (_: ActivityNotFoundException) {
            finishRequest(false)
        } catch (_: SecurityException) {
            finishRequest(false)
        }
    }
}
