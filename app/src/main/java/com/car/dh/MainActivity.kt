package com.car.dh

import android.content.res.Configuration
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.core.view.WindowInsetsControllerCompat
import com.car.dh.ui.screen.air.AirControlScreen
import com.car.dh.ui.screen.base.CarBaseControlScreen
import com.car.dh.ui.screen.base.CarDataBusDataObserver
import com.car.dh.ui.screen.base.SkyControlScreen
import com.car.dh.ui.theme.DHCarInfoTheme


class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            DHCarInfoTheme {
                SideEffect {
                    WindowInsetsControllerCompat(window, window.decorView)
                        .isAppearanceLightStatusBars = false
                }
                Scaffold(
                    modifier = Modifier.fillMaxSize(),
                    containerColor = DHCarInfoTheme.bg
                ) { innerPadding ->
                    ActivityContentView(Modifier.padding(innerPadding))
                }
            }
        }
    }

    @Composable
    private fun ActivityContentView(modifier: Modifier = Modifier) {
        val isLandscape = LocalConfiguration.current.orientation ==
                Configuration.ORIENTATION_LANDSCAPE
        when {
            isLandscape ->
                LandscapeContentView(modifier = modifier)

            else -> PortraitContentView(modifier = modifier)
        }
    }

    /**
     * 横屏显示的内容视图
     * @param modifier 修饰器
     */
    @Composable
    private fun LandscapeContentView(modifier: Modifier = Modifier) {
        BoxWithConstraints(
            modifier = Modifier
                .then(modifier)
                .fillMaxSize()
        ) {
            // 1920×720 的有效内容区通常约为 960×360dp。
            // 左侧空调保留 40%，右侧设置获得 60%，避免设置卡片被压窄。
            val settingsWeight = if (maxWidth >= 900.dp) 0.60f else 0.56f
            val airWeight = 1f - settingsWeight

            Row(modifier = Modifier.fillMaxSize()) {
                AirControlScreen(
                    modifier = Modifier
                        .weight(airWeight)
                        .fillMaxHeight()
                )

                Column(
                    modifier = Modifier
                        .weight(settingsWeight)
                        .fillMaxHeight()
                ) {
                    // 天窗操作区固定在上方，不参与下方设置列表的滚动。
                    SkyControlScreen(
                        modifier = Modifier.fillMaxWidth()
                    )

                    // 设置列表单独滚动，且不再把天窗卡片一起卷走。
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .verticalScroll(rememberScrollState())
                    ) {
                        CarBaseControlScreen(
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        }
    }

    /**
     * 竖屏显示的内容视图
     * @param modifier 修饰器
     */
    @Composable
    private fun PortraitContentView(modifier: Modifier = Modifier) {
        Column(
            Modifier
                .then(modifier)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
        ) {
            val screenHeight =
                LocalWindowInfo.current.containerDpSize.height
            AirControlScreen(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(screenHeight / 2f)
            )
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                val dataVersion by CarDataBusDataObserver
                    .dataChangeFlow
                    .collectAsStateWithLifecycle()
                key(dataVersion) {
                    SkyControlScreen()
                    CarBaseControlScreen()
                }
            }
        }
    }

}