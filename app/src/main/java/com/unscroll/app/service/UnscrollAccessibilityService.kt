package com.unscroll.app.service

import android.accessibilityservice.AccessibilityService
import android.content.Intent
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.util.Log
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import com.unscroll.app.data.model.TargetApp
import com.unscroll.app.data.repository.SettingsRepository
import com.unscroll.app.data.repository.StatsRepository

/**
 * Native Android Accessibility Service that checks selected view IDs for Instagram Reels
 * and YouTube Shorts. TikTok automatic detection is intentionally disabled until reliable
 * feed-specific identifiers can be verified.
 *
 * PRIVACY NOTES:
 * - Feed detection is processed locally on the device.
 * - Recognized password and text-input nodes are skipped.
 * - The service receives selected window events to detect when the user leaves a monitored app.
 * - For non-target apps it reads only the event package name, then returns without inspecting the UI tree.
 * - It inspects selected view IDs only inside Instagram and YouTube.
 */
class UnscrollAccessibilityService : AccessibilityService() {

    companion object {
        private const val TAG = "UnscrollService"
        @Volatile
        var isServiceRunning: Boolean = false
            private set
    }

    private var activeTargetPackage: String? = null
    private var isFeedCurrentlyIntercepted = false
    private lateinit var settingsRepository: SettingsRepository
    private lateinit var statsRepository: StatsRepository
    private val mainHandler = Handler(Looper.getMainLooper())

    override fun onCreate() {
        super.onCreate()
        settingsRepository = SettingsRepository(applicationContext)
        statsRepository = StatsRepository(applicationContext)
    }

    override fun onServiceConnected() {
        super.onServiceConnected()
        isServiceRunning = true
        activeTargetPackage = null
        isFeedCurrentlyIntercepted = false
        Log.i(TAG, "UNSCROLL Accessibility Service Connected")
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (event == null || !isServiceRunning) return

        if (event.eventType != AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED &&
            event.eventType != AccessibilityEvent.TYPE_WINDOW_CONTENT_CHANGED &&
            event.eventType != AccessibilityEvent.TYPE_VIEW_SCROLLED
        ) return

        val packageName = event.packageName?.toString() ?: return
        val isTargetPackage = packageName == TargetApp.INSTAGRAM.packageName ||
            packageName == TargetApp.YOUTUBE.packageName

        if (isTargetPackage) {
            val appLabel = if (packageName == TargetApp.INSTAGRAM.packageName) "Instagram" else "YouTube"
            statsRepository.recordAccessibilityEvent(
                appLabel,
                AccessibilityEvent.eventTypeToString(event.eventType)
            )
        }

        // We now receive window events across apps so a Reels/Shorts session can end
        // when the user switches to another app. For every non-target app, inspect only
        // the package name and never request or traverse its accessibility window tree.
        // Ignore our own overlay/activity window so showing the pause screen does not
        // look like the user has left the monitored app.
        if (!isTargetPackage) {
            val isOurVisiblePauseOverlay = packageName == this.packageName &&
                (FocusOverlayService.overlayState == FocusOverlayService.OVERLAY_STATE_SHOWING ||
                    FocusOverlayService.overlayState == FocusOverlayService.OVERLAY_STATE_VISIBLE)
            val inputMethodPackage = Settings.Secure.getString(
                contentResolver,
                Settings.Secure.DEFAULT_INPUT_METHOD
            )?.substringBefore('/')
            val isInputMethodWindow = packageName == inputMethodPackage
            if (!isOurVisiblePauseOverlay && !isInputMethodWindow &&
                event.eventType == AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED
            ) {
                activeTargetPackage = null
                isFeedCurrentlyIntercepted = false
            }
            return
        }

        // Reload saved settings on entry to a target app window, not on every scroll event.
        if (event.eventType == AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) {
            settingsRepository.refreshProtectionConfigs()
        }
        val targetPackageChanged = packageName != activeTargetPackage
        if (targetPackageChanged) {
            activeTargetPackage = packageName.takeIf {
                it == TargetApp.INSTAGRAM.packageName || it == TargetApp.YOUTUBE.packageName
            }
            isFeedCurrentlyIntercepted = false
        }

        when (packageName) {
            TargetApp.INSTAGRAM.packageName -> {
                if (!settingsRepository.instagramConfig.value.isProtectionEnabled) {
                    isFeedCurrentlyIntercepted = false
                    return
                }

                val rootNode = try {
                    rootInActiveWindow
                } catch (e: Exception) {
                    null
                } ?: return // A temporary missing window root is not proof that the user left Reels.

                try {
                    inspectInstagram(rootNode, event)
                } catch (e: Exception) {
                    isFeedCurrentlyIntercepted = false
                    Log.e(TAG, "Instagram feed inspection failed safely", e)
                } finally {
                    try {
                        rootNode.recycle()
                    } catch (e: Exception) {
                        Log.w(TAG, "Unable to recycle Instagram accessibility root", e)
                    }
                }
            }

            TargetApp.YOUTUBE.packageName -> {
                if (!settingsRepository.youtubeConfig.value.isProtectionEnabled) {
                    isFeedCurrentlyIntercepted = false
                    return
                }

                val rootNode = try {
                    rootInActiveWindow
                } catch (e: Exception) {
                    null
                } ?: return // A temporary missing window root is not proof that the user left Reels.

                try {
                    inspectYouTube(rootNode, event)
                } catch (e: Exception) {
                    isFeedCurrentlyIntercepted = false
                    Log.e(TAG, "YouTube feed inspection failed safely", e)
                } finally {
                    try {
                        rootNode.recycle()
                    } catch (e: Exception) {
                        Log.w(TAG, "Unable to recycle YouTube accessibility root", e)
                    }
                }
            }

            TargetApp.TIKTOK.packageName, "com.ss.android.ugc.trill" -> {
                // TikTok feed-specific view identifiers have not been verified.
                // Do not intercept the whole app: that would block chats, profiles and settings too.
                return
            }
        }
    }

