package com.chooloo.www.koler.ui.main

import android.Manifest.permission.POST_NOTIFICATIONS
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.view.MotionEvent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.updatePadding
import androidx.viewpager2.adapter.FragmentStateAdapter
import androidx.viewpager2.widget.ViewPager2
import com.chooloo.www.chooloolib.R
import com.chooloo.www.chooloolib.interactor.permission.PermissionsInteractor
import com.chooloo.www.chooloolib.interactor.prompt.PromptsInteractor
import com.chooloo.www.chooloolib.interactor.screen.ScreensInteractor
import com.chooloo.www.chooloolib.ui.base.BaseActivity
import com.chooloo.www.chooloolib.ui.contacts.ContactsViewState
import com.chooloo.www.chooloolib.ui.dialer.DialerViewState
import com.chooloo.www.chooloolib.ui.recents.RecentsViewState
import com.chooloo.www.koler.databinding.MainBinding
import com.chooloo.www.koler.di.factory.fragment.FragmentFactory
import com.google.android.material.snackbar.Snackbar
import com.google.android.material.tabs.TabLayoutMediator
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject
import com.chooloo.www.chooloolib.di.factory.fragment.FragmentFactory as ChoolooFragmentFactory
import com.chooloo.www.koler.R as KolerR

@AndroidEntryPoint
class MainActivity : BaseActivity<MainViewState>() {
    override val contentView by lazy { binding.root }
    override val viewState: MainViewState by viewModels()

    private val _dialerViewState: DialerViewState by viewModels()
    private val recentsViewState: RecentsViewState by viewModels()
    private val contactsViewState: ContactsViewState by viewModels()
    private val binding by lazy { MainBinding.inflate(layoutInflater) }
    private val _fragments by lazy { listOf(_contactsFragment, _recentsFragment) }
    private val _recentsFragment by lazy { choolooFragmentFactory.getRecentsFragment() }
    private val _contactsFragment by lazy { choolooFragmentFactory.getContactsFragment() }
    private val requestNotifications =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) {}

    @Inject lateinit var permissions: PermissionsInteractor
    @Inject lateinit var prompts: PromptsInteractor
    @Inject lateinit var screens: ScreensInteractor
    @Inject lateinit var fragmentFactory: FragmentFactory
    @Inject lateinit var choolooFragmentFactory: ChoolooFragmentFactory


    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        // attach() resets to the default page; keep the user's tab across rotation and process death
        savedInstanceState?.getInt(KEY_PAGE, -1)?.takeIf { it >= 0 }?.let(viewState::onPageSelected)
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putInt(KEY_PAGE, binding.mainViewPager.currentItem)
    }

    override fun onSetup() {
        screens.disableKeyboard()

        ViewCompat.setOnApplyWindowInsetsListener(binding.root) { root, insets ->
            val bars = insets.getInsets(
                WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.displayCutout()
            )
            root.updatePadding(bars.left, bars.top, bars.right, bars.bottom)
            WindowInsetsCompat.CONSUMED
        }

        binding.apply {
            mainMenuButton.setOnClickListener {
                viewState.onMenuClick()
            }

            mainDialpadButton.setOnClickListener {
                viewState.onDialpadFabClick()
            }

            mainSearchBar.hint = getString(R.string.hint_search_items)
            mainSearchBar.editText?.minimumHeight = mainSearchBar.minimumHeight
            mainSearchBar.setOnTextChangedListener { st ->
                contactsViewState.onFilterChanged(st)
                recentsViewState.onFilterChanged(st)
            }

            mainViewPager.adapter = object : FragmentStateAdapter(this@MainActivity) {
                override fun getItemCount() = _fragments.size
                override fun createFragment(position: Int) = _fragments[position]
            }

            val tabTitles = intArrayOf(R.string.contacts, R.string.recents)
            TabLayoutMediator(mainTabs, mainViewPager) { tab, position ->
                tab.setText(tabTitles[position])
            }.attach()

            mainViewPager.registerOnPageChangeCallback(object : ViewPager2.OnPageChangeCallback() {
                override fun onPageSelected(position: Int) {
                    super.onPageSelected(position)
                    viewState.onPageSelected(position)
                }
            })
        }

        viewState.apply {
            currentPageIndex.observe(this@MainActivity) {
                binding.mainViewPager.currentItem = it
            }

            showMenuEvent.observe(this@MainActivity) { ev ->
                ev.ifNew?.let { prompts.showFragment(fragmentFactory.getSettingsFragment()) }
            }

            showDialerEvent.observe(this@MainActivity) { ev ->
                ev.ifNew?.let {
                    prompts.showFragment(choolooFragmentFactory.getDialerFragment())
                    _dialerViewState.onTextChanged(it)
                }
            }
        }

        if (intent.action in arrayOf(Intent.ACTION_DIAL, Intent.ACTION_VIEW)) {
            viewState.onViewIntent(intent)
        }
    }

    override fun onPostResume() {
        super.onPostResume()
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            intent.action != Intent.ACTION_MAIN ||
            !permissions.isDefaultDialer ||
            permissions.hasSelfPermission(POST_NOTIFICATIONS)
        ) return

        val onboarding = getSharedPreferences("onboarding", MODE_PRIVATE)
        if (onboarding.getBoolean(NOTIFICATION_OFFER_SHOWN, false)) return

        // Record the offer itself so dismissing it, or the system dialog, never triggers a retry.
        onboarding.edit().putBoolean(NOTIFICATION_OFFER_SHOWN, true).apply()
        Snackbar.make(binding.root, KolerR.string.notification_permission_offer, Snackbar.LENGTH_LONG)
            .setAnchorView(binding.mainDialpadButton)
            .setAction(KolerR.string.notification_permission_enable) {
                if (permissions.isDefaultDialer &&
                    !permissions.hasSelfPermission(POST_NOTIFICATIONS)
                ) {
                    requestNotifications.launch(POST_NOTIFICATIONS)
                }
            }
            .show()
    }


    override fun dispatchTouchEvent(event: MotionEvent): Boolean {
        screens.ignoreEditTextFocus(event)
        return super.dispatchTouchEvent(event)
    }

    private companion object {
        const val NOTIFICATION_OFFER_SHOWN = "notification_offer_shown"
        const val KEY_PAGE = "main_page"
    }
}
