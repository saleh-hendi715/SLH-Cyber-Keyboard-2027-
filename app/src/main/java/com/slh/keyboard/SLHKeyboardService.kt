package com.slh.keyboard

import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.inputmethodservice.InputMethodService
import android.media.AudioManager
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.VibrationEffect
import android.os.Vibrator
import android.view.Gravity
import android.view.KeyEvent
import android.view.MotionEvent
import android.view.View
import android.view.ViewConfiguration
import android.widget.Button
import android.widget.FrameLayout
import android.widget.GridLayout
import android.widget.HorizontalScrollView
import android.widget.LinearLayout
import android.widget.PopupWindow
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast

class SLHKeyboardService : InputMethodService() {

    private lateinit var prefs: PrefsManager
    private lateinit var rootView: LinearLayout
    private lateinit var suggestionsStrip: LinearLayout
    private lateinit var keysContainer: LinearLayout
    private lateinit var secondaryScroll: ScrollView
    private lateinit var secondaryContent: LinearLayout

    private var currentLang = "ar"
    private val langs = listOf("ar", "en", "fr", "de", "es", "tr")
    private val langLabels = mapOf(
        "ar" to "العربية", "en" to "English", "fr" to "Français",
        "de" to "Deutsch", "es" to "Español", "tr" to "Türkçe"
    )

    private var layer = "letters"
    private var emojiCategory = "smileys"
    private var isShift = false

    private val handler = Handler(Looper.getMainLooper())
    private var activePopup: PopupWindow? = null
    private val recentEmojis = mutableListOf("🔥", "👑", "⚡", "💎", "🤖", "❤️", "✨")
    private val clipboardHistory = mutableListOf(
        "SLH KEYBOARD 2027 ✦",
        "السلام عليكم ورحمة الله وبركاته",
        "Type Beyond Limits. اكتب بلا حدود."
    )

    private val numRowKeys = listOf("١", "٢", "٣", "٤", "٥", "٦", "٧", "٨", "٩", "٠")

    // ترتيب الحروف العربية كما في الصورة (من اليمين إلى اليسار)
    private val arRows = listOf(
        listOf("ج", "ح", "خ", "ه", "ع", "غ", "ف", "ق", "ث", "ص", "ض"),
        listOf("ط", "ك", "م", "ن", "ت", "ا", "ل", "ب", "ي", "س", "ش"),
        listOf("د", "ظ", "ز", "و", "ة", "ى", "ر", "ؤ", "ء", "ذ", "BACK"),
        listOf("NUMPAD", "LANG", "EMOJI", "SPACE", ".", "ENTER")
    )

    private val arSubDigits = mapOf(
        "ض" to "١", "ص" to "٢", "ث" to "٣", "ق" to "٤", "ف" to "٥",
        "غ" to "٦", "ع" to "٧", "ه" to "٨", "خ" to "٩", "ح" to "٠"
    )

    private val enRows = listOf(
        listOf("q", "w", "e", "r", "t", "y", "u", "i", "o", "p"),
        listOf("a", "s", "d", "f", "g", "h", "j", "k", "l"),
        listOf("SHIFT", "z", "x", "c", "v", "b", "n", "m", "BACK"),
        listOf("NUMPAD", "LANG", "EMOJI", "SPACE", ".", "ENTER")
    )

    private val sym1Rows = listOf(
        listOf("1", "2", "3", "4", "5", "6", "7", "8", "9", "0"),
        listOf("@", "#", "$", "%", "&", "-", "+", "(", ")", "/"),
        listOf("SYM2", "*", "\"", "'", ":", ";", "!", "؟", "_", "BACK"),
        listOf("ABC", "NUMPAD", "SPACE", "،", ".", "ENTER")
    )

    private val sym2Rows = listOf(
        listOf("±", "×", "÷", "≠", "≈", "≤", "≥", "∞", "√", "π"),
        listOf("■", "▲", "◆", "●", "★", "✦", "❖", "◈", "♛", "⟡"),
        listOf("SYM1", "←", "→", "↑", "↓", "↔", "⇒", "➜", "⌁", "BACK"),
        listOf("ABC", "NUMPAD", "SPACE", "『", "』", "ENTER")
    )

    private val arDict = listOf(
        "أخ", "أخي", "أختي", "أخبارك", "السلام", "السلام عليكم", "الله", "الحمد", "الحمد لله",
        "اليوم", "الآن", "الأمن", "السيبراني", "المشروع", "التطبيق", "الكيبورد", "الذكاء", "الاصطناعي",
        "البرمجة", "الإعدادات", "الأرقام", "الرموز", "الحروف", "الكلمات", "العربية", "الإنجليزية",
        "أنا", "أنت", "إن", "إن شاء الله", "أهلاً", "أهلاً وسهلاً", "أبشر", "أكيد", "أفضل",
        "كيف", "كيفك", "كيف حالك", "كلمة", "كلمات", "كبير", "كثير", "كيبورد",
        "مرحبًا", "مرحبا", "مساء", "مساء الخير", "ممتاز", "ممكن", "مشروع", "مطور",
        "شكرًا", "شكرا", "شكرًا جزيلاً", "صباح", "صباح الخير", "صالح", "صحيح", "صورة",
        "تمام", "تطوير", "تطبيق", "تصميم", "ترجمة", "تلقائي", "تكملة",
        "سلس", "سريع", "سريعة", "سؤال", "سلام", "سيبراني", "سجل",
        "جميل", "جدًا", "جديد", "جهاز", "جوال", "جاهز", "جملة",
        "بالتوفيق", "بإذن الله", "برمجة", "بسرعة", "بصمة", "فخم", "فخامة", "فوري"
    )

