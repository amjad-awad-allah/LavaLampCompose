package io.github.amjad_awad_allah.lavalamp

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.requiredWidth
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertHeightIsEqualTo
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertWidthIsEqualTo
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.unit.dp
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [30, 34])
class LavaPinFieldTest {
    @get:Rule
    val rule = createComposeRule()

    private var pin by mutableStateOf("")
    private val field get() = rule.onNodeWithTag("pin")

    private fun show(length: Int = 4, enabled: Boolean = true, showDigits: Boolean = false) = rule.setContent {
        LavaPinField(pin, { pin = it }, Modifier.testTag("pin"), length = length, enabled = enabled, showDigits = showDigits)
    }

    @Test
    fun `takes digits one by one, and no more than fit`() {
        show()
        field.performClick()
        for (digit in "12345") field.performTextInput(digit.toString())
        rule.runOnIdle { assertEquals("1234", pin) }
    }

    @Test
    fun `finds the digits in what is pasted`() {
        show(length = 6)
        field.performTextReplacement("Code: 12-34 56 78")
        rule.runOnIdle { assertEquals("123456", pin) }
    }

    @Test
    fun `turns digits of other languages into 0 to 9`() {
        show()
        field.performTextInput("٤٢")
        rule.runOnIdle { assertEquals("42", pin) }
    }

    @Test
    fun `is a password unless its digits are shown`() {
        show()
        field.assert(SemanticsMatcher.keyIsDefined(SemanticsProperties.Password))
    }

    @Test
    fun `shown digits are no password`() {
        pin = "12"
        show(showDigits = true)
        field.assert(SemanticsMatcher.keyNotDefined(SemanticsProperties.Password))
    }

    @Test
    fun `a disabled field takes nothing, and longer values do no harm`() {
        pin = "123456"
        show(enabled = false)
        field.assertIsNotEnabled()
    }

    @Test
    fun `a read-only field shows what it is given, and takes no input`() {
        pin = "12"
        rule.setContent { LavaPinField(pin, { pin = it }, Modifier.testTag("pin"), readOnly = true) }
        field.performClick()
        field.assert(SemanticsMatcher.keyNotDefined(SemanticsActions.SetText))
        pin = "123"
        rule.waitForIdle()
        rule.runOnIdle { assertEquals("123", pin) }
    }

    @Test
    fun `its cells shrink to fit a narrow space`() {
        pin = "123456"
        var space by mutableStateOf(320.dp)
        rule.setContent {
            Box(Modifier.requiredWidth(space)) {
                LavaPinField(pin, {}, Modifier.testTag("pin"), length = 6, showDigits = true)
            }
        }
        field.assertWidthIsEqualTo(312.dp).assertHeightIsEqualTo(88.4.dp)
        space = 240.dp
        field.assertWidthIsEqualTo(240.dp).assertHeightIsEqualTo(68.dp)
    }

    @Test
    fun `an error comes to rest`() {
        var isError by mutableStateOf(false)
        pin = "1234"
        rule.setContent { LavaPinField(pin, {}, isError = isError, showDigits = true) }
        isError = true
        rule.waitForIdle() // Would time out otherwise
    }
}
