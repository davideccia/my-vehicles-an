package com.davideccia.myvehicles.ui.component

import android.app.LocaleManager
import android.os.LocaleList
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.davideccia.myvehicles.data.Attachment
import com.davideccia.myvehicles.ui.theme.MyVehiclesTheme
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File

@RunWith(AndroidJUnit4::class)
class AttachmentChipTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private val sampleAttachment = Attachment(
        id = "a1",
        ownerType = "VEHICLE",
        ownerId = "v1",
        collection = "generic",
        fileName = "doc.pdf",
        mimeType = "application/pdf",
        sizeBytes = 1024L,
        localPath = "/tmp/doc.pdf",
        createdAt = 0L
    )

    @Before
    fun setEnglishLocale() {
        InstrumentationRegistry.getInstrumentation().targetContext
            .getSystemService(LocaleManager::class.java)
            .applicationLocales = LocaleList.forLanguageTags("en")
        composeTestRule.waitForIdle()
    }

    @Test
    fun chip_removeIcon_showsConfirmDialogAndDoesNotRemoveImmediately() {
        var removed = false
        composeTestRule.setContent {
            MyVehiclesTheme {
                AttachmentChip(
                    att = sampleAttachment,
                    file = File("/tmp/doc.pdf"),
                    onOpen = {},
                    onSave = {},
                    onRemove = { removed = true }
                )
            }
        }
        composeTestRule.onNodeWithContentDescription("Remove attachment").performClick()
        composeTestRule.onNodeWithText("Confirm deletion").assertIsDisplayed()
        assert(!removed) { "onRemove must not be called before confirmation" }
    }

    @Test
    fun chip_confirmDialog_deleteCallsOnRemove() {
        var removed = false
        composeTestRule.setContent {
            MyVehiclesTheme {
                AttachmentChip(
                    att = sampleAttachment,
                    file = File("/tmp/doc.pdf"),
                    onOpen = {},
                    onSave = {},
                    onRemove = { removed = true }
                )
            }
        }
        composeTestRule.onNodeWithContentDescription("Remove attachment").performClick()
        composeTestRule.onNodeWithText("Delete").performClick()
        assert(removed) { "onRemove must be invoked after Delete is tapped" }
    }

    @Test
    fun chip_confirmDialog_cancelDoesNotCallOnRemove() {
        var removed = false
        composeTestRule.setContent {
            MyVehiclesTheme {
                AttachmentChip(
                    att = sampleAttachment,
                    file = File("/tmp/doc.pdf"),
                    onOpen = {},
                    onSave = {},
                    onRemove = { removed = true }
                )
            }
        }
        composeTestRule.onNodeWithContentDescription("Remove attachment").performClick()
        composeTestRule.onNodeWithText("Cancel").performClick()
        assert(!removed) { "onRemove must not be invoked after Cancel" }
    }

    @Test
    fun singleSlot_removeIcon_showsConfirmDialogAndDoesNotRemoveImmediately() {
        var removed = false
        composeTestRule.setContent {
            MyVehiclesTheme {
                SingleFileAttachmentSlot(
                    att = sampleAttachment,
                    file = File("/tmp/doc.pdf"),
                    onAdd = {},
                    onOpen = {},
                    onSave = {},
                    onRemove = { removed = true }
                )
            }
        }
        composeTestRule.onNodeWithContentDescription("Remove attachment").performClick()
        composeTestRule.onNodeWithText("Confirm deletion").assertIsDisplayed()
        assert(!removed) { "onRemove must not be called before confirmation" }
    }

    @Test
    fun singleSlot_confirmDialog_deleteCallsOnRemove() {
        var removed = false
        composeTestRule.setContent {
            MyVehiclesTheme {
                SingleFileAttachmentSlot(
                    att = sampleAttachment,
                    file = File("/tmp/doc.pdf"),
                    onAdd = {},
                    onOpen = {},
                    onSave = {},
                    onRemove = { removed = true }
                )
            }
        }
        composeTestRule.onNodeWithContentDescription("Remove attachment").performClick()
        composeTestRule.onNodeWithText("Delete").performClick()
        assert(removed) { "onRemove must be invoked after Delete is tapped" }
    }

    @Test
    fun singleSlot_confirmDialog_cancelDoesNotCallOnRemove() {
        var removed = false
        composeTestRule.setContent {
            MyVehiclesTheme {
                SingleFileAttachmentSlot(
                    att = sampleAttachment,
                    file = File("/tmp/doc.pdf"),
                    onAdd = {},
                    onOpen = {},
                    onSave = {},
                    onRemove = { removed = true }
                )
            }
        }
        composeTestRule.onNodeWithContentDescription("Remove attachment").performClick()
        composeTestRule.onNodeWithText("Cancel").performClick()
        assert(!removed) { "onRemove must not be invoked after Cancel" }
    }
}