    private val enDict = listOf(
        "hello", "hey", "hi", "how", "happy", "help", "thanks", "thank", "this", "that",
        "cyber", "code", "coding", "keyboard", "key", "keys", "smart", "smooth", "speed", "fast",
        "luxury", "language", "layout", "love", "limits", "please", "project", "pro", "perfect",
        "privacy", "awesome", "android", "app", "auto", "ai", "good", "great", "gold", "glass"
    )

    private val autoCorrectMap = mapOf(
        "انشالله" to "إن شاء الله",
        "انشاءالله" to "إن شاء الله",
        "السلاموعليكم" to "السلام عليكم",
        "اخي" to "أخي",
        "انا" to "أنا",
        "انت" to "أنت",
        "شكرا" to "شكرًا",
        "مرحبا" to "مرحبًا",
        "teh" to "the",
        "helo" to "hello",
        "thx" to "thanks"
    )

    private val longPressMap: Map<String, List<Pair<String, String>>> = mapOf(
        "ض" to listOf("١" to "١", "1" to "1"),
        "ص" to listOf("٢" to "٢", "2" to "2"),
        "ث" to listOf("٣" to "٣", "3" to "3"),
        "ق" to listOf("٤" to "٤", "4" to "4"),
        "ف" to listOf("٥" to "٥", "5" to "5", "ڤ" to "ڤ"),
        "غ" to listOf("٦" to "٦", "6" to "6"),
        "ع" to listOf("٧" to "٧", "7" to "7"),
        "ه" to listOf("٨" to "٨", "8" to "8", "ة" to "ة"),
        "خ" to listOf("٩" to "٩", "9" to "9"),
        "ح" to listOf("٠" to "٠", "0" to "0"),
        "ا" to listOf("أ" to "أ", "إ" to "إ", "آ" to "آ", "ء" to "ء"),
        "ل" to listOf("لا" to "لا", "لأ" to "لأ", "لإ" to "لإ"),
        "ى" to listOf("ئ" to "ئ", "ي" to "ي"),
        "ي" to listOf("ئ" to "ئ", "ى" to "ى"),
        "ة" to listOf("ه" to "ه", "ت" to "ت"),
        "و" to listOf("ؤ" to "ؤ"),
        "." to listOf(
            "ـَ" to "\u064E", "ـُ" to "\u064F", "ـِ" to "\u0650", "ـْ" to "\u0652",
            "ـّ" to "\u0651", "ـً" to "\u064B", "ـٌ" to "\u064C", "ـٍ" to "\u064D",
            "ـ" to "ـ", "؟" to "؟", "!" to "!", "،" to "،", "؛" to "؛", ":" to ":"
        ),
        "q" to listOf("1" to "1"), "w" to listOf("2" to "2"), "e" to listOf("3" to "3", "é" to "é"),
        "r" to listOf("4" to "4"), "t" to listOf("5" to "5"), "y" to listOf("6" to "6"),
        "u" to listOf("7" to "7", "ü" to "ü"), "i" to listOf("8" to "8"), "o" to listOf("9" to "9", "ö" to "ö"),
        "p" to listOf("0" to "0"), "a" to listOf("á" to "á", "ä" to "ä"), "s" to listOf("ß" to "ß"), "n" to listOf("ñ" to "ñ")
    )

