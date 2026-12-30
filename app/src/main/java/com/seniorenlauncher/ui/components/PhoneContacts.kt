package com.seniorenlauncher.ui.components

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.ContactsContract
import android.provider.Settings
import android.util.Log
import androidx.activity.compose.LocalActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.LifecycleOwner
import com.seniorenlauncher.R
import com.seniorenlauncher.util.i18n
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** The phone's own contacts (name, number) for a list to choose from. */
class PhoneContacts internal constructor(allowed: Boolean) {
    var allowed by mutableStateOf(allowed)
        internal set
    /** Null while they are being read. */
    var list by mutableStateOf<List<Pair<String, String>>?>(null)
        internal set
    internal var ask: () -> Unit = {}
}

private fun mayRead(context: Context) =
    ContextCompat.checkSelfPermission(context, Manifest.permission.READ_CONTACTS) == PackageManager.PERMISSION_GRANTED

/** Reads the contacts, asks for the permission when it is missing, and reads them as soon as it is given. */
@Composable
fun rememberPhoneContacts(): PhoneContacts {
    val context = LocalContext.current
    val activity = LocalActivity.current
    val contacts = remember { PhoneContacts(mayRead(context)) }
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { contacts.allowed = it }
    contacts.ask = {
        // After two refusals Android no longer shows its question: then only its settings page helps.
        val canAsk = activity == null || ActivityCompat.shouldShowRequestPermissionRationale(activity, Manifest.permission.READ_CONTACTS)
        if (canAsk) launcher.launch(Manifest.permission.READ_CONTACTS)
        else context.startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", context.packageName, null)))
    }
    LaunchedEffect(Unit) { if (!contacts.allowed) launcher.launch(Manifest.permission.READ_CONTACTS) }

    // Given on Android's settings page; a contact may also have been added in between.
    var visits by remember { mutableIntStateOf(0) }
    DisposableEffect(activity) {
        val lifecycle = (activity as? LifecycleOwner)?.lifecycle
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) { contacts.allowed = mayRead(context); visits++ }
        }
        lifecycle?.addObserver(observer)
        onDispose { lifecycle?.removeObserver(observer) }
    }
    LaunchedEffect(contacts.allowed, visits) {
        if (contacts.allowed) contacts.list = withContext(Dispatchers.IO) { read(context) }
    }
    return contacts
}

private fun read(context: Context): List<Pair<String, String>> {
    val name = ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME
    val number = ContactsContract.CommonDataKinds.Phone.NUMBER
    val found = mutableListOf<Pair<String, String>>()
    try {
        context.contentResolver.query(ContactsContract.CommonDataKinds.Phone.CONTENT_URI, arrayOf(name, number), null, null, "$name ASC")?.use {
            while (it.moveToNext()) found.add((it.getString(0) ?: continue) to (it.getString(1) ?: continue))
        }
    } catch (e: Exception) {
        Log.w("PhoneContacts", "can't read the contacts", e)
    }
    return found.distinctBy { it.second.replace(" ", "").replace("-", "") }
}

/** Instead of the list: the button that asks for the permission, or a turning wheel. */
@Composable
fun PhoneContactsMissing(contacts: PhoneContacts, modifier: Modifier = Modifier) {
    Box(modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        if (contacts.allowed) CircularProgressIndicator()
        else Button(onClick = { contacts.ask() }, modifier = Modifier.fillMaxWidth().heightIn(min = 80.dp), shape = RoundedCornerShape(40.dp)) {
            Text(i18n(R.string.toestemming_geven), fontSize = 20.sp, fontWeight = FontWeight.Black, textAlign = TextAlign.Center)
        }
    }
}
