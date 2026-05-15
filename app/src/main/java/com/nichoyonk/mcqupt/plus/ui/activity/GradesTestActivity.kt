package com.nichoyonk.mcqupt.plus.ui.activity

import android.os.Bundle
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity

class GradesTestActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val tv = TextView(this).apply {
            text = "我的考试 - 测试页面"
            textSize = 24f
        }
        setContentView(tv)
    }
}
