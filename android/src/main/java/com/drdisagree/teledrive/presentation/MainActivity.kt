package com.drdisagree.teledrive.presentation

import android.content.Intent
import android.content.res.Configuration
import android.graphics.Color
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.BackEventCompat
import androidx.activity.OnBackPressedCallback
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.toArgb
import androidx.core.content.IntentCompat
import androidx.core.graphics.drawable.toDrawable
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.drdisagree.teledrive.core.common.AppNotifications
import com.drdisagree.teledrive.core.files.PendingShare
import com.drdisagree.teledrive.core.media.PipController
import com.drdisagree.teledrive.domain.repository.SettingsRepository
import com.drdisagree.teledrive.presentation.platform.LauncherIconSwitcher
import com.drdisagree.teledrive.presentation.platform.ProvidePlatformActions
import com.drdisagree.teledrive.presentation.platform.ProvideTvFocus
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.koin.android.ext.android.inject

/** BiometricPrompt requires a FragmentActivity. */
class MainActivity : FragmentActivity() {

    private val settingsRepository: SettingsRepository by inject()
    private val pipController: PipController by inject()

    /** Drives the open/exit animation of the whole app surface. */
    private val contentVisible = mutableStateOf(false)

    /** Predictive back progress (0..1) while the user drags the back gesture at the root. */
    private val backProgress = mutableFloatStateOf(0f)
    private var exiting = false

    /**
     * Registered before any Compose or navigation handler, so it only runs when nothing inside
     * the app wants the back press, which is exactly when the app would leave. It plays a short
     * fade/scale out (following the predictive back gesture when there is one) and then hands
     * the press to the system so the usual leave behaviour is unchanged.
     */
    private val exitAnimationCallback = object : OnBackPressedCallback(true) {
        override fun handleOnBackProgressed(backEvent: BackEventCompat) {
            if (!exiting) backProgress.floatValue = backEvent.progress
        }

        override fun handleOnBackCancelled() {
            backProgress.floatValue = 0f
        }

        override fun handleOnBackPressed() {
            playExitThenLeave()
        }
    }

    private fun playExitThenLeave() {
        if (exiting) return
        exiting = true
        contentVisible.value = false
        lifecycleScope.launch {
            delay(EXIT_ANIMATION_MS.toLong())
            exitAnimationCallback.isEnabled = false
            onBackPressedDispatcher.onBackPressed()
            exitAnimationCallback.isEnabled = true
            exiting = false
            backProgress.floatValue = 0f
        }
    }

    override fun onRestart() {
        super.onRestart()
        // Coming back after leaving with back: replay the opening animation.
        if (!contentVisible.value) contentVisible.value = true
        backProgress.floatValue = 0f
    }

    @Composable
    private fun AnimatedAppSurface(content: @Composable () -> Unit) {
        val visible by contentVisible
        val progress by backProgress
        val reveal by animateFloatAsState(
            targetValue = if (visible) 1f else 0f,
            animationSpec = if (visible) {
                tween(OPEN_ANIMATION_MS, easing = EmphasizedDecelerate)
            } else {
                tween(EXIT_ANIMATION_MS, easing = EmphasizedAccelerate)
            },
            label = "appReveal"
        )
        LaunchedEffect(Unit) { contentVisible.value = true }
        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    val scale = (0.94f + 0.06f * reveal) * (1f - 0.08f * progress)
                    scaleX = scale
                    scaleY = scale
                    alpha = reveal
                }
        ) {
            content()
        }
    }



    /**
     * The launch theme can only name a static color, so the window is repainted with the theme's
     * color to hide the seam.
     */
    private fun applyWindowBackground() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return
        val nightMode = resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK
        val dark = nightMode == Configuration.UI_MODE_NIGHT_YES
        val scheme = if (dark) dynamicDarkColorScheme(this) else dynamicLightColorScheme(this)
        window.setBackgroundDrawable(scheme.background.toArgb().toDrawable())
    }

    private fun observeScreenshotProtection() {
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                settingsRepository.preferences
                    .map { it.appLockEnabled || it.blockScreenCapture }
                    .distinctUntilChanged()
                    .collect { locked ->
                        if (locked) {
                            window.setFlags(
                                WindowManager.LayoutParams.FLAG_SECURE,
                                WindowManager.LayoutParams.FLAG_SECURE
                            )
                        } else {
                            window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
                        }
                        pipController.setSecureWindow(locked)
                    }
            }
        }
    }

    private fun observeLauncherIcon() {
        lifecycleScope.launch {
            settingsRepository.preferences
                .map { it.launcherIcon }
                .distinctUntilChanged()
                .collect { icon ->
                    withContext(Dispatchers.IO) {
                        LauncherIconSwitcher.apply(applicationContext, icon)
                    }
                }
        }
    }

    override fun onUserLeaveHint() {
        super.onUserLeaveHint()
        pipController.enter(this)
    }

    override fun onPictureInPictureModeChanged(
        isInPictureInPictureMode: Boolean,
        newConfig: Configuration
    ) {
        super.onPictureInPictureModeChanged(isInPictureInPictureMode, newConfig)
        pipController.onModeChanged(isInPictureInPictureMode)
    }

    private val pendingShare: PendingShare by inject()

    private val destination = MutableStateFlow<String?>(null)

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleIntent(intent)
    }

    private fun handleIntent(intent: Intent?) {
        val shared = sharedUris(intent)
        val sharedText = intent?.takeIf { it.action == Intent.ACTION_SEND }
            ?.getStringExtra(Intent.EXTRA_TEXT)
        pendingShare.offer(shared.map { it.toString() })
        pendingShare.offerText(sharedText)
        destination.value = when {
            shared.isNotEmpty() -> AppNotifications.DESTINATION_FILES
            !sharedText.isNullOrBlank() -> AppNotifications.DESTINATION_NOTE
            else -> destinationOf(intent)
        }
    }

    private fun sharedUris(intent: Intent?): List<Uri> = when (intent?.action) {
        Intent.ACTION_SEND ->
            listOfNotNull(
                IntentCompat.getParcelableExtra(
                    intent,
                    Intent.EXTRA_STREAM,
                    Uri::class.java
                )
            )

        Intent.ACTION_SEND_MULTIPLE ->
            IntentCompat.getParcelableArrayListExtra(
                intent,
                Intent.EXTRA_STREAM,
                Uri::class.java
            ).orEmpty()

        else -> emptyList()
    }

    private fun destinationOf(intent: Intent?): String? = intent
        ?.takeIf { it.action == AppNotifications.ACTION_OPEN_DESTINATION }
        ?.getStringExtra(AppNotifications.EXTRA_DESTINATION)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT)
        )
        applyWindowBackground()
        observeScreenshotProtection()
        observeLauncherIcon()
        handleIntent(intent)
        onBackPressedDispatcher.addCallback(this, exitAnimationCallback)
        setContent {
            AnimatedAppSurface {
                ProvideTvFocus {
                    ProvidePlatformActions {
                        TeleDriveApp(
                            pendingShare = pendingShare,
                            notificationDestination = destination.collectAsStateWithLifecycle().value,
                            onDestinationHandled = { destination.value = null }
                        )
                    }
                }
            }
        }
    }

    private companion object {
        const val OPEN_ANIMATION_MS = 420
        const val EXIT_ANIMATION_MS = 200
        val EmphasizedDecelerate = CubicBezierEasing(0.05f, 0.7f, 0.1f, 1f)
        val EmphasizedAccelerate = CubicBezierEasing(0.3f, 0f, 0.8f, 0.15f)
    }
}
