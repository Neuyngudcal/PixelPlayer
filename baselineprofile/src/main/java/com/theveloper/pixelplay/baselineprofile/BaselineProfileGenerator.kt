package com.theveloper.pixelplay.baselineprofile

import android.util.Log
import android.view.KeyEvent
import androidx.benchmark.macro.MacrobenchmarkScope
import androidx.benchmark.macro.junit4.BaselineProfileRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.filters.LargeTest
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.uiautomator.By
import androidx.test.uiautomator.UiDevice
import androidx.test.uiautomator.UiObject2
import androidx.test.uiautomator.Until
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.util.regex.Pattern

@RunWith(AndroidJUnit4::class)
@LargeTest
class BaselineProfileGenerator {

    @get:Rule
    val rule = BaselineProfileRule()

    @Test
    fun generateStartupProfile() {
        val packageName = benchmarkTargetPackageName()

        rule.collect(
            packageName = packageName,
            includeInStartupProfile = true,
            maxIterations = 5,
            stableIterations = 3
        ) {
            try {
                setupBenchmarkPermissions(packageName)
                runStep("Startup", requireAppBefore = false) { startBenchmarkActivity(packageName) }

                Log.d(TAG, "--- STARTUP FLOW FINISHED ---")
            } catch (e: Exception) {
                Log.e(TAG, "Fatal error: ${e}")
                e.printStackTrace()
                throw e
            } finally {
                pressHome()
            }
        }
    }

    /**
     * Wide windows use the navigation rail and the docked player instead of the bottom bar, so a
     * phone-sized run leaves that code out of the profile. The window size is emulated, then reset.
     */
    @Test
    fun generateTabletStartupProfile() {
        val packageName = benchmarkTargetPackageName()

        try {
            rule.collect(
                packageName = packageName,
                includeInStartupProfile = true,
                maxIterations = 5,
                stableIterations = 3
            ) {
                try {
                    executeBenchmarkShellCommand("wm size $TABLET_SIZE")
                    executeBenchmarkShellCommand("wm density $TABLET_DENSITY")
                    setupBenchmarkPermissions(packageName)
                    runStep("Tablet startup", requireAppBefore = false) { startBenchmarkActivity(packageName) }
                    runStep("Tablet tabs") {
                        listOf(SEARCH_TAB, LIBRARY_TAB, HOME_TAB).forEach { tab ->
                            openTab(tab)
                            scrollDownAndUp()
                        }
                    }
                } finally {
                    pressHome()
                }
            }
        } finally {
            val device = UiDevice.getInstance(InstrumentationRegistry.getInstrumentation())
            device.executeShellCommand("wm size reset")
            device.executeShellCommand("wm density reset")
        }
    }

    @Test
    fun generateBaselineProfile() {
        val packageName = benchmarkTargetPackageName()

        // Every iteration walks through the same screens, so a few are enough.
        rule.collect(
            packageName = packageName,
            includeInStartupProfile = false,
            maxIterations = 3,
            stableIterations = 2
        ) {
            try {
                setupBenchmarkPermissions(packageName)
                runStep("Startup", requireAppBefore = false) { startBenchmarkActivity(packageName) }
                runStep("Home, Daily Mix, Stats") { runHomeFlow() }
                runStep("Library, Tabs, Details") { runLibraryFlow() }
                runStep("Player, Queue, Lyrics") { runPlayerFlow() }
                runStep("Search, Results, Genres") { runSearchFlow() }
                runStep("Settings") { runSettingsFlow() }

                Log.d(TAG, "--- FLOW FINISHED ---")
            } catch (e: Exception) {
                Log.e(TAG, "Fatal error: ${e}")
                e.printStackTrace()
                throw e
            } finally {
                pressHome()
            }
        }
    }

