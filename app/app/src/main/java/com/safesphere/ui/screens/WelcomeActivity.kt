package com.safesphere.ui.screens

import android.app.Activity
import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import com.safesphere.ui.shield.AnimatedShieldView
import com.safesphere.ui.shield.ShieldState

/**
 * SECOND screen: how SafeSphere works + the agreement, written for the role chosen on the first screen.
 *  Teen   -> teen wording and ONE box: "I'm the teen and I agree".
 *  Parent -> parent wording and ONE box: "I'm the parent and I agree".
 * "Continue" unlocks when that box is ticked.
 *
 * This screen is no longer the app's first screen. If something opens it without coming from the role
 * screen (for example after a reset), it sends the user back to the role screen.
 */
class WelcomeActivity : Activity() {

    companion object {
        const val EXTRA_FROM_ROLE = "from_role"
    }

    private var agreed = false
    private lateinit var counter: TextView
    private lateinit var continueButton: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (!intent.getBooleanExtra(EXTRA_FROM_ROLE, false)) {
            startActivity(
                Intent(this, RoleActivity::class.java)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
            )
            finish()
            return
        }
        val ctx = this
        val isParent = AppPrefs.getRole(this) == AppPrefs.ROLE_PARENT
        fun dp(v: Int) = UiKit.dp(ctx, v)

        // ---- back to the role screen ----
        val back = UiKit.roundIcon(ctx, "←", 40, "#E7EEFF", UiKit.INK, 18f).apply {
            setOnClickListener { finish() }
        }

        // ---- hero ----
        val shield = AnimatedShieldView(this).apply {
            layoutParams = LinearLayout.LayoutParams(dp(72), dp(72)).apply { gravity = Gravity.CENTER_HORIZONTAL }
            setState(ShieldState.ON)
        }
        val name = UiKit.text(ctx, "SafeSphere", 28f, UiKit.INK, bold = true).apply { gravity = Gravity.CENTER }
        UiKit.topMargin(ctx, name, 12)
        val tagline = UiKit.text(ctx, "Protection they can see through.", 14f, UiKit.MUTED)
            .apply { gravity = Gravity.CENTER }
        UiKit.topMargin(ctx, tagline, 4)
        val badge = UiKit.pill(
            ctx, if (isParent) "● FOR PARENTS" else "● FOR TEENS", UiKit.BLUE_DARK, UiKit.BLUE_SOFT, 11f
        ).apply {
            layoutParams = LinearLayout.LayoutParams(UiKit.WRAP, UiKit.WRAP).apply {
                gravity = Gravity.CENTER_HORIZONTAL
                topMargin = dp(12)
            }
        }

