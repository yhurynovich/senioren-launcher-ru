package com.seniorenlauncher.ui

import android.Manifest
import android.app.Activity
import android.app.PendingIntent
import android.app.RecoverableSecurityException
import android.app.RemoteAction
import android.content.ContentProvider
import android.content.ContentUris
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.content.pm.ProviderInfo
import android.database.MatrixCursor
import android.graphics.drawable.Icon
import android.net.Uri
import android.os.Build
import android.os.Bundle
import androidx.activity.compose.LocalActivityResultRegistryOwner
import androidx.activity.result.ActivityResultRegistry
import androidx.activity.result.ActivityResultRegistryOwner
import androidx.activity.result.contract.ActivityResultContract
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.filter
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.core.app.ActivityOptionsCompat
import androidx.core.content.PermissionChecker
import com.seniorenlauncher.LauncherApp
import com.seniorenlauncher.R
import com.seniorenlauncher.ui.screens.PhotosScreen
import com.seniorenlauncher.ui.theme.SeniorenLauncherTheme
import com.seniorenlauncher.util.i18n
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.Implementation
import org.robolectric.annotation.Implements
import org.robolectric.shadows.ShadowContentResolver

/** Photos, with a fake photo library: photos 1 and 2 in "Camera", 3 in "Holiday". */
class PhotosTest : UiTest() {
    private class FakeLibrary : ContentProvider() {
        val photos = mutableListOf(1L to "Camera", 2L to "Camera", 3L to "Holiday")
        val deleted = mutableListOf<Long>()
        val calls = mutableListOf<String>()
        var askFirst = false // Android 10: another app's photo

        private fun pending() = PendingIntent.getActivity(LauncherApp.instance, 0, Intent("x"), PendingIntent.FLAG_IMMUTABLE)
        override fun onCreate() = true
        override fun query(uri: Uri, columns: Array<String>?, where: String?, args: Array<String>?, order: String?) =
            MatrixCursor(arrayOf("_id", "bucket_display_name")).apply { photos.forEach { addRow(arrayOf<Any>(it.first, it.second)) } }
        override fun getType(uri: Uri) = "image/jpeg"
        override fun insert(uri: Uri, values: ContentValues?): Uri? = null
        override fun update(uri: Uri, values: ContentValues?, where: String?, args: Array<String>?) = 0
        override fun delete(uri: Uri, where: String?, args: Array<String>?): Int {
            val id = ContentUris.parseId(uri)
            if (askFirst) throw RecoverableSecurityException(SecurityException("x"), "x",
                RemoteAction(Icon.createWithResource(LauncherApp.instance, R.mipmap.ic_launcher), "x", "x", pending()))
            deleted += id
            return if (photos.removeAll { it.first == id }) 1 else 0
        }
        /** Android 11+: MediaStore.createDeleteRequest. */
        override fun call(method: String, arg: String?, extras: Bundle?): Bundle {
            calls += method
            return Bundle().apply { putParcelable("result", pending()) }
        }
    }

    private var asked = 0
    private var answer: Int? = null // to the system's question; null: not answered yet

    private fun photos(): FakeLibrary {
        lang("en")
        val library = FakeLibrary()
        library.attachInfo(LauncherApp.instance, ProviderInfo().apply { authority = "media" })
        ShadowContentResolver.registerProviderInternal("media", library)
        val registry = object : ActivityResultRegistry() {
            override fun <I, O> onLaunch(code: Int, contract: ActivityResultContract<I, O>, input: I, options: ActivityOptionsCompat?) {
                asked++
                library.askFirst = false
                if (answer == Activity.RESULT_OK && Build.VERSION.SDK_INT >= 30) library.photos.removeAll { it.first == 1L }
                answer?.let { dispatchResult(code, it, null) }
            }
        }
        val owner = object : ActivityResultRegistryOwner { override val activityResultRegistry = registry }
        rule.setContent {
            CompositionLocalProvider(LocalActivityResultRegistryOwner provides owner) {
                SeniorenLauncherTheme { PhotosScreen(onBack = {}) }
            }
        }
        rule.waitForIdle()
        return library
    }