    private fun MacrobenchmarkScope.runStep(
        name: String,
        requireAppBefore: Boolean = true,
        block: MacrobenchmarkScope.() -> Unit
    ) {
        try {
            Log.d(TAG, ">> STEP: $name")
            if (requireAppBefore) {
                assertAppForeground("Before Baseline Profile step '$name'")
            }
            block()
            assertAppForeground("After Baseline Profile step '$name'")
            Log.d(TAG, ">> OK")
        } catch (e: Exception) {
            Log.e(TAG, ">> FAILED $name: ${e}")
            e.printStackTrace()
            throw IllegalStateException("Baseline Profile step failed: $name", e)
        }
    }

    private fun MacrobenchmarkScope.startBenchmarkActivity(packageName: String) {
        pressHome()
        killProcess()
        startActivityAndWait { intent ->
            intent.putExtra(BENCHMARK_EXTRA, true)
        }
        waitForTargetPackageVisible(packageName, APP_START_TIMEOUT_MS)
        waitForAppForeground("After starting benchmark activity", packageName, APP_START_TIMEOUT_MS)
        waitForUi()
        handlePermissionDialogs()
        handleOnboarding()
    }

    private fun MacrobenchmarkScope.runHomeFlow() {
        openTab(HOME_TAB)
        val dailyMix = "Check all of Daily Mix"
        repeat(3) {
            if (!device.hasObject(By.text(exactly(dailyMix)))) scrollToListBottom(repetitions = 1)
        }
        openSurface(dailyMix)
        scrollToListBottom(repetitions = 3)
        openSurface("Listening stats")
        openTab(HOME_TAB)
        scrollToTop(repetitions = 3)
    }

    private fun MacrobenchmarkScope.runLibraryFlow() {
        openTab(LIBRARY_TAB)
        waitForLibraryContent()
        scrollDownAndUp()
        openSheet("Sort options|Ordenar|Opciones de orden")
        returnToMain()
        openSheet("More options for .*")
        returnToMain()

        openLibraryTab("Albums|[AÁ]lbumes")
        scrollDownAndUp()
        openSurface("Album art for .*")
        openLibraryTab("Artists|Artistas")
        scrollDownAndUp()
        tapFirstContentRow()
        scrollDownAndUp()
        returnToMain()
        listOf("Playlists|Listas", "Folders|Carpetas", "Liked|Favorit.*").forEach { tab ->
            openLibraryTab(tab)
            scrollDownAndUp()
        }
    }

    private fun MacrobenchmarkScope.runPlayerFlow() {
        openTab(LIBRARY_TAB)
        openLibraryTab("Songs|Canciones")
        tapFirstContentRow()
        waitForUi(EXTRA_UI_WAIT_MS)
        val miniPlayer = "PixelPlay player sheet collapsed.*"
        if (!clickExact(miniPlayer)) {
            Log.w(TAG, "Mini player not found, nothing is playing")
            return
        }
        waitForUi(EXTRA_UI_WAIT_MS)

        val carouselY = (device.displayHeight * 0.3).toInt()
        val leftX = (device.displayWidth * 0.2).toInt()
        val rightX = (device.displayWidth * 0.8).toInt()
        swipe(rightX, carouselY, leftX, carouselY, 30, "swipe player carousel left")
        waitForUi()
        swipe(leftX, carouselY, rightX, carouselY, 30, "swipe player carousel right")
        waitForUi()
        listOf("Next track", "Previous track", "Pause", "Play").forEach { control ->
            clickExact(control)
            waitForUi()
        }

        openSheet("Open Queue")
        pressBackAndWait()
        openSheet("Lyrics")
        pressBackAndWait()

        // Closing and opening the sheet again is the most frequent gesture in the app.
        repeat(2) {
            returnToMain()
            clickExact(miniPlayer)
            waitForUi()
        }
        returnToMain()
    }

