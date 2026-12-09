package com.jpweytjens.barberfish

import android.app.Application
import androidx.test.core.app.ApplicationProvider
import com.jpweytjens.barberfish.extension.barberfishDataTypes
import io.hammerhead.karooext.KarooSystemService
import java.io.File
import javax.xml.parsers.DocumentBuilderFactory
import kotlinx.coroutines.flow.MutableStateFlow
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** extension_info.xml cannot name the Kotlin constants, so its type ids are pinned here. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class ExtensionInfoTest {
    private val app = ApplicationProvider.getApplicationContext<Application>()

    @Test
    fun xml_declares_the_type_ids_the_extension_registers() {
        // The extension's data type list is the authority; Gradle runs unit tests from the app
        // module.
        val dataTypes =
            DocumentBuilderFactory.newInstance()
                .newDocumentBuilder()
                .parse(File("src/main/res/xml/extension_info.xml"))
                .getElementsByTagName("DataType")
        val xmlTypeIds =
            (0 until dataTypes.length)
                .map { dataTypes.item(it).attributes.getNamedItem("typeId").nodeValue }
                .toSet()
        val registeredTypeIds =
            barberfishDataTypes(KarooSystemService(app), MutableStateFlow(null))
                .map { it.typeId }
                .toSet()
        assertEquals(registeredTypeIds, xmlTypeIds)
    }
}
