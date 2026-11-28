package com.slh.keyboard

import android.content.Intent
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.provider.Settings
import android.view.inputmethod.InputMethodManager
import android.widget.Button
import android.widget.LinearLayout
import android.widget.Switch
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity

class MainActivity : AppCompatActivity() {

    private lateinit var prefs: PrefsManager

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)
        prefs = PrefsManager(this)

        findViewById<Button>(R.id.btnEnableKb).setOnClickListener {
            startActivity(Intent(Settings.ACTION_INPUT_METHOD_SETTINGS))
        }

        findViewById<Button>(R.id.btnSelectKb).setOnClickListener {
            val imm = getSystemService(INPUT_METHOD_SERVICE) as InputMethodManager
            imm.showInputMethodPicker()
        }

        buildThemeButtons()
        bindSwitches()
    }

    private fun buildThemeButtons() {
        val container = findViewById<LinearLayout>(R.id.themeButtonsContainer)
        container.removeAllViews()

        PrefsManager.THEMES.forEach { theme ->
            val btn = Button(this).apply {
                val activeMark = if (prefs.themeId == theme.id) "  ✓" else ""
                text = "🎨 ${theme.name}$activeMark"
                setTextColor(Color.parseColor(theme.textHex))
                textSize = 14f
                background = GradientDrawable().apply {
                    setColor(Color.parseColor(theme.keyHex))
                    cornerRadius = 22f
                    setStroke(
                        if (prefs.themeId == theme.id) 4 else 2,
                        Color.parseColor(if (prefs.themeId == theme.id) theme.goldHex else theme.accentHex)
                    )
                }
                val lp = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply { setMargins(0, 0, 0, 12) }
                layoutParams = lp
                setOnClickListener {
                    prefs.themeId = theme.id
                    buildThemeButtons()
                    Toast.makeText(this@MainActivity, "تم تفعيل ثيم ${theme.name}", Toast.LENGTH_SHORT).show()
                }
            }
            container.addView(btn)
        }
    }

    private fun bindSwitches() {
        findViewById<Switch>(R.id.swNumRow).apply {
            isChecked = prefs.showNumRow
            setOnCheckedChangeListener { _, checked -> prefs.showNumRow = checked }
        }
        findViewById<Switch>(R.id.swPredictions).apply {
            isChecked = prefs.predictionsEnabled
            setOnCheckedChangeListener { _, checked -> prefs.predictionsEnabled = checked }
        }
        findViewById<Switch>(R.id.swAutoCorrect).apply {
            isChecked = prefs.autoCorrectEnabled
            setOnCheckedChangeListener { _, checked -> prefs.autoCorrectEnabled = checked }
        }
        findViewById<Switch>(R.id.swSound).apply {
            isChecked = prefs.soundEnabled
            setOnCheckedChangeListener { _, checked -> prefs.soundEnabled = checked }
        }
        findViewById<Switch>(R.id.swVibrate).apply {
            isChecked = prefs.vibrateEnabled
            setOnCheckedChangeListener { _, checked -> prefs.vibrateEnabled = checked }
        }
        findViewById<Switch>(R.id.swIncognito).apply {
            isChecked = prefs.incognitoMode
            setOnCheckedChangeListener { _, checked -> prefs.incognitoMode = checked }
        }
    }
}