    private val emojiCategories = linkedMapOf(
        "recent" to ("🕒" to emptyList<String>()),
        "smileys" to ("😀" to listOf(
            "😀","😃","😄","😁","😆","😅","🤣","😂","🙂","🙃","😉","😊","😇","🥰","😍","🤩","😘","😗","😚","😙","🥲",
            "😋","😛","😜","🤪","😝","🤑","🤗","🤭","🤫","🤔","🫡","🤐","🤨","😐","😑","😶","😏","😒","🙄","😬","😌","😔","😪","🤤","😴",
            "😷","🤒","🤕","🤢","🤮","🤧","🥵","🥶","🥴","😵","🤯","🤠","🥳","😎","🤓","🧐","😕","😟","🙁","😮","😯","😲","😳","🥺","🥹",
            "😢","😭","😱","😖","😣","😞","😓","😩","😫","🥱","😤","😡","😠","🤬","😈","👿","💀","💩","🤡","👻","👽","👾","🤖",
            "❤️","🧡","💛","💚","💙","💜","🖤","🤍","🤎","💔","💕","💞","💓","💗","💖","💘","💝","💯","💥","💫","💦","💨","💬","💭","💤"
        )),
        "people" to ("🙋" to listOf(
            "👋","🤚","🖐️","✋","👌","🤌","🤏","✌️","🤞","🤟","🤘","🤙","👈","👉","👆","👇","☝️","👍","👎","✊","👊","👏","🙌","🫶","🤝","🙏","✍️","🤳","💪","👀","👁️","👅","👄",
            "👶","🧒","👦","👧","🧑","👨","👩","🧓","👴","👵","👮","🕵️","👷","🤴","👸","🧕","🤵","👰","🦸","🦹","🧙","🧚","👨‍💻","👩‍💻","👨‍⚕️","👩‍⚕️","🚶","🏃","💃","🕺","🧘","🛌"
        )),
        "nature" to ("🐻" to listOf(
            "🐶","🐱","🐭","🐹","🐰","🦊","🐻","🐼","🐨","🐯","🦁","🐮","🐷","🐸","🐵","🐔","🐧","🐦","🐤","🦆","🦅","🦉","🦇","🐺","🐴","🦄","🐝","🦋","🐌","🐞","🐢","🐍","🦖","🐙","🐬","🐳","🦈","🐊","🐅","🐆","🦓","🦍","🐘","🐪","🐫","🦒","🦘","🐃","🐄","🐎","🐖","🐏","🐑","🐐","🐕","🐈","🐓","🦚","🦜","🦢","🕊️","🐇","🦝","🦔",
            "💐","🌸","💮","🌹","🥀","🌺","🌻","🌼","🌷","🌱","🪴","🌲","🌳","🌴","🌵","🌿","☘️","🍀","🍁","🍂","🍃","🍄",
            "🌍","🌎","🌏","🌐","🌑","🌒","🌓","🌔","🌕","🌖","🌗","🌘","🌙","☀️","🪐","⭐","🌟","🌠","☁️","⛅","⛈️","🌈","⚡","❄️","☃️","⛄","☄️","🔥","💧","🌊"
        )),
        "food" to ("☕" to listOf(
            "🍇","🍈","🍉","🍊","🍋","🍌","🍍","🥭","🍎","🍏","🍐","🍑","🍒","🍓","🥝","🍅","🥥","🥑","🍆","🥔","🥕","🌽","🌶️","🥒","🥬","🥦",
            "🍞","🥐","🥖","🥨","🥯","🥞","🧀","🍖","🍗","🥩","🥓","🍔","🍟","🍕","🌭","🥪","🌮","🌯","🥚","🍳","🥘","🍲","🥗","🍿","🧈","🍱","🍙","🍚","🍛","🍜","🍝","🍣","🍤","🥟",
            "🍦","🍧","🍨","🍩","🍪","🎂","🍰","🧁","🥧","🍫","🍬","🍭","🍮","🍯","🍼","🥛","☕","🫖","🍵","🧃","🥤","🧋","🧊"
        )),
        "travel" to ("🚗" to listOf(
            "🚗","🚕","🚙","🚌","🚎","🏎️","🚓","🚑","🚒","🚐","🚚","🚛","🚜","🛴","🚲","🛵","🏍️","🛺","🚨","🚔","🚍","🚘","🚖","🚡","🚠","🚟","🚃","🚋","🚝","🚄","🚅","🚈","🚂","🚆","🚇","🚊","🚉","✈️","🛫","🛬","🛩️","🛰️","🚀","🛸","🚁","🛶","⛵","🚤","🛥️","🛳️","⛴️","🚢",
            "⚓","⛽","🚧","🚦","🚥","🚏","🗺️","🗽","🗼","🏰","🏯","🏟️","🎡","🎢","🎠","⛱️","🏖️","🏝️","🏜️","🌋","⛰️","🏔️","🗻","🏕️","⛺","🏠","🏡","🏢","🏥","🏦","🏨","🏫","🕌","🕍","🕋","🌅","🌄","🎇","🎆","🌇","🌆","🏙️","🌃","🌌","🌉"
        )),
        "activities" to ("🏆" to listOf(
            "⚽","⚾","🥎","🏀","🏐","🏈","🏉","🎾","🥏","🎳","🏏","🏑","🏒","🥍","🏓","🏸","🥊","🥋","🥅","⛳","⛸️","🎣","🤿","🎽","🎿","🛷","🥌",
            "🎯","🪀","🪁","🎱","🔮","🪄","🎮","🕹️","🎰","🎲","🧩","🧸","🪩","♠️","♥️","♦️","♣️","♟️","🃏","🀄","🎴","🎭","🎨","🎃","🎄","🎈","🎉","🎊","🎀","🎁","🎟️","🎫","🎖️","🏆","🏅","🥇","🥈","🥉"
        )),
        "objects" to ("💡" to listOf(
            "⌚","📱","📲","💻","⌨️","🖥️","🖨️","🖱️","🕹️","💿","📀","📷","📸","📹","🎥","📞","☎️","📺","📻","🎙️","🧭","⏱️","⏲️","⏰","⌛","⏳","📡","🔋","🔌","💡","🔦","🕯️","💸","💵","💴","💶","💷","🪙","💰","💳","💎","⚖️","🧰","🔧","🔨","🛠️","⛏️","🔩","⚙️","🧲","💣","🧨","🪓","🔪","🗡️","⚔️","🛡️","🔑","🗝️","🚪","🪑","🛋️","🛏️","🛍️","🛒","✉️","📩","📨","📧","💌","📥","📤","📦","🏷️","📮","📜","📃","📄","🧾","📊","📈","📉","🗒️","🗓️","📅","🗑️","📋","📁","📂","📰","📓","📔","📒","📕","📗","📘","📙","📚","📖","🔖","🔗","📎","📏","📌","📍","✂️","🖊️","🖋️","✒️","🖌️","📝","✏️","🔍","🔎","🔏","🔐","🔒","🔓"
        )),
        "symbols" to ("🔣" to listOf(
            "❤️","🧡","💛","💚","💙","💜","🖤","🤍","🤎","💔","❣️","💕","💞","💓","💗","💖","💘","💝",
            "☮️","✝️","☪️","🕉️","☸️","✡️","🔯","🕎","☯️","♈","♉","♊","♋","♌","♍","♎","♏","♐","♑","♒","♓",
            "🆔","⚛️","📴","📳","✴️","🆚","🅰️","🅱️","🆎","🆑","🅾️","🆘","❌","⭕","🛑","⛔","🚫","💯","💢","♨️","🔞","📵","🚭","❗","❕","❓","❔","‼️","⁉️","⚠️","🔱","⚜️","♻️","✅","❇️","✳️","❎","🌐","💠","🌀","💤","🏧","♿","🅿️","📶","🔣","ℹ️","🆗","🆙","🆒","🆕","🆓","0️⃣","1️⃣","2️⃣","3️⃣","4️⃣","5️⃣","6️⃣","7️⃣","8️⃣","9️⃣","🔟","#️⃣","*️⃣","▶️","⏸️","⏯️","⏹️","⏺️","⏭️","⏮️","⏩","⏪","⏫","⏬","◀️","🔼","🔽","➡️","⬅️","⬆️","⬇️","↗️","↘️","↙️","↖️","↕️","↔️","🔄","🔃","🎵","🎶","➕","➖","➗","✖️","🟰","♾️","💲","™️","©️","®️","✔️","☑️","🔘","🔴","🟠","🟡","🟢","🔵","🟣","⚫","⚪","🟤","🔺","🔻","🔸","🔹","🔶","🔷","▪️","▫️","◼️","◻️","🟥","🟧","🟨","🟩","🟦","🟪","⬛","⬜","🟫","🔈","🔇","🔉","🔊","🔔","🔕","📣","📢","♠️","♣️","♥️","♦️"
        )),
        "flags" to ("🏳️" to listOf(
            "🇾🇪","🇸🇦","🇵🇸","🇦🇪","🇪🇬","🇶🇦","🇰🇼","🇴🇲","🇧🇭","🇯🇴","🇱🇧","🇸🇾","🇮🇶","🇸🇩","🇱🇾","🇹🇳","🇩🇿","🇲🇦","🇲🇷","🇸🇴","🇩🇯","🇰🇲",
            "🇹🇷","🇲🇾","🇮🇩","🇵🇰","🇦🇫","🇮🇷","🇮🇳","🇨🇳","🇯🇵","🇰🇷","🇷🇺","🇺🇦","🇬🇧","🇫🇷","🇩🇪","🇮🇹","🇪🇸","🇵🇹","🇳🇱","🇧🇪","🇨🇭","🇸🇪","🇳🇴","🇫🇮","🇩🇰","🇵🇱","🇬🇷","🇦🇹","🇮🇪",
            "🇺🇸","🇨🇦","🇲🇽","🇧🇷","🇦🇷","🇨🇴","🇨🇱","🇵🇪","🇻🇪","🇦🇺","🇳🇿","🇿🇦","🇳🇬","🇰🇪","🇪🇹","🇬🇭","🇸🇳",
            "🏁","🚩","🎌","🏴","🏳️","🏳️‍🌈","🏴‍☠️","🇺🇳","🇪🇺"
        ))
    )
    
