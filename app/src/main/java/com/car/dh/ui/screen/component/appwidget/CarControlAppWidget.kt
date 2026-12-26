package com.car.dh.ui.screen.component.appwidget

import android.annotation.SuppressLint
import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.ImageProvider
import androidx.glance.LocalContext
import androidx.glance.LocalSize
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.appwidget.updateAll
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.size
import com.car.dh.R
import com.car.dh.app.DHApplication
import com.car.dh.app.GlobalConfig
import com.car.dh.app.LocalGlobalConfig
import com.car.dh.ui.screen.base.CarBaseController
import com.car.dh.ui.screen.base.CarDataBusDataObserver
import com.car.dh.ui.screen.base.SkyController
import com.car.dh.ui.screen.component.glance.ImageButton
import com.car.dh.ui.screen.component.glance.SectionTitleHeader
import com.car.dh.ui.screen.component.glance.AppWidgetUiCompat
import com.car.dh.ui.screen.component.glance.FunctionTileButton
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlin.ranges.coerceIn
import kotlin.times

/** 汽车控制小组件 **/
class CarControlAppWidget : GlanceAppWidgetReceiver() {

    override val glanceAppWidget: GlanceAppWidget = impl

    companion object {

        private val _driveModeIntFlow: MutableStateFlow<Int> = MutableStateFlow(0)

        val driveModeInt: StateFlow<Int> = _driveModeIntFlow.asStateFlow()

        fun updateDriveModeInt(value: Int) = _driveModeIntFlow.update { value }

        private val impl by lazy { CarControlAppWidgetImpl() }

        /** 更新所有的空调组件 **/
        @JvmStatic
        suspend fun updateAll() = impl.updateAll(DHApplication.singleton())

    }

}


/** 汽车控制微件实现 **/
class CarControlAppWidgetImpl : GlanceAppWidget() {

    override val sizeMode: SizeMode = SizeMode.Exact

    @SuppressLint("RestrictedApi")
    override suspend fun provideGlance(context: Context, id: GlanceId) {
        provideContent { CarControlAppWidgetContent() }
    }

}

/**
 * 汽车控制微件内容。
 *
 * 分区：驾驶模式（舒适/经济/运动）+ 天窗控制（打开/关闭/停止/透气）。
 * 控件尺寸随组件宽度等比缩放，兼容不同桌面格子；
 * 组件高度不足时压缩分区间距、隐藏分区标题。
 */
