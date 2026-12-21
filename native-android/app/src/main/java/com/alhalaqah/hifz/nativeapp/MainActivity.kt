package com.alhalaqah.hifz.nativeapp

import android.os.Bundle
import android.view.Gravity
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity

/** Native entry point. This is a foundation, not the completed Hifz Track app. */
class MainActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setBackgroundColor(0xFF075B46.toInt())
            setPadding(24, 24, 24, 24)
        }
        root.addView(TextView(this).apply {
            text = "الحلقة — حفظ القرآن"
            textSize = 28f
            gravity = Gravity.CENTER
            setTextColor(0xFFFFE8B0.toInt())
        })
        root.addView(TextView(this).apply {
            text = "Native Android foundation"
            textSize = 16f
            gravity = Gravity.CENTER
            setTextColor(0xFFFFFFFF.toInt())
            setPadding(0, 16, 0, 0)
        })
        setContentView(root)
    }
}
