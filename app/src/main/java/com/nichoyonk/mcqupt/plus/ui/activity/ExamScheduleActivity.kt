package com.nichoyonk.mcqupt.plus.ui.activity

import android.graphics.Typeface
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import androidx.core.view.updatePadding
import com.highcapable.betterandroid.ui.component.activity.AppViewsActivity
import com.highcapable.betterandroid.ui.extension.view.textColor
import com.highcapable.betterandroid.ui.extension.view.updateMargins
import com.highcapable.betterandroid.ui.extension.view.updatePadding
import com.highcapable.betterandroid.ui.extension.view.updateTypeface
import com.highcapable.hikage.extension.setContentView
import com.highcapable.hikage.widget.android.widget.LinearLayout
import com.highcapable.hikage.widget.android.widget.Space
import com.highcapable.hikage.widget.android.widget.TextView
import com.highcapable.yukihookapi.hook.log.YLog
import com.nichoyonk.mcqupt.plus.R
import com.nichoyonk.mcqupt.plus.bean.ExamItem
import android.R as AndroidR
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import okhttp3.OkHttpClient
import okhttp3.Request
import java.util.concurrent.TimeUnit

class ExamScheduleActivity : AppViewsActivity() {

    private val client = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(10, TimeUnit.SECONDS)
        .build()

    private val json = Json { ignoreUnknownKeys = true }

    private var loadingView: View? = null
    private var errorView: View? = null
    private var listContainer: android.widget.LinearLayout? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        findViewById<View>(AndroidR.id.content).setBackgroundResource(R.color.colorThemeBackground)

        setContentView {
            LinearLayout(
                lparams = LayoutParams(matchParent = true),
                init = { orientation = android.widget.LinearLayout.VERTICAL }
            ) {
                LinearLayout(
                    lparams = LayoutParams(widthMatchParent = true),
                    init = {
                        gravity = Gravity.CENTER or Gravity.START
                        setBackgroundResource(R.drawable.bg_permotion_round)
                        updatePadding(horizontal = 20.dp, vertical = 15.dp)
                        updateMargins(horizontal = 15.dp)
                        updateMargins(top = 15.dp)
                    }
                ) {
                    TextView(lparams = LayoutParams(widthMatchParent = true)) {
                        textSize = 22f
                        textColor = colorResource(R.color.colorTextGray)
                        text = stringResource(R.string.exam_schedule_title)
                        updateTypeface(Typeface.BOLD)
                    }
                    Space(lparams = LayoutParams(height = 5.dp))
                    TextView(lparams = LayoutParams(widthMatchParent = true)) {
                        textSize = 13f
                        alpha = 0.6f
                        textColor = colorResource(R.color.colorTextGray)
                        text = stringResource(R.string.exam_schedule_subtitle)
                    }
                }
                Space(lparams = LayoutParams(height = 5.dp))

                LinearLayout(
                    lparams = LayoutParams(matchParent = true),
                    init = {
                        id = R.id.exam_schedule_loading
                        gravity = Gravity.CENTER
                        updatePadding(top = 60.dp)
                    }
                ) {
                    TextView {
                        textSize = 14f
                        alpha = 0.5f
                        gravity = Gravity.CENTER
                        textColor = colorResource(R.color.colorTextGray)
                        text = "加载中..."
                    }
                }

                LinearLayout(
                    lparams = LayoutParams(matchParent = true),
                    init = {
                        id = R.id.exam_schedule_error
                        visibility = View.GONE
                        gravity = Gravity.CENTER
                        updatePadding(top = 60.dp)
                    }
                ) {
                    TextView {
                        alpha = 0.5f
                        textSize = 14f
                        gravity = Gravity.CENTER
                        textColor = colorResource(R.color.colorTextDark)
                    }
                }

                LinearLayout(
                    lparams = LayoutParams(widthMatchParent = true),
                    init = {
                        id = R.id.exam_schedule_list
                        orientation = android.widget.LinearLayout.VERTICAL
                        updateMargins(horizontal = 15.dp)
                    }
                )
            }
        }

        loadingView = findViewById(R.id.exam_schedule_loading)
        errorView = findViewById(R.id.exam_schedule_error)
        listContainer = findViewById(R.id.exam_schedule_list)

