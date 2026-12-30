
package com.example.helloworld

import android.os.Bundle
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.view.View
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity

class MainActivity : AppCompatActivity() {

    private lateinit var root: LinearLayout
    private lateinit var content: LinearLayout

    private val bg = Color.rgb(13, 13, 20)
    private val cardBg = Color.rgb(28, 28, 42)
    private val accent = Color.rgb(185, 165, 255)
    private val white = Color.WHITE
    private val muted = Color.rgb(155, 153, 175)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        root = LinearLayout(this)
        root.orientation = LinearLayout.VERTICAL
        root.setBackgroundColor(bg)

        content = LinearLayout(this)
        content.orientation = LinearLayout.VERTICAL
        content.setPadding(24, 28, 24, 20)

        val scroll = android.widget.ScrollView(this)
        scroll.addView(content)

        root.addView(
            scroll,
            LinearLayout.LayoutParams(0, 0, 1f)
        )

        val nav = LinearLayout(this)
        nav.orientation = LinearLayout.HORIZONTAL
        nav.gravity = Gravity.CENTER
        nav.setBackgroundColor(cardBg)

        root.addView(
            nav,
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                68
            )
        )

        setContentView(root)

        showHome()

        val tabs = listOf("Home", "Gallery", "Studio", "Player", "Safe")

        for (tab in tabs) {
            val button = TextView(this)
            button.text = tab
            button.textSize = 11f
            button.setTextColor(accent)
            button.gravity = Gravity.CENTER
            button.setPadding(4, 8, 4, 8)

            nav.addView(
                button,
                LinearLayout.LayoutParams(0, 68, 1f)
            )

            button.setOnClickListener {
                when (tab) {
                    "Home" -> showHome()
                    "Gallery" -> showPage(
                        "Gallery",
                        "Your photos and videos will appear here."
                    )
                    "Studio" -> showPage(
                        "Banbhan Studio",
                        "Your video editing workspace."
                    )
                    "Player" -> showPage(
                        "Banbhan Player",
                        "Your music and video player."
                    )
                    "Safe" -> showPage(
                        "Safe Folder",
                        "Your private media space."
                    )
                }
            }
        }
    }

    private fun showHome() {
        content.removeAllViews()

        addText("BANBHAN", 14f, accent, true)
        addText("Your media universe.", 28f, white, true)
        addSpace(28)

        addText("EXPLORE", 12f, muted, true)
        addSpace(12)

        addCard(
            "▣  Your Gallery",
            "Memories, organized beautifully"
        )

        addCard(
            "▶  Banbhan Studio",
            "Create something amazing"
        )

        addCard(
            "🔒  Safe Folder",
            "Your private space"
        )

        addSpace(28)
        addText("RECENTLY PLAYED", 12f, muted, true)
        addSpace(12)

        addCard(
            "No media played yet",
            "Your recent videos will appear here"
        )
    }

    private fun showPage(title: String, message: String) {
        content.removeAllViews()

        addText("BANBHAN", 14f, accent, true)
        addSpace(30)
        addText(title, 28f, white, true)
        addSpace(16)
        addText(message, 16f, muted, false)
        addSpace(30)

        addCard(
            "Coming Soon",
            "This feature will be added in the next update."
        )
    }

    private fun addText(
        text: String,
        size: Float,
        color: Int,
        bold: Boolean
    ) {
        val view = TextView(this)
        view.text = text
        view.textSize = size
        view.setTextColor(color)

        if (bold) {
            view.typeface = Typeface.DEFAULT_BOLD
        }

        content.addView(view)
    }

    private fun addSpace(height: Int) {
        val space = View(this)

        content.addView(
            space,
            LinearLayout.LayoutParams(
                1,
                height
            )
        )
    }

    private fun addCard(title: String, subtitle: String) {
        val card = LinearLayout(this)
        card.orientation = LinearLayout.VERTICAL
        card.setPadding(18, 18, 18, 18)

        val shape = GradientDrawable()
        shape.setColor(cardBg)
        shape.cornerRadius = 32f
        card.background = shape

        val titleView = TextView(this)
        titleView.text = title
        titleView.textSize = 18f
        titleView.setTextColor(white)
        titleView.typeface = Typeface.DEFAULT_BOLD

        val subtitleView = TextView(this)
        subtitleView.text = subtitle
        subtitleView.textSize = 13f
        subtitleView.setTextColor(muted)

        card.addView(titleView)
        card.addView(subtitleView)

        val params = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        )

        params.bottomMargin = 14

        content.addView(card, params)
    }
}