    private fun openFirstPhoto() {
        rule.onNodeWithText("CAMERA").performClick()
        rule.waitForIdle()
        rule.onAllNodes(hasClickAction())
            .filter(!hasContentDescription(i18n(R.string.terug)) and !hasContentDescription(i18n(R.string.terug_naar_start)))
            .onFirst().performClick()
        rule.waitForIdle()
        rule.onNodeWithText("1 / 2").assertExists()
    }

    private fun deletePhoto() {
        rule.onNodeWithContentDescription(i18n(R.string.verwijderen)).performClick()
        rule.waitForIdle()
        rule.onNodeWithText(i18n(R.string.ja_verwijder)).performClick()
        rule.waitForIdle()
    }

    @Test fun backGoesUpOneLevelAtATime() {
        photos()
        assertEquals(0, backCount())
        openFirstPhoto()
        shot("photo")
        assertEquals("one Back on the photo", 1, backCount())
        backButtons().onFirst().performClick()
        rule.waitForIdle()
        rule.onNodeWithText("Camera").assertExists()
        assertEquals(1, backCount())
        systemBack()
        rule.onNodeWithText(i18n(R.string.foto_albums)).assertExists()
        assertEquals(0, backCount())
    }

    @Test
    @Config(sdk = [28], shadows = [OwnPermissionGranted::class], instrumentedPackages = ["androidx.core.content"])
    fun android9DeletesDirectly() {
        shadowOf(LauncherApp.instance).grantPermissions(Manifest.permission.WRITE_EXTERNAL_STORAGE)
        val library = photos()
        openFirstPhoto()
        deletePhoto()
        assertEquals(listOf(1L), library.deleted)
        rule.onNodeWithText("1 / 1").assertExists()
        deletePhoto() // the last one: back to the albums
        assertEquals(listOf(1L, 2L), library.deleted)
        rule.onNodeWithText(i18n(R.string.foto_albums)).assertExists()
        rule.onNodeWithText("HOLIDAY").assertExists()
        rule.onAllNodesWithText("CAMERA").assertCountEquals(0)
    }

    @Test
    @Config(sdk = [29], shadows = [OwnPermissionGranted::class], instrumentedPackages = ["androidx.core.content"])
    fun android10DeletesAfterTheSystemsQuestion() {
        answer = Activity.RESULT_OK
        val library = photos()
        library.askFirst = true
        openFirstPhoto()
        deletePhoto()
        assertEquals(1, asked)
        assertEquals(listOf(1L), library.deleted)
        rule.onNodeWithText("1 / 1").assertExists()
    }

    @Test fun android14WaitsForTheSystemsQuestion() {
        val library = photos()
        openFirstPhoto()
        deletePhoto()
        assertTrue(library.calls.toString(), library.calls.any { "delete" in it })
        assertTrue(library.deleted.isEmpty())
        rule.onNodeWithText("1 / 2").assertExists()
    }

    @Test fun android14Confirmed() {
        answer = Activity.RESULT_OK
        val library = photos()
        openFirstPhoto()
        deletePhoto()
        assertEquals(1, asked)
        assertTrue("the system deletes it, not the app", library.deleted.isEmpty())
        rule.onNodeWithText("1 / 1").assertExists()
    }

    @Test fun android14Refused() {
        answer = Activity.RESULT_CANCELED
        photos()
        openFirstPhoto()
        deletePhoto()
        assertEquals(1, asked)
        rule.onNodeWithText("1 / 2").assertExists()
    }
}

/** Robolectric does not grant the app its own signature permission on Android 9 and 10; phones do. */
@Implements(PermissionChecker::class)
class OwnPermissionGranted {
    companion object {
        @JvmStatic @Implementation
        fun checkSelfPermission(context: Context, permission: String): Int = 0
    }
}
