package ru.linew.spotify.organiser

import android.content.ContextWrapper
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File
import javax.crypto.AEADBadTagException

class AndroidSessionStorageTest {
    @get:Rule val folder = TemporaryFolder()

    @Test
    fun encryptedRecordCanBeReopenedAndTamperingIsDetected() {
        val context = object : ContextWrapper(InstrumentationRegistry.getInstrumentation().targetContext) {
            override fun getNoBackupFilesDir(): File = folder.root
        }
        val sample = "sample-access-token/sample-refresh-token"
        val storage = AndroidSessionStorage(context)
        storage.write(sample)
        val record = folder.root.listFiles()!!.single()
        val bytes = record.readBytes()
        assertFalse(bytes.decodeToString().contains(sample))
        val reopened = AndroidSessionStorage(context)
        assertEquals(sample, reopened.read())
        bytes[bytes.lastIndex] = (bytes.last().toInt() xor 1).toByte()
        record.writeBytes(bytes)
        try {
            reopened.read()
            throw AssertionError("Tampered record was accepted")
        } catch (_: AEADBadTagException) {
            // Android Keystore verified the GCM authentication tag.
        }
        storage.write(null)
        assertEquals("", reopened.read())
    }
}