    private fun MacrobenchmarkScope.runSearchFlow() {
        openTab(SEARCH_TAB)
        scrollDownAndUp()
        // Any genre card will do.
        tapFirstContentRow()
        scrollDownAndUp()
        returnToMain()

        openTab(SEARCH_TAB)
        tap(device.displayWidth / 2, (device.displayHeight * 0.13).toInt(), "focus search field")
        waitForUi()
        enterText("so")
        waitForUi(EXTRA_UI_WAIT_MS)
        pressKey(KeyEvent.KEYCODE_ENTER, "submit search")
        waitForUi()
        scrollDownAndUp()
        returnToMain()
    }

    private fun MacrobenchmarkScope.runSettingsFlow() {
        val destinations = listOf(
            "Player", "Lyrics", "Sound & playback", "Appearance", "Navigation & gestures",
            "Music library", "Backup & Restore", "Advanced", "About"
        )
        openTab(HOME_TAB)
        if (!clickExact("Settings|Ajustes")) {
            Log.w(TAG, "Settings button not found")
            return
        }
        waitForUi()
        destinations.forEach { label ->
            openSurface(label, returnsToMain = false)
        }
        returnToMain()
    }

    private fun MacrobenchmarkScope.handlePermissionDialogs() {
        val allowPattern = pattern("Allow", "Permitir", "Aceptar", "While using", "Mientras")
        var attemptsRemaining = 5
        while (attemptsRemaining > 0) {
            attemptsRemaining--
            val button = findPermissionAllowButton(allowPattern) ?: break
            clickSystemDialog(button)
            waitForUi(TINY_WAIT_MS, requireApp = false)
        }
        waitForAppForeground("After permission dialogs")
    }

    private fun MacrobenchmarkScope.handleOnboarding() {
        val continuePattern = exactly("Next|Continue|Skip|Done|Siguiente|Omitir|Empezar|Finish")
        repeat(4) {
            val button = findByTextOrDescription(continuePattern, TINY_WAIT_MS) ?: return
            click(button)
            waitForUi()
        }
    }

    /** Selects a top-level destination. The tab is the lowest match: titles use the same words. */
    private fun MacrobenchmarkScope.openTab(tab: String) {
        returnToMain()
        val target = device.findObjects(By.text(exactly(tab))).maxByOrNull { it.visibleBounds.centerY() }
            ?: throw IllegalStateException("Tab '$tab' not found")
        click(target)
        waitForUi()
    }

    private fun MacrobenchmarkScope.openLibraryTab(tab: String) {
        if (clickExact(tab)) {
            waitForUi()
            return
        }
        // The row scrolls sideways when the tabs do not fit, and stays where it was left.
        val y = (device.displayHeight * 0.13).toInt()
        val leftX = (device.displayWidth * 0.2).toInt()
        val rightX = (device.displayWidth * 0.8).toInt()
        listOf(leftX to rightX, rightX to leftX).forEach { (fromX, toX) ->
            repeat(2) { swipe(fromX, y, toX, y, 25, "scroll library tabs") }
            waitForUi()
            if (clickExact(tab)) {
                waitForUi()
                return
            }
        }
        Log.w(TAG, "Library tab not found: $tab")
    }

    private fun MacrobenchmarkScope.openSurface(label: String, returnsToMain: Boolean = true) {
        if (!clickExact(label)) {
            Log.w(TAG, "Surface not found: $label")
            return
        }
        waitForUi(EXTRA_UI_WAIT_MS)
        scrollDownAndUp()
        if (returnsToMain) returnToMain() else pressBackAndWait()
    }

    /** Only scrolls forward: dragging a sheet down closes it. */
    private fun MacrobenchmarkScope.openSheet(label: String) {
        if (!clickExact(label)) {
            Log.w(TAG, "Sheet not found: $label")
            return
        }
        waitForUi(EXTRA_UI_WAIT_MS)
        scrollToListBottom(repetitions = 1)
        waitForUi()
    }

    /** Goes back until the navigation tabs are showing, so a step never starts on a leftover screen. */
    private fun MacrobenchmarkScope.returnToMain() {
        repeat(MAX_BACK_PRESSES) {
            if (isMainScreen()) return
            pressBackAndWait()
        }
        check(isMainScreen()) { "The navigation tabs did not come back" }
    }