        // ---- how it works (different words for the teen and the parent) ----
        val subtitleText = if (isParent) "What SafeSphere does for your family" else "What SafeSphere does on your phone"
        val howTitles = UiKit.vertical(this).apply {
            layoutParams = LinearLayout.LayoutParams(0, UiKit.WRAP, 1f)
            addView(UiKit.text(ctx, "How it works", 18f, UiKit.INK, bold = true))
            addView(UiKit.text(ctx, subtitleText, 12f, UiKit.MUTED))
        }
        val rows = if (isParent) listOf(
            "We block adult websites on your teen's phone" to
                    "Filters out harmful content across every browser and app.",
            "We never read or store messages" to
                    "Your teen's chats, photos and personal texts stay private. You never see them.",
            "You see weekly counts, not content" to
                    "How many things were blocked, when, and whether protection is on, paused or off."
        ) else listOf(
            "We block adult websites" to
                    "Filters out harmful content across every browser and app on this phone.",
            "We never read or store your messages" to
                    "Texts are checked on your phone only. Nothing you write or receive is saved or sent.",
            "Your parent only sees counts, not content" to
                    "They see how many things were blocked and whether protection is on, never what it was."
        )
        val noteEmoji = if (isParent) "🔔" else "🤝"
        val noteText = if (isParent) {
            "You'll be told if protection is turned off or paused."
        } else {
            "You'll always see what SafeSphere does, and you can tap Get help any time."
        }
        val howCard = UiKit.card(this).apply {
            addView(LinearLayout(ctx).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                addView(howTitles)
                addView(Icons.circle(ctx, "eye", 32, UiKit.BLUE_SOFT, UiKit.BLUE_DARK))
            })
            rows.forEach { (t, d) ->
                addView(featureRow(t, d).also { UiKit.topMargin(ctx, it, 10) })
            }
            addView(
                UiKit.infoBox(
                    ctx, noteEmoji,
                    UiKit.text(ctx, noteText, 12f, UiKit.INK)
                ).also { UiKit.topMargin(ctx, it, 10) }
            )
        }
        UiKit.topMargin(this, howCard, 20)

        // ---- agreement: ONE box, for this phone's owner ----
        counter = UiKit.pill(ctx, "0 of 1 confirmed", UiKit.BLUE_DARK, UiKit.BLUE_SOFT, 11f)
        val agreeHeader = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            addView(UiKit.text(ctx, "YOUR AGREEMENT", 11f, UiKit.MUTED, bold = true).apply {
                layoutParams = LinearLayout.LayoutParams(0, UiKit.WRAP, 1f)
            })
            addView(counter)
        }
        val agreeCard = UiKit.card(this).apply {
            addView(agreeHeader)
            val (title, sub) = if (isParent) {
                "I'm the parent and I agree" to "I support transparent safety boundaries."
            } else {
                "I'm the teen and I agree" to "I understand my digital space remains respected."
            }
            addView(
                agreeRow(title, sub) {
                    agreed = it
                    updateState()
                }.also { UiKit.topMargin(ctx, it, 12) }
            )
        }
        UiKit.topMargin(this, agreeCard, 16)

        val column = UiKit.vertical(this).apply {
            setPadding(dp(16), dp(8), dp(16), dp(16))
            addView(back)
            addView(shield.also { UiKit.topMargin(ctx, it, 8) })
            addView(name)
            addView(tagline)
            addView(badge)
            addView(howCard)
            addView(agreeCard)
        }

        // ---- bottom: Continue ----
        continueButton = UiKit.button(this, "Continue  →", filled = true) {
            if (agreed) {
                startActivity(
                    Intent(ctx, TransparencyActivity::class.java)
                        .putExtra(TransparencyActivity.EXTRA_ONBOARDING, true)
                )
            } else {
                Toast.makeText(ctx, "Please tick the box to continue", Toast.LENGTH_SHORT).show()
            }
        }
        val caption = UiKit.text(
            ctx, "You can review these consent settings anytime in Preferences.", 11f, UiKit.MUTED
        ).apply { gravity = Gravity.CENTER }
        UiKit.topMargin(ctx, caption, 8)
        val bottom = UiKit.vertical(this).apply {
            setBackgroundColor(Color.parseColor(UiKit.BG))
            setPadding(dp(16), dp(4), dp(16), dp(12))
            addView(continueButton)
            addView(caption)
        }

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.parseColor(UiKit.BG))
            addView(ScrollView(ctx).apply {
                layoutParams = LinearLayout.LayoutParams(UiKit.MATCH, 0, 1f)
                addView(column)
            })
            addView(bottom)
        }
        UiKit.padForSystemBars(root)
        setContentView(root)
        updateState()
    }

    private fun updateState() {
        counter.text = if (agreed) "1 of 1 confirmed" else "0 of 1 confirmed"
        continueButton.alpha = if (agreed) 1f else 0.45f
    }

    /** A light row with a green tick badge, a title and a description. */
    private fun featureRow(title: String, desc: String): LinearLayout {
        val ctx = this
        val texts = UiKit.vertical(ctx).apply {
            layoutParams = LinearLayout.LayoutParams(0, UiKit.WRAP, 1f).apply { leftMargin = UiKit.dp(ctx, 12) }
            addView(UiKit.text(ctx, title, 14f, UiKit.INK, bold = true))
            addView(UiKit.text(ctx, desc, 12f, UiKit.MUTED).apply { setPadding(0, UiKit.dp(ctx, 2), 0, 0) })
        }
        return LinearLayout(ctx).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            background = UiKit.rounded(Color.parseColor("#F0F3FF"), UiKit.dp(ctx, 14).toFloat())
            setPadding(UiKit.dp(ctx, 12), UiKit.dp(ctx, 12), UiKit.dp(ctx, 12), UiKit.dp(ctx, 12))
            addView(Icons.circle(ctx, "check", 28, UiKit.GREEN_SOFT, UiKit.GREEN_DARK))
            addView(texts)
        }
    }

    /** A tick-box row. Tapping anywhere on the row toggles it. */
    private fun agreeRow(title: String, sub: String, onChange: (Boolean) -> Unit): LinearLayout {
        val ctx = this
        var checked = false
        val tick = IconView(ctx, "check", "#FFFFFF").apply {
            layoutParams = FrameLayout.LayoutParams(UiKit.dp(ctx, 16), UiKit.dp(ctx, 16), Gravity.CENTER)
        }
        val box = FrameLayout(ctx).apply {
            layoutParams = LinearLayout.LayoutParams(UiKit.dp(ctx, 26), UiKit.dp(ctx, 26))
            addView(tick)
        }
        fun paint() {
            if (checked) {
                tick.visibility = View.VISIBLE
                box.background = UiKit.rounded(Color.parseColor(UiKit.BLUE), UiKit.dp(ctx, 8).toFloat())
            } else {
                tick.visibility = View.INVISIBLE
                box.background = UiKit.rounded(
                    Color.WHITE, UiKit.dp(ctx, 8).toFloat(), Color.parseColor("#B6C2DA"), UiKit.dp(ctx, 2)
                )
            }
        }
        paint()
        val texts = UiKit.vertical(ctx).apply {
            layoutParams = LinearLayout.LayoutParams(0, UiKit.WRAP, 1f).apply { leftMargin = UiKit.dp(ctx, 12) }
            addView(UiKit.text(ctx, title, 14f, UiKit.INK, bold = true))
            addView(UiKit.text(ctx, sub, 12f, UiKit.MUTED))
        }
        return LinearLayout(ctx).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            background = UiKit.rounded(Color.parseColor("#F0F3FF"), UiKit.dp(ctx, 12).toFloat())
            setPadding(UiKit.dp(ctx, 12), UiKit.dp(ctx, 12), UiKit.dp(ctx, 12), UiKit.dp(ctx, 12))
            addView(box)
            addView(texts)
            setOnClickListener {
                checked = !checked
                paint()
                onChange(checked)
            }
        }
    }
}