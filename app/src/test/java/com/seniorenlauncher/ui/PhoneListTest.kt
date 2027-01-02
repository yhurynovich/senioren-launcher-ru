package com.seniorenlauncher.ui

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.isEnabled
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.click
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.dp
import com.seniorenlauncher.CloseDatabase
import com.seniorenlauncher.data.model.QuickContact
import com.seniorenlauncher.ui.screens.AllContactsList
import com.seniorenlauncher.ui.screens.ContactSort
import com.seniorenlauncher.ui.screens.DeviceContact
import com.seniorenlauncher.ui.screens.withOwnContacts
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** The Phone screen's lists: the address book and the launcher's own contacts together. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w400dp-h1600dp")
class PhoneListTest {
    @get:Rule(order = 0) val closeDatabase = CloseDatabase()
    @get:Rule(order = 1) val rule = createAndroidComposeRule<ComponentActivity>()

    private val device = listOf(DeviceContact("Me", "+31600000001", isMe = true), DeviceContact("A. Jansen", "0612345678", "content://a"), DeviceContact("Taxi", "555"))
    private val zoe = QuickContact(id = 1, name = "Zoe", phoneNumber = "+31698765432", photoUri = "file:///z.jpg")
    private val anna = QuickContact(id = 2, name = "Anna", phoneNumber = "+31612345678")

    @Test fun ownContactsAreInTheList() {
        val all = withOwnContacts(device, listOf(zoe, anna))
        assertEquals(listOf("Me", "Anna", "Taxi", "Zoe"), all.map { it.name })
        assertEquals("the address book's photo stays when the launcher has none", "content://a", all[1].photoUri)
        assertEquals("file:///z.jpg", all[3].photoUri)
        assertEquals(listOf("Zoe"), all.filter { it.onlyHere }.map { it.name })
        assertEquals("my own number keeps its name", "Me", withOwnContacts(device, listOf(anna.copy(phoneNumber = "+31600000001"))).first().name)
        assertEquals("a short number is not a part of a longer one", 4, withOwnContacts(device, listOf(anna.copy(phoneNumber = "5678"))).size)
        assertEquals(device, withOwnContacts(device, emptyList()))
    }

    private fun show(own: List<QuickContact>) = rule.setContent {
        AllContactsList(own, withOwnContacts(device, own), null, sort = ContactSort.MostUsed, onToggleFavorite = {}, onContactSelected = {}, onSetMyNumber = {})
    }
    private fun top(name: String) = rule.onNodeWithText(name, useUnmergedTree = true).assertIsDisplayed().fetchSemanticsNode().positionInRoot.y

    @Test fun theCaregiversOrder() {
        show(listOf(zoe, anna))
        assertTrue("Zoe is placed first", top("Zoe") < top("Anna") && top("Anna") < top("Taxi"))
    }

    /** Me and the Taxi can be starred; Zoe is only in the launcher and Anna gets the SOS. */
    @Test fun oneTapCannotRemoveAnSosContact() {
        show(listOf(zoe, anna.copy(isSosContact = true)))
        // The star is the only button in a row without words.
        rule.onAllNodes(hasClickAction() and isEnabled() and androidx.compose.ui.test.SemanticsMatcher("no words") {
            it.config.getOrElseNullable(androidx.compose.ui.semantics.SemanticsProperties.Text) { null }.isNullOrEmpty() &&
                it.config.getOrElseNullable(androidx.compose.ui.semantics.SemanticsProperties.EditableText) { null } == null
        }).assertCountEquals(2)
    }

    /** The star that can't be pressed is part of the row, but a tap on it must not start a call. */
    @Test fun aTapOnAFixedStarDoesNotCall() {
        val called = mutableListOf<String>()
        rule.setContent {
            AllContactsList(listOf(zoe), withOwnContacts(device, listOf(zoe)), null, sort = ContactSort.MostUsed, onToggleFavorite = {}, onContactSelected = { called += it }, onSetMyNumber = {})
        }
        val row = rule.onNode(hasClickAction() and androidx.compose.ui.test.hasText("Zoe"))
        row.performTouchInput { click(androidx.compose.ui.geometry.Offset(width - 44.dp.toPx(), height / 2f)) }
        rule.waitForIdle()
        assertEquals(emptyList<String>(), called)
        row.performTouchInput { click(androidx.compose.ui.geometry.Offset(width / 2f, height / 2f)) }
        rule.waitForIdle()
        assertEquals(listOf("+31698765432"), called)
    }
}
