package com.dxyc.zwkfb


import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.CapturedAnimatedVisibility
import androidx.compose.animation.core.TransitionState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeContentPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.adaptive.ExperimentalMaterial3AdaptiveApi
import androidx.compose.material3.adaptive.currentWindowAdaptiveInfo
import androidx.compose.material3.adaptive.currentWindowAdaptiveInfoV2
import androidx.compose.material3.adaptive.currentWindowSize
import androidx.compose.material3.adaptive.layout.ListDetailPaneScaffold
import androidx.compose.material3.adaptive.layout.ListDetailPaneScaffoldDefaults
import androidx.compose.material3.adaptive.navigation.rememberListDetailPaneScaffoldNavigator
import androidx.compose.material3.adaptive.navigation3.rememberListDetailSceneStrategy
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.tooling.preview.Preview
import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.ui.NavDisplay
import androidx.window.core.layout.WindowSizeClass
import com.adamglin.compose.markdown.compose.Markdown
import com.adamglin.compose.markdown.compose.MarkdownColors
import com.adamglin.compose.markdown.compose.MarkdownTheme
import com.adamglin.compose.markdown.compose.markdown
import com.adamglin.compose.markdown.compose.rememberMarkdownState
import com.zwkfb.Greeting
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import org.jetbrains.compose.resources.painterResource
import zwkfbcs.app.shared.generated.resources.Res
import zwkfbcs.app.shared.generated.resources.compose_multiplatform

@Composable
@Preview
fun App() {
    MaterialTheme {
        var 显示信息对话框 by remember { mutableStateOf(false) }
        Column(
            modifier = Modifier
                .safeContentPadding()
                .fillMaxSize()
//                .verticalScroll(rememberScrollState())
            ,
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            轮廓安全文本字段限制长度为100()
            Button(
                onClick = {
                    显示信息对话框 = true
                }
            ) { Text("显示信息对话框") }
//            AdaptiveLayoutExample()

            val responseFlow: Flow<String> = flow {
                // 模拟从 LLM 接口逐段接收
                emit("# 标题\n")
                emit("这是**第一段**。\n")
                emit("- 列表项 1\n")
                emit("- 列表项 2\n")
                // ...
            }
            val markdown = """
                # 标题
                这是**第一段**。
                - 列表项 1
                - 列表项 2
            """.trimIndent()
            Message(markdown)

            StreamingReply(responseFlow)
            SimpleMonthCalendar()
            LongReply(responseFlow)
        }

        if (显示信息对话框){
//            信息对话框(
//                关闭请求回调 = {
//                    显示信息对话框 = false
//                },
//                忽略按钮单击回调 = {
//                    显示信息对话框 = false
//                },
//                取消按钮单击回调 ={
//                    显示信息对话框 = false
//                },
//                确定按钮单击回调 = {
//                    显示信息对话框 = false
//                }
//            )
        }
    }
}



@Composable
fun AdaptiveLayoutExample() {
    val adaptiveInfo = currentWindowAdaptiveInfoV2()
    val windowSizeClass = adaptiveInfo.windowSizeClass

    // 当窗口宽度至少达到“中等”类别时，认为是宽屏
    val isWideScreen = windowSizeClass.isWidthAtLeastBreakpoint(
        WindowSizeClass.WIDTH_DP_MEDIUM_LOWER_BOUND
    )

    if (isWideScreen) {
        // 宽屏：左右并排布局 (例如：列表 + 详情)
        Row {
            Text("宽屏")
        }
    } else {
        // 窄屏：单栏布局 (列表或详情只显示一个)
        Text("窄屏")
    }
}





//@Composable
//@Preview
//fun App() {
//    MaterialTheme {
//        var showContent by remember { mutableStateOf(false) }
//        Column(
//            modifier = Modifier
//                .background(MaterialTheme.colorScheme.primaryContainer)
//                .safeContentPadding()
//                .fillMaxSize(),
//            horizontalAlignment = Alignment.CenterHorizontally,
//        ) {
//            Button(onClick = { showContent = !showContent }) {
//                Text("点击我！")
//            }
//            AnimatedVisibility(showContent) {
//                val greeting = remember { Greeting().greet() }
//                Column(
//                    modifier = Modifier.fillMaxWidth(),
//                    horizontalAlignment = Alignment.CenterHorizontally,
//                ) {
//                    Image(painterResource(Res.drawable.compose_multiplatform), null)
//                    Text("Compose: $greeting")
//                }
//            }
//
//        }
//
//    }
//}

@Composable
fun Message(content: String) {
    MarkdownTheme(
        colors = if (isSystemInDarkTheme()) MarkdownColors.Dark else MarkdownColors.Light
    ) {
        SelectionContainer {
            Markdown(content)
        }
    }
}

@Composable
fun StreamingReply(chunks: Flow<String>) {
    val state = rememberMarkdownState()
    LaunchedEffect(chunks) {
        state.reset()
        chunks.collect { state.append(it) }
        state.finish()
    }
    Markdown(state.document)
}

// 长文档：每个顶层块对应一个惰性项，以 `key` 加上该块的稳定 ID 作为键。
@Composable
fun LongReply(chunks: Flow<String>) {
    val state = rememberMarkdownState()
    LaunchedEffect(chunks) {
        state.reset()
        chunks.collect { state.append(it) }
        state.finish()
    }
    LazyColumn {
        markdown(state.document, key = "reply")
    }
}