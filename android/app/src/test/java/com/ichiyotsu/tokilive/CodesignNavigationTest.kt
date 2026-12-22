package com.ichiyotsu.tokilive

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w412dp-h915dp-xxhdpi")
class CodesignNavigationTest {
    @get:Rule val rule = createComposeRule()

    @Test fun previewAndSettingsAreReachableWithoutLogin() {
        val vm = LiveViewModel(RuntimeEnvironment.getApplication()).apply { room = "" }
        rule.setContent { TokiTheme(dark = false, dynamic = false) { TokiApp(vm) } }
        rule.onNodeWithText("连接").assertIsNotEnabled()
        rule.onNodeWithText("预览示例弹幕").performClick()
        rule.runOnIdle { assertTrue(vm.messages.isNotEmpty()) }
        rule.onNodeWithText("直播间数据").performClick()
        rule.onNodeWithText("本场点赞").assertIsDisplayed()
        rule.onNodeWithText("设置").performClick()
        rule.onNodeWithText("账号").assertIsDisplayed()
    }
}