    override fun onCreateInputView(): View {
        prefs = PrefsManager(this)
        rootView = layoutInflater.inflate(R.layout.keyboard_view, null) as LinearLayout
        suggestionsStrip = rootView.findViewById(R.id.suggestionsStrip)
        keysContainer = rootView.findViewById(R.id.keysContainer)
        secondaryScroll = rootView.findViewById(R.id.secondaryPanelScroll)
        secondaryContent = rootView.findViewById(R.id.secondaryPanelContent)

        bindToolbar()
        applyCurrentTheme()
        renderSuggestions()
        renderCurrentLayer()
        return rootView
    }

    override fun onStartInputView(info: android.view.inputmethod.EditorInfo?, restarting: Boolean) {
        super.onStartInputView(info, restarting)
        layer = "letters"
        secondaryScroll.visibility = View.GONE
        keysContainer.visibility = View.VISIBLE
        applyCurrentTheme()
        renderSuggestions()
        renderCurrentLayer()
    }

    override fun onUpdateSelection(
        oldSelStart: Int, oldSelEnd: Int,
        newSelStart: Int, newSelEnd: Int,
        candidatesStart: Int, candidatesEnd: Int
    ) {
        super.onUpdateSelection(oldSelStart, oldSelEnd, newSelStart, newSelEnd, candidatesStart, candidatesEnd)
        renderSuggestions()
    }

    private fun bindToolbar() {
        rootView.findViewById<TextView>(R.id.btnToolNumpad).setOnClickListener {
            feedback()
            closeSecondaryPanel()
            layer = if (layer == "numpad") "letters" else "numpad"
            renderCurrentLayer()
        }
        rootView.findViewById<TextView>(R.id.btnToolEmoji).setOnClickListener {
            feedback()
            closeSecondaryPanel()
            layer = if (layer == "emoji") "letters" else "emoji"
            renderCurrentLayer()
        }
        rootView.findViewById<TextView>(R.id.btnToolAi).setOnClickListener {
            feedback()
            showAiPanel()
        }
        rootView.findViewById<TextView>(R.id.btnToolDeco).setOnClickListener {
            feedback()
            showDecoPanel()
        }
        rootView.findViewById<TextView>(R.id.btnToolClip).setOnClickListener {
            feedback()
            showClipboardPanel()
        }
        rootView.findViewById<TextView>(R.id.btnToolTheme).setOnClickListener {
            feedback()
            val next = prefs.cycleNextTheme()
            applyCurrentTheme()
            renderSuggestions()
            renderCurrentLayer()
            Toast.makeText(this, "🎨 ${next.name}", Toast.LENGTH_SHORT).show()
        }
        rootView.findViewById<TextView>(R.id.btnToolSettings).setOnClickListener {
            feedback()
            val intent = Intent(this, MainActivity::class.java).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            startActivity(intent)
        }
    }

    private fun closeSecondaryPanel() {
        secondaryScroll.visibility = View.GONE
        keysContainer.visibility = View.VISIBLE
    }