    private fun inspectInstagram(node: AccessibilityNodeInfo, event: AccessibilityEvent) {
        // Instagram changes its active accessibility source while opening and scrolling Reels.
        // Check the event source first, then the complete active window as a fallback.
        val isReelsActive = containsFeedIdentifier(
            node,
            event,
            listOf(
                "clips_viewer",
                "clips_viewer_container",
                "clips_video_container",
                "reel_viewer",
                "reel_viewer_container",
                "reel_player"
            )
        )
        if (isReelsActive && !isFeedCurrentlyIntercepted) {
            isFeedCurrentlyIntercepted = recordFeedEntry("Instagram Reels")
        } else if (!isReelsActive) {
            isFeedCurrentlyIntercepted = false
        }
    }

    private fun inspectYouTube(node: AccessibilityNodeInfo, event: AccessibilityEvent) {
        // Shorts has used several different resource IDs across YouTube releases.
        // These are view-ID-only checks; no screen text or descriptions are read.
        val isShortsActive = containsFeedIdentifier(
            node,
            event,
            listOf(
                "reel_player_page",
                "shorts_container",
                "shorts_player",
                "shorts_view",
                "shorts_recycler_view"
            )
        )
        if (isShortsActive && !isFeedCurrentlyIntercepted) {
            isFeedCurrentlyIntercepted = recordFeedEntry("YouTube Shorts")
        } else if (!isShortsActive) {
            isFeedCurrentlyIntercepted = false
        }
    }

    private fun containsFeedIdentifier(
        activeWindow: AccessibilityNodeInfo,
        event: AccessibilityEvent,
        identifiers: List<String>
    ): Boolean {
        val eventSource = try {
            event.source
        } catch (e: Exception) {
            null
        }

        val foundInEventSource = try {
            eventSource?.let { searchNodesForKeywords(it, identifiers) } ?: false
        } catch (e: Exception) {
            Log.w(TAG, "Could not inspect accessibility event source", e)
            false
        } finally {
            try {
                eventSource?.recycle()
            } catch (e: Exception) {
                Log.w(TAG, "Could not recycle accessibility event source", e)
            }
        }

        return foundInEventSource || searchNodesForKeywords(activeWindow, identifiers)
    }

    /**
     * Traverses UI nodes to identify supported feed containers.
     * Recognized password and text-input nodes are skipped.
     */
    private fun searchNodesForKeywords(
        node: AccessibilityNodeInfo?,
        keywords: List<String>,
        depth: Int = 0,
        visitedNodes: IntArray = intArrayOf(0)
    ): Boolean {
        // Guard against unusually large or deeply nested accessibility trees.
        if (node == null || depth > 40 || visitedNodes[0] >= 2_000) return false
        visitedNodes[0]++

        if (node.isPassword) return false
        val className = node.className?.toString() ?: ""
        if (className.contains("EditText", ignoreCase = true) ||
            className.contains("Input", ignoreCase = true)
        ) {
            return false
        }

        // Inspect resource view IDs only; do not read accessibility descriptions.
        val viewId = node.viewIdResourceName?.lowercase() ?: ""
        if (keywords.any { viewId.contains(it.lowercase()) }) return true

        val childCount = node.childCount
        for (i in 0 until childCount) {
            val child = try {
                node.getChild(i)
            } catch (e: Exception) {
                null
            }
            if (child != null) {
                val found = try {
                    searchNodesForKeywords(child, keywords, depth + 1, visitedNodes)
                } finally {
                    child.recycle()
                }
                if (found) return true
            }
        }

        return false
    }

    /**
     * Records one detected entry per feed session. This prototype does not show
     * an overlay or block navigation; detection identifiers remain experimental.
     */
    private fun recordFeedEntry(appName: String): Boolean {
        Log.i(TAG, "Detected feed entry: $appName")
        return try {
            statsRepository.recordInterception()
            true
        } catch (e: Exception) {
            Log.e(TAG, "Could not record detected feed entry: $appName", e)
            false
        }
    }

    override fun onUnbind(intent: Intent?): Boolean {
        isServiceRunning = false
        activeTargetPackage = null
        isFeedCurrentlyIntercepted = false
        Log.i(TAG, "UNSCROLL Accessibility Service Unbound")
        return super.onUnbind(intent)
    }

    override fun onInterrupt() {
        Log.w(TAG, "UNSCROLL Accessibility Service Interrupted")
    }

    override fun onDestroy() {
        super.onDestroy()
        isServiceRunning = false
        activeTargetPackage = null
        isFeedCurrentlyIntercepted = false
        Log.i(TAG, "UNSCROLL Accessibility Service Destroyed")
    }
}