    private fun MacrobenchmarkScope.isMainScreen(): Boolean =
        listOf(HOME_TAB, SEARCH_TAB, LIBRARY_TAB).all { device.hasObject(By.text(exactly(it))) }

    private fun MacrobenchmarkScope.tapFirstContentRow() {
        tap((device.displayWidth * 0.3).toInt(), (device.displayHeight * 0.36).toInt(), "open first content row")
        waitForUi(EXTRA_UI_WAIT_MS)
    }

    private fun MacrobenchmarkScope.scrollDownAndUp() {
        val midX = device.displayWidth / 2
        val bottomY = (device.displayHeight * 0.75).toInt()
        val topY = (device.displayHeight * 0.25).toInt()
        swipe(midX, bottomY, midX, topY, 45, "scroll down")
        waitForUi()
        swipe(midX, topY, midX, bottomY, 45, "scroll up")
        waitForUi()
    }

    private fun MacrobenchmarkScope.scrollToListBottom(repetitions: Int = 4) {
        val midX = device.displayWidth / 2
        val bottomY = (device.displayHeight * 0.75).toInt()
        val topY = (device.displayHeight * 0.25).toInt()
        repeat(repetitions) {
            swipe(midX, bottomY, midX, topY, 45, "scroll list toward bottom")
            waitForUi(TINY_WAIT_MS)
        }
    }

    private fun MacrobenchmarkScope.scrollToTop(repetitions: Int = 4) {
        val midX = device.displayWidth / 2
        val bottomY = (device.displayHeight * 0.75).toInt()
        val topY = (device.displayHeight * 0.25).toInt()
        repeat(repetitions) {
            swipe(midX, topY, midX, bottomY, 45, "scroll list toward top")
            waitForUi(TINY_WAIT_MS)
        }
    }

    private fun MacrobenchmarkScope.waitForLibraryContent() {
        val emptyPattern = pattern("No songs|No valid songs|Sin canciones|No se encontraron canciones|Empty")
        repeat(12) {
            waitForUi(1_000L)
            if (!hasTextOrDescription(emptyPattern)) return
            scrollDownAndUp()
        }
    }

    private fun MacrobenchmarkScope.clickExact(label: String): Boolean {
        val target = findByTextOrDescription(exactly(label), SHORT_WAIT_MS) ?: return false
        click(target)
        return true
    }

    private fun MacrobenchmarkScope.findByTextOrDescription(pattern: Pattern, timeoutMs: Long): UiObject2? {
        assertAppForeground("Before finding UI object '$pattern'")
        val target = device.wait(Until.findObject(By.desc(pattern)), timeoutMs)
            ?: device.wait(Until.findObject(By.text(pattern)), timeoutMs)
        assertAppForeground("After finding UI object '$pattern'")
        return target
    }

    private fun MacrobenchmarkScope.hasTextOrDescription(pattern: Pattern): Boolean {
        assertAppForeground("Before checking UI object '$pattern'")
        return device.hasObject(By.desc(pattern)) || device.hasObject(By.text(pattern))
    }

    private fun MacrobenchmarkScope.click(target: UiObject2) {
        assertAppForeground("Before clicking '${target.text ?: target.contentDescription ?: target.resourceName.orEmpty()}'")
        val objectPackage = target.applicationPackage.orEmpty()
        if (objectPackage.isNotBlank() && objectPackage != benchmarkTargetPackageName()) {
            throw IllegalStateException(
                "Refusing to click object from package $objectPackage while profiling ${benchmarkTargetPackageName()}"
            )
        }
        val center = target.visibleCenter
        tap(center.x, center.y, "click app UI object")
    }

    private fun MacrobenchmarkScope.tap(x: Int, y: Int, context: String) {
        assertAppForeground("Before $context")
        device.click(x, y)
        assertAppForeground("After $context")
    }