    private fun openSecondaryPanel(title: String, builder: (LinearLayout) -> Unit) {
        keysContainer.visibility = View.GONE
        secondaryScroll.visibility = View.VISIBLE
        secondaryContent.removeAllViews()

        val header = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(4, 2, 4, 8)
        }
        val tvTitle = TextView(this).apply {
            text = title
            setTextColor(Color.parseColor(prefs.getCurrentTheme().accentHex))
            textSize = 13f
            typeface = Typeface.DEFAULT_BOLD
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        }
        val btnClose = Button(this).apply {
            text = "✕"
            textSize = 12f
            setOnClickListener { closeSecondaryPanel() }
        }
        header.addView(tvTitle)
        header.addView(btnClose)
        secondaryContent.addView(header)

        builder(secondaryContent)
    }

    private fun showAiPanel() = openSecondaryPanel("🤖 مساعد SLH الذكي") { box ->
        val actions = listOf(
            "✨ تحويل إلى الفصحى" to {
                val txt = getCurrentTextBeforeCursor()
                if (txt.isNotBlank()) replaceLastWordOrAll(toFusha(txt), all = true)
            },
            "👔 توقيع SLH 2027" to {
                commitText("\n${prefs.signature}")
                closeSecondaryPanel()
            },
            "💬 رد جاهز: أبشر" to {
                commitText("أهلًا وسهلًا، أبشر بكل سرور ✦ ")
                closeSecondaryPanel()
            },
            "🚀 رد جاهز: بالتوفيق" to {
                commitText("ممتاز جدًا، بالتوفيق الدائم بإذن الله 🚀 ")
                closeSecondaryPanel()
            }
        )
        actions.forEach { (label, fn) ->
            box.addView(Button(this).apply {
                text = label
                textSize = 13f
                setOnClickListener { feedback(); fn() }
            })
        }
    }

    private fun showDecoPanel() = openSecondaryPanel("✦ زخارف ورموز فاخرة") { box ->
        val decos = listOf(
            "𓆩 ♛ 𓆪", "『 SLH 』", "⟡ ─── ✦ ─── ⟡",
            "꧁ ༺ SLH ༻ ꧂", "⌁ 2027 ⌁", "❖ ═════ ❖"
        )
        decos.forEach { d ->
            box.addView(Button(this).apply {
                text = d
                setTextColor(Color.parseColor(prefs.getCurrentTheme().goldHex))
                textSize = 15f
                setOnClickListener { feedback(); commitText("$d "); closeSecondaryPanel() }
            })
        }
    }

    private fun showClipboardPanel() = openSecondaryPanel("📋 الحافظة الذكية") { box ->
        if (clipboardHistory.isEmpty()) {
            box.addView(TextView(this).apply {
                text = "الحافظة فارغة"
                setTextColor(Color.GRAY)
                gravity = Gravity.CENTER
            })
            return@openSecondaryPanel
        }
        clipboardHistory.forEach { item ->
            box.addView(Button(this).apply {
                text = item
                textSize = 13f
                gravity = Gravity.START or Gravity.CENTER_VERTICAL
                setOnClickListener { feedback(); commitText(item); closeSecondaryPanel() }
            })
        }
    }

    private fun applyCurrentTheme() {
        val t = prefs.getCurrentTheme()
        rootView.setBackgroundColor(Color.parseColor(t.bgHex))
        rootView.findViewById<TextView>(R.id.tvBrandName).setTextColor(Color.parseColor(t.accentHex))
        rootView.findViewById<TextView>(R.id.tvBrandTag).setTextColor(Color.parseColor(t.goldHex))
        rootView.findViewById<TextView>(R.id.tvLangBadge).text =
            if (layer == "numpad") "123 أرقام" else (langLabels[currentLang] ?: currentLang)
    }

    private fun getActiveWord(): String {
        val before = currentInputConnection?.getTextBeforeCursor(40, 0)?.toString() ?: ""
        if (before.isEmpty() || before.last().isWhitespace()) return ""
        return before.takeLastWhile { !it.isWhitespace() }
    }

    private fun getCurrentTextBeforeCursor(): String =
        currentInputConnection?.getTextBeforeCursor(300, 0)?.toString() ?: ""

    private fun normAr(s: String): String =
        s.replace(Regex("[أإآ]"), "ا").replace("ة", "ه").replace("ى", "ي").lowercase()

    private fun toFusha(s: String): String = s
        .replace(Regex("ايش|إيش|وش|شنو"), "ماذا")
        .replace(Regex("اشتي|أشتي|ابغى|أبغى|ابي|أبي"), "أرغب في")
        .replace(Regex("كذا|هيك|كده"), "هكذا")
        .replace(Regex("الحين|دحين"), "الآن")
        .replace(Regex("شلونك|كيفك"), "كيف حالك؟")
        .replace("بس", "ولكن")

    private fun renderSuggestions() {
        suggestionsStrip.removeAllViews()
        if (!prefs.predictionsEnabled) {
            suggestionsStrip.visibility = View.GONE
            return
        }
        suggestionsStrip.visibility = View.VISIBLE
        suggestionsStrip.layoutDirection =
            if (currentLang == "ar") View.LAYOUT_DIRECTION_RTL else View.LAYOUT_DIRECTION_LTR
        val theme = prefs.getCurrentTheme()
        val active = getActiveWord()

        val slots: List<Pair<String, Boolean>> = if (active.isNotEmpty()) {
            val norm = normAr(active)
            val dict = if (currentLang == "ar") arDict else enDict
            val matches = dict.filter { it != active && normAr(it).startsWith(norm) }
                .sortedBy { it.length }
            when {
                matches.size >= 2 -> listOf(active to true, matches[0] to true, matches[1] to true)
                matches.size == 1 -> listOf(active to true, matches[0] to true, "✦" to false)
                else -> listOf(active to true, "السلام عليكم" to false, "شكرًا" to false)
            }
        } else {
            if (currentLang == "ar") {
                listOf("السلام عليكم" to false, "مرحبًا" to false, "شكرًا جزيلاً" to false)
            } else {
                listOf("Hello" to false, "Thank you" to false, "SLH 2027" to false)
            }
        }

        slots.take(3).forEachIndexed { idx, (label, replaceWord) ->
            val tv = TextView(this).apply {
                text = label
                gravity = Gravity.CENTER
                textSize = 14f
                maxLines = 1
                typeface = if (idx == 1) Typeface.DEFAULT_BOLD else Typeface.DEFAULT
                setTextColor(Color.parseColor(if (idx == 1) theme.accentHex else theme.textHex))
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.MATCH_PARENT, 1f)
                setOnClickListener {
                    feedback()
                    if (replaceWord) replaceLastWordOrAll(label, all = false)
                    else commitText("$label ")
                }
            }
            suggestionsStrip.addView(tv)
        }
    }

    private fun replaceLastWordOrAll(replacement: String, all: Boolean) {
        val ic = currentInputConnection ?: return
        ic.beginBatchEdit()
        if (all) {
            val before = ic.getTextBeforeCursor(500, 0)?.toString() ?: ""
            val after = ic.getTextAfterCursor(500, 0)?.toString() ?: ""
            ic.deleteSurroundingText(before.length, after.length)
            ic.commitText(replacement, 1)
        } else {
            val active = getActiveWord()
            if (active.isNotEmpty()) {
                ic.deleteSurroundingText(active.length, 0)
            }
            ic.commitText("$replacement ", 1)
        }
        ic.endBatchEdit()
        renderSuggestions()
    }
    
    private fun renderCurrentLayer() {
        applyCurrentTheme()
        keysContainer.removeAllViews()

        when (layer) {
            "numpad" -> renderNumpad()
            "emoji" -> renderEmojiSheet()
            else -> renderLetterOrSymRows()
        }
    }

    private fun renderLetterOrSymRows() {
        val theme = prefs.getCurrentTheme()
        if (layer == "letters" && prefs.showNumRow) {
            keysContainer.addView(buildRow(numRowKeys, theme, isNumRow = true))
        }
        val rows = when (layer) {
            "sym1" -> sym1Rows
            "sym2" -> sym2Rows
            else -> if (currentLang == "ar") arRows else enRows
        }
        rows.forEach { keysContainer.addView(buildRow(it, theme, isNumRow = false)) }
    }

    private fun buildRow(keys: List<String>, theme: SLHTheme, isNumRow: Boolean): LinearLayout {
        val isRtlLang = currentLang == "ar" && layer == "letters"
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
            layoutDirection = if (isRtlLang) View.LAYOUT_DIRECTION_RTL else View.LAYOUT_DIRECTION_LTR
            val lp = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { setMargins(0, 0, 0, dp(6)) }
            layoutParams = lp
        }

        keys.forEach { raw ->
            val display = when (raw) {
                "BACK" -> "⌫"
                "SHIFT" -> "⇧"
                "NUMPAD" -> if (currentLang == "ar") "؟٣٢١" else "?123"
                "SYM1" -> "!?#"
                "SYM2" -> "✦∑∞"
                "ABC" -> if (currentLang == "ar") "أ ب ج" else "ABC"
                "LANG" -> "🌐"
                "EMOJI" -> "😀"
                "SPACE" -> "${langLabels[currentLang]}  •  SLH"
                "ENTER" -> "↵"
                else -> if (currentLang != "ar" && layer == "letters" && isShift) raw.uppercase() else raw
            }

            val weight = when (raw) {
                "SPACE" -> 4.0f
                "BACK", "SHIFT", "NUMPAD", "SYM1", "SYM2", "ABC", "ENTER" -> 1.45f
                else -> 1.0f
            }

            val heightPx = dp(if (isNumRow) 36 else 52)
            val isEnter = raw == "ENTER"
            val isFn = raw in listOf("BACK", "SHIFT", "NUMPAD", "SYM1", "SYM2", "ABC", "LANG", "EMOJI")
            val subDigit = if (isRtlLang && raw in arSubDigits) arSubDigits[raw] else null

            val box = FrameLayout(this).apply {
                background = GradientDrawable().apply {
                    cornerRadius = dp(10).toFloat()
                    if (isEnter) {
                        setColor(Color.parseColor(theme.accentHex))
                    } else {
                        setColor(Color.parseColor(if (isFn) theme.fnHex else theme.keyHex))
                        setStroke(dp(1), Color.parseColor(theme.accentHex))
                    }
                }
                layoutParams = LinearLayout.LayoutParams(0, heightPx, weight).apply {
                    setMargins(dp(2), 0, dp(2), 0)
                }
            }

            val tvMain = TextView(this).apply {
                text = display
                gravity = Gravity.CENTER
                typeface = Typeface.DEFAULT_BOLD
                textSize = when (raw) {
                    "SPACE" -> 13f
                    "BACK", "SHIFT", "NUMPAD", "SYM1", "SYM2", "ABC", "LANG", "EMOJI" -> 14f
                    else -> 20f
                }
                setTextColor(
                    Color.parseColor(
                        when {
                            isEnter -> "#05080E"
                            raw == "SHIFT" && isShift -> theme.goldHex
                            else -> theme.textHex
                        }
                    )
                )
                layoutParams = FrameLayout.LayoutParams(
                    FrameLayout.LayoutParams.MATCH_PARENT,
                    FrameLayout.LayoutParams.MATCH_PARENT
                )
            }
            box.addView(tvMain)

            if (subDigit != null) {
                box.addView(TextView(this).apply {
                    text = subDigit
                    textSize = 9f
                    setTextColor(Color.parseColor(theme.goldHex))
                    setPadding(dp(4), dp(2), dp(4), 0)
                    layoutParams = FrameLayout.LayoutParams(
                        FrameLayout.LayoutParams.WRAP_CONTENT,
                        FrameLayout.LayoutParams.WRAP_CONTENT,
                        Gravity.TOP or Gravity.START
                    )
                })
            }

            attachKeyTouch(box, raw, display)
            row.addView(box)
        }
        return row
    }

    private fun renderNumpad() {
        val theme = prefs.getCurrentTheme()
        val grid = GridLayout(this).apply {
            columnCount = 5
            rowCount = 4
            layoutDirection = View.LAYOUT_DIRECTION_LTR
        }

        val cells = listOf(
            listOf("+", "1", "2", "3", "%"),
            listOf("-", "4", "5", "6", "SPACE"),
            listOf("*", "7", "8", "9", "BACK"),
            listOf("ABC", ",", "SYM1", "0", "ENTER")
        )

        cells.forEachIndexed { rIdx, row ->
            row.forEachIndexed { cIdx, raw ->
                val label = when (raw) {
                    "SPACE" -> "␣"
                    "BACK" -> "⌫"
                    "ABC" -> if (currentLang == "ar") "أ ب ج" else "ABC"
                    "SYM1" -> "!?#"
                    "ENTER" -> "↵"
                    else -> raw
                }
                val tv = TextView(this).apply {
                    text = label
                    gravity = Gravity.CENTER
                    typeface = Typeface.DEFAULT_BOLD
                    textSize = if (raw.length == 1 && raw[0].isDigit()) 21f else 15f
                    val isEnter = raw == "ENTER"
                    val isFn = cIdx == 0 || cIdx == 4 || rIdx == 3
                    setTextColor(Color.parseColor(if (isEnter) "#05080E" else theme.textHex))
                    background = GradientDrawable().apply {
                        cornerRadius = dp(10).toFloat()
                        if (isEnter) setColor(Color.parseColor(theme.accentHex))
                        else {
                            setColor(Color.parseColor(if (isFn) theme.fnHex else theme.keyHex))
                            setStroke(dp(1), Color.parseColor(theme.accentHex))
                        }
                    }
                    layoutParams = GridLayout.LayoutParams(
                        GridLayout.spec(rIdx, 1f),
                        GridLayout.spec(cIdx, 1f)
                    ).apply {
                        width = 0
                        height = dp(54)
                        setMargins(dp(2), dp(2), dp(2), dp(2))
                    }
                }
                attachKeyTouch(tv, raw, label)
                grid.addView(tv)
            }
        }
        keysContainer.addView(grid)
    }

    private fun renderEmojiSheet() {
        val theme = prefs.getCurrentTheme()

        val catStrip = HorizontalScrollView(this)
        val catRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        emojiCategories.forEach { (id, pair) ->
            catRow.addView(TextView(this).apply {
                text = pair.first
                textSize = 18f
                gravity = Gravity.CENTER
                setPadding(dp(10), dp(4), dp(10), dp(4))
                setTextColor(Color.parseColor(if (emojiCategory == id) theme.accentHex else theme.textHex))
                setOnClickListener { feedback(); emojiCategory = id; renderCurrentLayer() }
            })
        }
        catStrip.addView(catRow)
        keysContainer.addView(catStrip)

        val list = if (emojiCategory == "recent") recentEmojis else (emojiCategories[emojiCategory]?.second ?: emptyList())
        val scroll = ScrollView(this).apply { layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(195)) }
        val grid = GridLayout(this).apply {
            columnCount = 9
            layoutDirection = View.LAYOUT_DIRECTION_LTR
        }
        list.forEach { em ->
            grid.addView(TextView(this).apply {
                text = em
                textSize = 20f
                gravity = Gravity.CENTER
                layoutParams = GridLayout.LayoutParams().apply {
                    width = dp(38)
                    height = dp(36)
                }
                setOnClickListener {
                    feedback()
                    commitText(em)
                    recentEmojis.remove(em)
                    recentEmojis.add(0, em)
                    if (recentEmojis.size > 18) recentEmojis.removeLast()
                }
            })
        }
        scroll.addView(grid)
        keysContainer.addView(scroll)

        keysContainer.addView(LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            addView(Button(this@SLHKeyboardService).apply {
                text = if (currentLang == "ar") "أ ب ج" else "ABC"
                layoutParams = LinearLayout.LayoutParams(0, dp(40), 1f)
                setOnClickListener { feedback(); layer = "letters"; renderCurrentLayer() }
            })
            addView(Button(this@SLHKeyboardService).apply {
                text = "⌫"
                layoutParams = LinearLayout.LayoutParams(0, dp(40), 1f)
                setOnClickListener { feedback(); sendBackspace() }
            })
        })
    }

    private fun attachKeyTouch(view: View, raw: String, display: String) {
        val alts = longPressMap[raw]
        var longPressFired = false
        val longPressRunnable = Runnable {
            if (alts != null) {
                longPressFired = true
                showLongPressPopup(view, alts)
            }
        }

        view.setOnTouchListener { v, event ->
            when (event.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    longPressFired = false
                    v.scaleX = 0.95f
                    v.scaleY = 0.95f
                    if (alts != null) {
                        handler.postDelayed(longPressRunnable, ViewConfiguration.getLongPressTimeout().toLong())
                    } else {
                        handleKeyAction(raw, display)
                    }
                    true
                }
                MotionEvent.ACTION_UP -> {
                    handler.removeCallbacks(longPressRunnable)
                    v.scaleX = 1f
                    v.scaleY = 1f
                    if (alts != null && !longPressFired) {
                        handleKeyAction(raw, display)
                    }
                    true
                }
                MotionEvent.ACTION_CANCEL -> {
                    handler.removeCallbacks(longPressRunnable)
                    v.scaleX = 1f
                    v.scaleY = 1f
                    true
                }
                else -> false
            }
        }
    }

    private fun showLongPressPopup(anchor: View, alts: List<Pair<String, String>>) {
        activePopup?.dismiss()
        feedback()
        val theme = prefs.getCurrentTheme()
        val popupRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            layoutDirection = View.LAYOUT_DIRECTION_LTR
            setPadding(dp(8), dp(8), dp(8), dp(8))
            background = GradientDrawable().apply {
                setColor(Color.parseColor(theme.bgHex))
                cornerRadius = dp(14).toFloat()
                setStroke(dp(2), Color.parseColor(theme.accentHex))
            }
        }
        val pw = PopupWindow(popupRow, LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT, true)
        alts.forEach { (label, value) ->
            popupRow.addView(TextView(this).apply {
                text = label
                textSize = 22f
                typeface = Typeface.DEFAULT_BOLD
                gravity = Gravity.CENTER
                setTextColor(Color.parseColor(theme.textHex))
                setPadding(dp(11), dp(8), dp(11), dp(8))
                setOnClickListener {
                    feedback()
                    commitText(value)
                    pw.dismiss()
                }
            })
        }
        activePopup = pw
        pw.showAsDropDown(anchor, 0, -anchor.height - dp(62))
    }

    private fun handleKeyAction(raw: String, display: String) {
        feedback()
        when (raw) {
            "BACK" -> sendBackspace()
            "SHIFT" -> {
                isShift = !isShift
                renderCurrentLayer()
            }
            "NUMPAD" -> {
                layer = "numpad"
                renderCurrentLayer()
            }
            "SYM1" -> {
                layer = "sym1"
                renderCurrentLayer()
            }
            "SYM2" -> {
                layer = "sym2"
                renderCurrentLayer()
            }
            "ABC" -> {
                layer = "letters"
                renderCurrentLayer()
            }
            "EMOJI" -> {
                layer = "emoji"
                renderCurrentLayer()
            }
            "LANG" -> {
                val idx = langs.indexOf(currentLang)
                currentLang = langs[(idx + 1) % langs.size]
                layer = "letters"
                isShift = false
                renderSuggestions()
                renderCurrentLayer()
            }
            "SPACE" -> handleSpace()
            "ENTER" -> {
                val ic = currentInputConnection ?: return
                val editorAction = currentInputEditorInfo?.imeOptions?.and(android.view.inputmethod.EditorInfo.IME_MASK_ACTION) ?: 0
                if (editorAction != android.view.inputmethod.EditorInfo.IME_ACTION_NONE &&
                    editorAction != android.view.inputmethod.EditorInfo.IME_ACTION_UNSPECIFIED
                ) {
                    ic.performEditorAction(editorAction)
                } else {
                    ic.commitText("\n", 1)
                }
                renderSuggestions()
            }
            else -> {
                commitText(display)
                if (isShift && currentLang != "ar") {
                    isShift = false
                    renderCurrentLayer()
                }
            }
        }
    }

    private fun handleSpace() {
        val active = getActiveWord()
        if (active.isEmpty()) {
            commitText(" ")
            return
        }
        val fixed = if (prefs.autoCorrectEnabled) autoCorrectMap[active.lowercase()] else null
        if (fixed != null) {
            replaceLastWordOrAll(fixed, all = false)
        } else {
            commitText(" ")
        }
    }

    private fun commitText(text: String) {
        currentInputConnection?.commitText(text, 1)
        if (!prefs.incognitoMode && text.length >= 4 && !clipboardHistory.contains(text.trim())) {
            clipboardHistory.add(0, text.trim())
            if (clipboardHistory.size > 12) clipboardHistory.removeLast()
        }
        renderSuggestions()
    }

    private fun sendBackspace() {
        val ic = currentInputConnection ?: return
        val selected = ic.getSelectedText(0)
        if (!selected.isNullOrEmpty()) {
            ic.commitText("", 1)
        } else {
            ic.deleteSurroundingText(1, 0)
            ic.sendKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_DEL))
            ic.sendKeyEvent(KeyEvent(KeyEvent.ACTION_UP, KeyEvent.KEYCODE_DEL))
        }
        renderSuggestions()
    }

    private fun feedback() {
        if (prefs.soundEnabled) {
            (getSystemService(AUDIO_SERVICE) as? AudioManager)?.playSoundEffect(AudioManager.FX_KEY_CLICK, 0.4f)
        }
        if (prefs.vibrateEnabled) {
            val vib = getSystemService(VIBRATOR_SERVICE) as? Vibrator
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vib?.vibrate(VibrationEffect.createOneShot(12, VibrationEffect.DEFAULT_AMPLITUDE))
            } else {
                @Suppress("DEPRECATION")
                vib?.vibrate(12)
            }
        }
    }

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()
}