        loadExamSchedule()
    }

    private fun loadExamSchedule() {
        CoroutineScope(Dispatchers.IO).launch {
            val stuid = intent.getStringExtra("stuid") ?: ""
            if (stuid.isEmpty()) {
                YLog.error("未提供学号")
            withContext(Dispatchers.Main) { finishLoading("未提供学号") }
                return@launch
            }

            val request = Request.Builder()
                .url("http://jwzxm.cqupt.edu.cn/mjwzx2022/ks/data/json_stuKsap.php?xh=$stuid")
                .build()

            val response = runCatching { client.newCall(request).execute() }
                .onFailure {
                    YLog.error("网络请求失败", it)
                    withContext(Dispatchers.Main) { finishLoading("网络请求失败\n${it.message}") }
                }
                .getOrNull() ?: return@launch

            val body = response.body.string() ?: ""
            response.close()

            val result = runCatching {
                json.decodeFromString<com.nichoyonk.mcqupt.plus.bean.ExamScheduleResponse>(body)
            }.onFailure {
                YLog.error("数据解析失败", it)
                withContext(Dispatchers.Main) { finishLoading("数据解析失败\n${it.message}") }
            }.getOrNull() ?: return@launch

            if (result.code != 0) {
                YLog.error("API 返回错误: code=${result.code}, info=${result.info}")
                withContext(Dispatchers.Main) { finishLoading(result.info.ifEmpty { "数据获取失败" }) }
                return@launch
            }

            withContext(Dispatchers.Main) {
                loadingView?.visibility = View.GONE
                renderExamList(result.data)
            }
        }
    }

    private fun finishLoading(msg: String) {
        loadingView?.visibility = View.GONE
        val err = errorView ?: return
        err.visibility = View.VISIBLE
        (err as? ViewGroup)?.let {
            for (i in 0 until it.childCount) {
                (it.getChildAt(i) as? android.widget.TextView)?.text = msg
            }
        }
    }

    private fun renderExamList(items: List<ExamItem>) {
        val container = listContainer ?: return
        container.removeAllViews()
        if (items.isEmpty()) {
            finishLoading("暂无考试安排")
            return
        }
        items.forEachIndexed { index, item ->
            container.addView(createExamCard(item))
            if (index < items.size - 1) {
                container.addView(android.widget.Space(this).apply {
                    layoutParams = android.widget.LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT, 10
                    )
                })
            }
        }
    }

    private fun createExamCard(item: ExamItem): View {
        val card = android.widget.LinearLayout(this).apply {
            orientation = android.widget.LinearLayout.VERTICAL
            setBackgroundResource(R.drawable.bg_permotion_round)
            updatePadding(horizontal = 18, vertical = 15)
        }

        val header = android.widget.LinearLayout(this).apply {
            orientation = android.widget.LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER or Gravity.START
            layoutParams = android.widget.LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply { bottomMargin = 8 }
        }

        val nameTv = android.widget.TextView(this).apply {
            textSize = 17f
            setTextColor(this@ExamScheduleActivity.getColor(R.color.colorTextGray))
            typeface = Typeface.DEFAULT_BOLD
            text = item.kcmc
            layoutParams = android.widget.LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f
            )
        }
        header.addView(nameTv)

        val badge = android.widget.TextView(this).apply {
            textSize = 11f
            setTextColor(this@ExamScheduleActivity.getColor(R.color.white))
            text = item.ksType
            setBackgroundResource(R.drawable.bg_orange_round)
            updatePadding(horizontal = 8, vertical = 3)
            layoutParams = android.widget.LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply { marginStart = 8 }
        }
        header.addView(badge)
        card.addView(header)

        val infoItems = listOf(
            "时间" to item.ksTime,
            "日期" to item.ksDate,
            "教室" to item.classroom,
            "课程编号" to item.kcbh,
            "教学班" to item.jxb
        )

        infoItems.forEach { (label, value) ->
            val row = android.widget.LinearLayout(this).apply {
                orientation = android.widget.LinearLayout.HORIZONTAL
                layoutParams = android.widget.LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
                ).apply { topMargin = 4 }
            }

            val labelTv = android.widget.TextView(this).apply {
                textSize = 13f
                alpha = 0.5f
                setTextColor(this@ExamScheduleActivity.getColor(R.color.colorTextDark))
                text = label
                minimumWidth = 60
                layoutParams = android.widget.LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT
                ).apply { marginEnd = 8 }
            }
            row.addView(labelTv)

            val valueTv = android.widget.TextView(this).apply {
                textSize = 13f
                setTextColor(this@ExamScheduleActivity.getColor(R.color.colorTextGray))
                text = value
                layoutParams = android.widget.LinearLayout.LayoutParams(
                    0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f
                )
            }
            row.addView(valueTv)
            card.addView(row)
        }

        return card
    }
}
