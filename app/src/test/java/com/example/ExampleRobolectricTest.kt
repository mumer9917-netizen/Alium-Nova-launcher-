package com.example

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import androidx.test.core.app.ApplicationProvider
import com.example.data.WeatherRepository
import com.example.model.BUILT_IN_WALLPAPERS
import com.example.model.LauncherThemePreset
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    @Test
    fun `app name matches Alium Nova`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val appName = context.getString(R.string.app_name)
        assertEquals("Alium Nova", appName)
    }

    @Test
    fun `manifest declares home launcher category`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val homeIntent = Intent(Intent.ACTION_MAIN).apply {
            addCategory(Intent.CATEGORY_HOME)
        }
        val matches = context.packageManager.queryIntentActivities(
            homeIntent,
            PackageManager.MATCH_DEFAULT_ONLY,
        )
        assertTrue(matches.any { it.activityInfo.packageName == context.packageName })
    }

    @Test
    fun `all theme presets map to valid built-in wallpapers`() {
        val wallpaperIds = BUILT_IN_WALLPAPERS.map { it.id }.toSet()
        LauncherThemePreset.entries.forEach { preset ->
            assertTrue("Missing wallpaper for ${preset.name}", preset.wallpaperId in wallpaperIds)
        }
        assertNotNull(WeatherRepository())
    }
}
