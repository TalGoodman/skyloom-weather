package com.example.security

import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.pm.ComponentInfo
import android.content.pm.PackageInfo
import android.content.pm.PackageManager
import android.content.pm.PermissionInfo
import androidx.test.core.app.ApplicationProvider
import com.example.BuildConfig
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Checks the manifest as the Android framework sees it at runtime (Robolectric's
 * PackageManager, built from the merged manifest including library contributions).
 *
 * [MergedManifestSecurityTest] additionally checks the merged manifest XML that is packaged
 * into the APK, at the attribute level.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ManifestSecurityTest {

    private val context: Context = ApplicationProvider.getApplicationContext()
    private val packageManager: PackageManager = context.packageManager

    @Suppress("DEPRECATION")
    private val packageInfo: PackageInfo = packageManager.getPackageInfo(
        context.packageName,
        PackageManager.GET_ACTIVITIES or PackageManager.GET_SERVICES or
            PackageManager.GET_RECEIVERS or PackageManager.GET_PROVIDERS or
            PackageManager.GET_PERMISSIONS
    )

    private fun ComponentInfo.isReachableByOtherApps() = exported && enabled

    @Test
    fun `package name is the expected application id`() {
        assertEquals(ExpectedManifest.APPLICATION_ID, context.packageName)
    }

    @Test
    fun `only MainActivity is exported (plus debug-only tooling in debug builds)`() {
        val exported = packageInfo.activities.orEmpty()
            .filter { it.isReachableByOtherApps() }
            .map { it.name }
            .toSet()
        val expected = ExpectedManifest.expectedExportedActivities()
        assertEquals(
            "Exported activities changed. Every exported activity is reachable by any app on " +
                "the device. Set android:exported=\"false\" or, if intentional, update " +
                "ExpectedManifest.",
            expected.sorted(),
            exported.sorted()
        )
    }

    @Test
    fun `MainActivity is the launcher activity`() {
        val launcher = Intent(Intent.ACTION_MAIN)
            .addCategory(Intent.CATEGORY_LAUNCHER)
            .setPackage(context.packageName)
        val resolved = packageManager.queryIntentActivities(launcher, 0)
            .map { it.activityInfo.name }
        assertEquals(listOf(ExpectedManifest.MAIN_ACTIVITY), resolved)
    }

    @Test
    fun `no services or providers are exported`() {
        val exportedServices = packageInfo.services.orEmpty().filter { it.isReachableByOtherApps() }
        val exportedProviders =
            packageInfo.providers.orEmpty().filter { it.isReachableByOtherApps() }
        assertTrue(
            "Exported services: ${exportedServices.map { it.name }}",
            exportedServices.isEmpty()
        )
        assertTrue(
            "Exported providers: ${exportedProviders.map { it.name }}",
            exportedProviders.isEmpty()
        )
    }

    @Test
    fun `exported receivers are guarded by a system-only permission`() {
        val exported = packageInfo.receivers.orEmpty()
            .filter { it.isReachableByOtherApps() }
            .associate { it.name to it.permission }
        assertEquals(ExpectedManifest.EXPORTED_RECEIVERS, exported)
    }

    @Test
    fun `requested permissions are exactly the expected set`() {
        val requested = packageInfo.requestedPermissions.orEmpty().toSet()
        assertEquals(ExpectedManifest.ALL_PERMISSIONS.sorted(), requested.sorted())
    }

    @Test
    fun `precise and background location are never requested`() {
        val requested = packageInfo.requestedPermissions.orEmpty().toSet()
        val forbidden = requested intersect ExpectedManifest.FORBIDDEN_PERMISSIONS
        assertTrue("Forbidden location permissions requested: $forbidden", forbidden.isEmpty())
    }

    @Test
    fun `custom permissions declared by the app are signature-protected`() {
        val declared = packageInfo.permissions.orEmpty()
        assertTrue(
            "Expected ${ExpectedManifest.DYNAMIC_RECEIVER_PERMISSION} to be declared",
            declared.any { it.name == ExpectedManifest.DYNAMIC_RECEIVER_PERMISSION }
        )
        declared.forEach { permission ->
            @Suppress("DEPRECATION")
            val base = permission.protectionLevel and PermissionInfo.PROTECTION_MASK_BASE
            assertEquals(
                "${permission.name} must be protectionLevel=signature",
                PermissionInfo.PROTECTION_SIGNATURE,
                base
            )
        }
    }

    @Test
    fun `cleartext traffic is not permitted`() {
        val appInfo = context.applicationInfo
        assertEquals(
            "FLAG_USES_CLEARTEXT_TRAFFIC must be unset (no android:usesCleartextTraffic=\"true\")",
            0,
            appInfo.flags and ApplicationInfo.FLAG_USES_CLEARTEXT_TRAFFIC
        )
        assertTrue(
            "targetSdk must be >= 28 so cleartext defaults to off",
            appInfo.targetSdkVersion >= 28
        )
    }

    @Test
    fun `release builds are not debuggable`() {
        val debuggable = context.applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE != 0
        assertEquals(
            "android:debuggable must follow the build type (BuildConfig.DEBUG=${BuildConfig.DEBUG})",
            BuildConfig.DEBUG,
            debuggable
        )
    }
}