@Composable
@SuppressLint("RestrictedApi", "ResourceType")
private fun CarControlAppWidgetContent() {
    val dataVersion by CarDataBusDataObserver
        .dataChangeFlow
        .collectAsState(0L)
    key(dataVersion) {
        val globalConfig = LocalGlobalConfig.current
        val context = LocalContext.current
        val widgetSize = LocalSize.current
        val width = widgetSize.width
        val height = widgetSize.height
        val horizontalLayout = width > height * 1.45f
        val carControl = CarBaseController.singleton()
        val driveModeInt by CarControlAppWidget.driveModeInt.collectAsState()
        val tileBtnSize = minOf(
            (width * if (horizontalLayout) 0.105f else 0.5f).coerceIn(36.dp, 76.dp),
            (height * if (horizontalLayout) 0.34f else 0.22f).coerceIn(32.dp, 76.dp)
        )
        Column(
            modifier = GlanceModifier
                .cornerRadius(AppWidgetUiCompat.backgroundRadius(context))
                .run {
                    if (!globalConfig.isAirAppWidgetRenderBackground) this
                    else background(ImageProvider(R.drawable.bg_app_widget))
                }
                .fillMaxSize()
                .padding(if (horizontalLayout) 6.dp else 0.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            if (horizontalLayout) {
                Row(
                    modifier = GlanceModifier.fillMaxSize(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    DriveModeControlView(
                        modifier = GlanceModifier.defaultWeight(),
                        globalConfig = globalConfig,
                        driveModeInt = driveModeInt,
                        carControl = carControl,
                        tileBtnSize = tileBtnSize,
                    )
                    SkyWindowControlView(
                        modifier = GlanceModifier.defaultWeight(),
                        tileBtnSize = tileBtnSize,
                        globalConfig = globalConfig,
                    )
                }
            } else {
                Spacer(GlanceModifier.height(8.dp))
                Spacer(GlanceModifier.defaultWeight())
                DriveModeControlView(
                    globalConfig = globalConfig,
                    driveModeInt = driveModeInt,
                    carControl = carControl,
                    tileBtnSize = tileBtnSize,
                )
                SkyWindowControlView(
                    globalConfig = globalConfig,
                    tileBtnSize = tileBtnSize,
                )
                Spacer(GlanceModifier.defaultWeight())
            }
        }
    }
}

/**
 * 驾驶模式控制视图
 * @param modifier 修饰器
 * @param tileBtnSize 按钮尺寸
 * @param globalConfig 全局配置
 * @param driveModeInt 驾驶模式
 * @param carControl 车辆控制对象
 */
@Composable
private fun DriveModeControlView(
    modifier: GlanceModifier = GlanceModifier,
    tileBtnSize: Dp,
    globalConfig: GlobalConfig,
    driveModeInt: Int,
    carControl: CarBaseController
) {
    Column(GlanceModifier.then(modifier).fillMaxWidth()) {
        SectionTitleHeader(
            title = "驾驶模式",
            fontSize = 14.sp,
            titleColor = globalConfig.airAppWidgetSubTextColor,
        )
        Row(
            modifier = GlanceModifier
                .padding(top = 8.dp, start = 12.dp, end = 12.dp)
                .fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            FunctionTileButton(
                size = tileBtnSize,
                titleColor = globalConfig.airAppWidgetSubTextColor,
                active = driveModeInt == 0,
                icon = R.drawable.ic_drive_mode_default,
                onClick = {
                    carControl.setDriveMode(0)
                    CarControlAppWidget.updateDriveModeInt(0)
                },
            )
            Spacer(GlanceModifier.defaultWeight())
            FunctionTileButton(
                size = tileBtnSize,
                titleColor = globalConfig.airAppWidgetSubTextColor,
                active = driveModeInt == 1,
                icon = R.drawable.ic_drive_mode_eco,
                onClick = {
                    carControl.setDriveMode(1)
                    CarControlAppWidget.updateDriveModeInt(1)
                },
            )
            Spacer(GlanceModifier.defaultWeight())
            FunctionTileButton(
                size = tileBtnSize,
                titleColor = globalConfig.airAppWidgetSubTextColor,
                active = driveModeInt == 2,
                icon = R.drawable.ic_drive_mode_run,
                onClick = {
                    carControl.setDriveMode(2)
                    CarControlAppWidget.updateDriveModeInt(2)
                },
            )
        }
    }
}

/**
 * 天窗控制视图界面
 * @param tileBtnSize 按钮尺寸
 * @param globalConfig 全局配置读香
 */
@Composable
private fun SkyWindowControlView(
    modifier: GlanceModifier = GlanceModifier,
    tileBtnSize: Dp,
    globalConfig: GlobalConfig,
) {
    Column(GlanceModifier.then(modifier).fillMaxWidth()) {
        SectionTitleHeader(
            title = "天窗控制",
            modifier = GlanceModifier.padding(top = 12.dp),
            fontSize = 14.sp,
            titleColor = globalConfig.airAppWidgetSubTextColor,
        )
        Row(
            modifier = GlanceModifier
                .padding(top = 8.dp, start = 12.dp, end = 12.dp)
                .fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            FunctionTileButton(
                size = tileBtnSize,
                titleColor = globalConfig.airAppWidgetSubTextColor,
                active = false,
                icon = R.drawable.ic_sky_door_open,
                onClick = SkyController::open,
            )
            Spacer(GlanceModifier.defaultWeight())
            FunctionTileButton(
                size = tileBtnSize,
                titleColor = globalConfig.airAppWidgetSubTextColor,
                active = false,
                icon = R.drawable.ic_sky_door_close,
                onClick = SkyController::close,
            )
            Spacer(GlanceModifier.defaultWeight())
            FunctionTileButton(
                size = tileBtnSize,
                titleColor = globalConfig.airAppWidgetSubTextColor,
                active = false,
                icon = R.drawable.ic_sky_door_stop,
                onClick = SkyController::stop,
            )
            Spacer(GlanceModifier.defaultWeight())
            FunctionTileButton(
                size = tileBtnSize,
                titleColor = globalConfig.airAppWidgetSubTextColor,
                active = false,
                icon = R.drawable.ic_sky_door_fresh_air,
                onClick = SkyController::freshAir,
            )
        }
    }
}