package com.expenseinterceptor.ui

import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performSemanticsAction
import com.expenseinterceptor.ui.components.SMS_DISCLOSURE
import com.expenseinterceptor.ui.main.MainActivity
import dagger.hilt.android.testing.HiltAndroidRule
import dagger.hilt.android.testing.HiltAndroidTest
import dagger.hilt.android.testing.HiltTestApplication
import org.junit.Rule
import org.junit.Test
import org.junit.rules.RuleChain
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** Without SMS access the app explains itself first, and still works if the user says no. */
@HiltAndroidTest
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = HiltTestApplication::class, qualifiers = "w411dp-h2400dp")
class FirstRunTest {

  private val hilt = HiltAndroidRule(this)
  private val compose = createAndroidComposeRule<MainActivity>()

  @get:Rule val chain: RuleChain = RuleChain.outerRule(hilt).around(compose)

  @Test
  fun `the disclosure comes first and declining still opens the app`() {
    compose.onNodeWithText(SMS_DISCLOSURE).assertExists()
    compose.onNodeWithText("Privacy policy").assertExists()
    compose
      .onNodeWithText("Not now, I will add payments myself")
      .performSemanticsAction(SemanticsActions.OnClick)
    compose.onNodeWithText("No transactions in this period").assertExists()
  }
}
