package me.blog.korn123.easydiary.fragments

import android.annotation.SuppressLint
import android.content.Intent
import android.content.res.Configuration
import android.net.Uri
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import me.blog.korn123.easydiary.presentation.settings.components.SettingsBottomSpacer
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.text.font.FontFamily
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import me.blog.korn123.easydiary.R
import me.blog.korn123.easydiary.activities.SettingsActivity
import me.blog.korn123.easydiary.databinding.FragmentSettingsAppInfoBinding
import me.blog.korn123.easydiary.enums.Launcher
import me.blog.korn123.easydiary.extensions.applyBottomNavigationPadding
import me.blog.korn123.easydiary.extensions.config
import me.blog.korn123.easydiary.extensions.isFossFlavor
import me.blog.korn123.easydiary.extensions.makeToast
import me.blog.korn123.easydiary.extensions.openGooglePlayBy
import me.blog.korn123.easydiary.extensions.toggleLauncher
import me.blog.korn123.easydiary.extensions.updateFragmentUI
import me.blog.korn123.easydiary.helper.MarkdownConstants
import me.blog.korn123.easydiary.helper.TransitionHelper
import me.blog.korn123.easydiary.presentation.markdown.MarkDownViewerActivity
import me.blog.korn123.easydiary.presentation.settings.SettingsViewModel
import me.blog.korn123.easydiary.presentation.settings.components.SimpleCard
import me.blog.korn123.easydiary.presentation.settings.components.SwitchCard
import me.blog.korn123.easydiary.presentation.theme.AppTheme

class SettingsAppInfoFragment : Fragment() {
    /***************************************************************************************************
     *   global properties
     *
     ***************************************************************************************************/
    private lateinit var binding: FragmentSettingsAppInfoBinding
    private val settingsViewModel: SettingsViewModel by activityViewModels()