    private fun MacrobenchmarkScope.swipe(
        startX: Int,
        startY: Int,
        endX: Int,
        endY: Int,
        steps: Int,
        context: String
    ) {
        assertAppForeground("Before $context")
        device.swipe(startX, startY, endX, endY, steps)
        assertAppForeground("After $context")
    }

    private fun MacrobenchmarkScope.enterText(text: String) {
        assertAppForeground("Before entering text")
        device.executeShellCommand("input text ${text.replace(" ", "%s")}")
        assertAppForeground("After entering text")
    }

    private fun MacrobenchmarkScope.pressKey(keyCode: Int, context: String) {
        assertAppForeground("Before $context")
        device.pressKeyCode(keyCode)
        assertAppForeground("After $context")
    }

    private fun MacrobenchmarkScope.pressBackAndWait() {
        assertAppForeground("Before pressing back")
        device.pressBack()
        waitForUi(requireApp = false)
        if (device.hasObject(By.pkg(benchmarkTargetPackageName()))) {
            return
        }

        Log.w(TAG, "Back left the target app; relaunching benchmark activity.")
        startActivityAndWait { intent ->
            intent.putExtra(BENCHMARK_EXTRA, true)
        }
        waitForTargetPackageVisible(benchmarkTargetPackageName(), APP_START_TIMEOUT_MS)
        waitForAppForeground("After relaunching from Back fallback")
        waitForUi()
    }

    private fun MacrobenchmarkScope.waitForUi(delayMs: Long = DEFAULT_UI_WAIT_MS, requireApp: Boolean = true) {
        device.waitForIdle(IDLE_WAIT_MS)
        Thread.sleep(delayMs)
        if (requireApp) {
            assertAppForeground("After waiting for app UI")
        }
    }

    private fun MacrobenchmarkScope.findPermissionAllowButton(pattern: Pattern): UiObject2? =
        device.findObject(By.res("com.android.permissioncontroller:id/permission_allow_button"))
            ?: device.findObject(By.res("com.android.permissioncontroller:id/permission_allow_foreground_only_button"))
            ?: device.findObject(By.res("com.google.android.permissioncontroller:id/permission_allow_button"))
            ?: device.findObject(By.res("com.google.android.permissioncontroller:id/permission_allow_foreground_only_button"))
            ?: device.wait(Until.findObject(By.text(pattern)), TINY_WAIT_MS)
            ?: device.wait(Until.findObject(By.desc(pattern)), TINY_WAIT_MS)

    private fun MacrobenchmarkScope.clickSystemDialog(target: UiObject2) {
        val center = target.visibleCenter
        device.click(center.x, center.y)
    }

    private fun exactly(alternatives: String): Pattern =
        Pattern.compile("($alternatives)", Pattern.UNICODE_CASE)

    private fun pattern(vararg alternatives: String): Pattern =
        pattern(alternatives.joinToString("|"))

    private fun pattern(alternatives: String): Pattern =
        Pattern.compile(".*($alternatives).*", Pattern.CASE_INSENSITIVE or Pattern.UNICODE_CASE)

    private companion object {
        private const val TAG = "BaselineProfileGenerator"
        private const val TABLET_SIZE = "1848x2960"
        private const val TABLET_DENSITY = 320
        private const val HOME_TAB = "Home|Inicio"
        private const val SEARCH_TAB = "Search|Buscar"
        private const val LIBRARY_TAB = "Library|Biblioteca"
        private const val MAX_BACK_PRESSES = 6
        private const val APP_START_TIMEOUT_MS = 15_000L
        private const val IDLE_WAIT_MS = 500L
        private const val TINY_WAIT_MS = 500L
        private const val SHORT_WAIT_MS = 1_500L
        private const val DEFAULT_UI_WAIT_MS = 900L
        private const val EXTRA_UI_WAIT_MS = 1_800L
    }
}
