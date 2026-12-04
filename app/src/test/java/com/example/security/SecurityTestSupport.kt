package com.example.security

import com.example.BuildConfig
import java.io.File

/**
 * Shared helpers and the single source of truth for what the app's manifest is *supposed* to
 * contain. If you intentionally add a permission or an exported component, update the
 * expectations here and explain why in the commit message: these lists are reviewed as part of
 * the app's attack surface.
 */
internal object ExpectedManifest {

    const val APPLICATION_ID = "com.aistudio.skyloomweather.qvnkrt"
    const val MAIN_ACTIVITY = "com.example.MainActivity"

    /** Permissions the app itself needs. Location is COARSE only, by design. */
    val APP_PERMISSIONS = setOf(
        "android.permission.INTERNET",
        "android.permission.ACCESS_NETWORK_STATE",
        "android.permission.ACCESS_COARSE_LOCATION",
    )

    /**
     * Merged in by androidx.core: an app-private permission used to protect dynamically
     * registered, non-exported receivers. Must be declared with protectionLevel=signature.
     */
    const val DYNAMIC_RECEIVER_PERMISSION =
        "$APPLICATION_ID.DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION"

    val ALL_PERMISSIONS = APP_PERMISSIONS + DYNAMIC_RECEIVER_PERMISSION

    /** Permissions that must never be requested (precise / background location). */
    val FORBIDDEN_PERMISSIONS = setOf(
        "android.permission.ACCESS_FINE_LOCATION",
        "android.permission.ACCESS_BACKGROUND_LOCATION",
    )

    /** Exported activities in every build type. */
    val EXPORTED_ACTIVITIES = setOf(MAIN_ACTIVITY)

    /**
     * Exported activities that only exist in *debug* builds because they come from
     * `debugImplementation` tooling (Compose @Preview runner and ui-test-manifest). They must
     * never appear in a release build.
     */
    val DEBUG_ONLY_EXPORTED_ACTIVITIES = setOf(
        "androidx.compose.ui.tooling.PreviewActivity",
        "androidx.activity.ComponentActivity",
    )

    /**
     * androidx.profileinstaller's receiver is exported but guarded by android.permission.DUMP,
     * which only the shell/system (adb) holds, so third-party apps cannot reach it.
     */
    const val PROFILE_INSTALL_RECEIVER = "androidx.profileinstaller.ProfileInstallReceiver"
    const val DUMP_PERMISSION = "android.permission.DUMP"

    /** Exported receiver -> permission that must guard it. */
    val EXPORTED_RECEIVERS = mapOf(PROFILE_INSTALL_RECEIVER to DUMP_PERMISSION)

    fun expectedExportedActivities(isDebug: Boolean = BuildConfig.DEBUG): Set<String> =
        if (isDebug) EXPORTED_ACTIVITIES + DEBUG_ONLY_EXPORTED_ACTIVITIES else EXPORTED_ACTIVITIES
}

internal object ModuleFiles {

    /**
     * The `app/` module directory. Gradle runs unit tests with the module directory as working
     * directory; fall back to `app/` for runs started from the repository root (e.g. an IDE).
     */
    val moduleDir: File by lazy {
        val cwd = File(System.getProperty("user.dir")!!).absoluteFile
        listOf(cwd, File(cwd, "app"))
            .firstOrNull { File(it, "src/main/AndroidManifest.xml").isFile }
            ?: error(
                "Cannot locate the app module (looked for src/main/AndroidManifest.xml under " +
                    "$cwd and $cwd/app). Run the tests via Gradle: " +
                    "gradle :app:testDebugUnitTest"
            )
    }

    fun file(relativePath: String): File = File(moduleDir, relativePath)

    fun relative(file: File): String = file.relativeTo(moduleDir).invariantSeparatorsPath
}