    /***************************************************************************************************
     *   override functions
     *
     ***************************************************************************************************/
    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?,
    ): View {
        binding = FragmentSettingsAppInfoBinding.inflate(layoutInflater)
        return binding.root
    }

    override fun onViewCreated(
        view: View,
        savedInstanceState: Bundle?,
    ) {
        super.onViewCreated(view, savedInstanceState)
        // The cards scroll under the translucent bottom navigation bar and stop above it at the end, the way the diary
        // reading body does; the scroll view keeps clipToPadding="false" for that.
        binding.root.applyBottomNavigationPadding()
        bindEvent()
        updateFragmentUI(binding.root)
        initPreference()

        binding.composeView.setContent {
            AppTheme {
                val configuration = LocalConfiguration.current
                FlowRow(
                    maxItemsInEachRow = if (configuration.orientation == Configuration.ORIENTATION_PORTRAIT) 1 else 2,
                    modifier = Modifier,
                ) {
                    val settingCardModifier =
                        Modifier
                            .fillMaxWidth()
                            .weight(1f)
                    val enableCardViewPolicy: Boolean by settingsViewModel.enableCardViewPolicy.collectAsState()
                    val fontSize: Float by settingsViewModel.fontSize.collectAsState()
                    val lineSpacingScaleFactor: Float by settingsViewModel.lineSpacingScaleFactor.collectAsState()
                    val fontFamily: FontFamily? by settingsViewModel.fontFamily.collectAsState()
                    val rateAppSettingSummary: String by settingsViewModel.rateAppSettingSummary.collectAsState()
                    val inviteSummary: String by settingsViewModel.inviteSummary.collectAsState()

                    SimpleCard(
                        title = getString(R.string.rate_app),
                        description = rateAppSettingSummary,
                        modifier = settingCardModifier,
                        enableCardViewPolicy = enableCardViewPolicy,
                        fontSize = fontSize,
                        fontFamily = fontFamily,
                        lineSpacingScaleFactor = lineSpacingScaleFactor,
                    ) {
                        if (requireActivity().isFossFlavor()) {
                            startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(getStoreUrl())))
                        } else {
                            requireActivity().openGooglePlayBy("me.blog.korn123.easydiary")
                        }
                    }

                    SimpleCard(
                        title = getString(R.string.invite_friends),
                        description = inviteSummary,
                        modifier = settingCardModifier,
                        enableCardViewPolicy = enableCardViewPolicy,
                        fontFamily = fontFamily,
                        lineSpacingScaleFactor = lineSpacingScaleFactor,
                    ) {
                        val text = String.format(getString(R.string.share_text), getString(R.string.app_name), getStoreUrl())
                        Intent().apply {
                            action = Intent.ACTION_SEND
                            putExtra(Intent.EXTRA_SUBJECT, getString(R.string.app_name))
                            putExtra(Intent.EXTRA_TEXT, text)
                            type = "text/plain"
                            startActivity(Intent.createChooser(this, getString(R.string.invite_via)))
                        }
                    }

                    SimpleCard(
                        title = getString(R.string.faq_title),
                        description = getString(R.string.faq_description),
                        modifier = settingCardModifier,
                        enableCardViewPolicy = enableCardViewPolicy,
                        fontFamily = fontFamily,
                        lineSpacingScaleFactor = lineSpacingScaleFactor,
                    ) {
                        TransitionHelper.startActivityWithTransition(
                            requireActivity(),
                            Intent(requireActivity(), MarkDownViewerActivity::class.java).apply {
                                putExtra(MarkdownConstants.OPEN_URL_INFO, getString(R.string.faq_url))
                                putExtra(MarkdownConstants.OPEN_URL_DESCRIPTION, getString(R.string.faq_title))
                                putExtra(MarkdownConstants.FORCE_APPEND_CODE_BLOCK, false)
                            },
                        )
                    }

                    SimpleCard(
                        title = getString(R.string.privacy_policy_title),
                        description = getString(R.string.privacy_policy_description),
                        modifier = settingCardModifier,
                        enableCardViewPolicy = enableCardViewPolicy,
                        fontFamily = fontFamily,
                        lineSpacingScaleFactor = lineSpacingScaleFactor,
                    ) {
                        TransitionHelper.startActivityWithTransition(
                            requireActivity(),
                            Intent(requireActivity(), MarkDownViewerActivity::class.java).apply {
                                putExtra(MarkdownConstants.OPEN_URL_INFO, getString(R.string.privacy_policy_url))
                                putExtra(MarkdownConstants.OPEN_URL_DESCRIPTION, getString(R.string.privacy_policy_title))
                                putExtra(MarkdownConstants.FORCE_APPEND_CODE_BLOCK, false)
                            },
                        )
                    }

                    var enableReleaseNotesAfterUpdate by remember { mutableStateOf(!requireContext().config.avoidWhatsNew) }
                    SwitchCard(
                        title = getString(R.string.release_notes_auto_show_title),
                        description = getString(R.string.release_notes_auto_show_summary),
                        modifier = settingCardModifier,
                        isOn = enableReleaseNotesAfterUpdate,
                        enableCardViewPolicy = enableCardViewPolicy,
                        fontSize = fontSize,
                        fontFamily = fontFamily,
                        lineSpacingScaleFactor = lineSpacingScaleFactor,
                    ) {
                        requireActivity().run {
                            enableReleaseNotesAfterUpdate = enableReleaseNotesAfterUpdate.not()
                            config.avoidWhatsNew = !enableReleaseNotesAfterUpdate
                        }
                    }

                    SimpleCard(
                        title = getString(R.string.release_notes_title),
                        description = getString(R.string.release_notes_summary),
                        modifier = settingCardModifier,
                        enableCardViewPolicy = enableCardViewPolicy,
                        fontFamily = fontFamily,
                        lineSpacingScaleFactor = lineSpacingScaleFactor,
                    ) {
                        (requireActivity() as SettingsActivity).checkWhatsNewDialog(false)
                    }

                    SimpleCard(
                        title = getString(R.string.preferences_information_licenses),
                        description = getString(R.string.preferences_information_licenses_summary),
                        modifier = settingCardModifier,
                        enableCardViewPolicy = enableCardViewPolicy,
                        fontFamily = fontFamily,
                        lineSpacingScaleFactor = lineSpacingScaleFactor,
                        onLongClick = {
                            requireActivity().run {
                                when (config.enableDebugMode) {
                                    true -> {
                                        config.enableDebugMode = false

                                        makeToast("Debug console is disabled.")
                                        toggleLauncher(Launcher.EASY_DIARY)
                                    }

                                    false -> {
                                        config.enableDebugMode = true
                                        makeToast("Debug console is enabled.")
                                        toggleLauncher(Launcher.DEBUG)
                                    }
                                }
                                true
                            }
                        },
                    ) {
                        TransitionHelper.startActivityWithTransition(
                            requireActivity(),
                            Intent(requireActivity(), MarkDownViewerActivity::class.java).apply {
                                putExtra(
                                    MarkdownConstants.OPEN_URL_INFO,
                                    "https://raw.githubusercontent.com/hanjoongcho/aaf-easydiary/master/THIRDPARTY.md",
                                )
                                putExtra(MarkdownConstants.OPEN_URL_DESCRIPTION, getString(R.string.preferences_information_licenses))
                                putExtra(MarkdownConstants.FORCE_APPEND_CODE_BLOCK, false)
                            },
                        )
                    }

                    SettingsBottomSpacer()
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        updateFragmentUI(binding.root)
        initPreference()
    }

    /***************************************************************************************************
     *   etc functions
     *
     ***************************************************************************************************/
    private fun bindEvent() {
        setupInvite()
    }

    private fun initPreference() {}

    @SuppressLint("StringFormatInvalid")
    private fun setupInvite() {
        settingsViewModel.setInviteSummary(String.format(getString(R.string.invite_friends_summary), getString(R.string.app_name)))
    }

    private fun getStoreUrl(): String =
        if (requireActivity().isFossFlavor()) {
            "https://f-droid.org/packages/${requireActivity().packageName}/"
        } else {
            "https://play.google.com/store/apps/details?id=${requireActivity().packageName}"
        }
}
