package com.seniorenlauncher.data

import androidx.datastore.core.DataStoreFactory
import androidx.datastore.core.Serializer
import java.io.File
import java.io.InputStream
import java.io.OutputStream
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import kotlinx.coroutines.withTimeoutOrNull
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

/**
 * A screen that opens while a setting is being saved must still get the new value. DataStore before 1.3.0
 * could lose it (https://issuetracker.google.com/issues/431787506): Home then kept showing the old tiles.
 */
class SettingsUpdateTest {
    @get:Rule val folder = TemporaryFolder()

    /** Holds the save of "new" until [finish], like a slow disk. */
    private class SlowDisk : Serializer<String> {
        val saving = CompletableDeferred<Unit>()
        val finish = CompletableDeferred<Unit>()
        override val defaultValue = "old"
        override suspend fun readFrom(input: InputStream) = input.readBytes().decodeToString()
        override suspend fun writeTo(t: String, output: OutputStream) {
            if (t == "new") {
                saving.complete(Unit)
                finish.await()
            }
            output.write(t.toByteArray())
        }
    }

    @Test fun aScreenOpenedDuringASaveGetsTheNewValue() = runBlocking {
        val scope = CoroutineScope(Dispatchers.IO + SupervisorJob())
        try {
            val disk = SlowDisk()
            val store = DataStoreFactory.create(disk, scope = scope) { File(folder.root, "settings") }
            assertEquals("old", store.data.first())

            val save = scope.launch { store.updateData { "new" } }
            withTimeout(5_000) { disk.saving.await() }
            val seen = Channel<String>(Channel.UNLIMITED)
            scope.launch { store.data.collect { seen.send(it) } }
            // It may show the old value first, or nothing until the save is done.
            val shown = mutableListOf<String>()
            withTimeoutOrNull(1_000) { shown += seen.receive() }
            disk.finish.complete(Unit)
            withTimeout(5_000) { save.join() }
            withTimeoutOrNull(5_000) { while (shown.lastOrNull() != "new") shown += seen.receive() }
            assertEquals("what the screen got: $shown", "new", shown.lastOrNull())
        } finally {
            scope.cancel()
        }
    }
}
