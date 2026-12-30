package dev.builderapp.pocket

import android.app.Activity
import android.os.Bundle
import android.view.Gravity
import android.widget.TextView

class MainActivity : Activity() {
    override fun onCreate(state: Bundle?) {
        super.onCreate(state)
        setContentView(TextView(this).apply {
            gravity = Gravity.CENTER
            textSize = 24f
            setBackgroundColor(0xff101b1a.toInt())
            setTextColor(0xff67edb8.toInt())
            text = "Compiled from Kotlin"
        })
    }
}
