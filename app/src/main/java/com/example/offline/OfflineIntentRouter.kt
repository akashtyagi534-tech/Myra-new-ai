package com.example.offline

import kotlin.math.roundToLong

enum class ExecutionClass {
    LOCAL_DEVICE,
    LOCAL_KNOWLEDGE,
    ONLINE_AI,
}

enum class OfflineIntentType {
    TORCH,
    BATTERY,
    VOLUME,
    BRIGHTNESS,
    RINGER,
    NAV_HOME,
    NAV_BACK,
    NAV_RECENTS,
    NAV_SCROLL,
    QUICK_SETTINGS,
    NOTIFICATION_SHADE,
    READ_SCREEN,
    SCREENSHOT,
    TAP_TEXT,
    READ_NOTIFICATIONS,
    TIME_DATE,
    ALARM,
    TIMER,
    REMINDER_ADD,
    REMINDER_LIST,
    REMINDER_DONE,
    NOTE_SAVE,
    NOTE_SEARCH,
    OPEN_APP,
    OPEN_CAMERA,
    OPEN_SETTING_PANEL,
    PLAY_MUSIC,
    MEDIA_CONTROL,
    CALL_CONTACT,
    SMS_DRAFT,
    WHATSAPP_DRAFT,
    CONFIRM_PENDING,
    CANCEL_PENDING,
    LIST_SKILLS,
    RUN_LOCAL_SKILL,
    CALCULATE,
    STOP_LISTENING,
    VOICE_MODE_BLOCKED,
}

data class OfflineIntent(
    val type: OfflineIntentType,
    val executionClass: ExecutionClass,
    val confidence: Float,
    val label: String,
    val args: Map<String, String> = emptyMap(),
    val needsConfirmation: Boolean = false,
)

data class RouteDecision(
    val executionClass: ExecutionClass,
    val intent: OfflineIntent?,
    val requiresInternet: Boolean,
    val reason: String,
)

/**
 * Reusable Offline-First Fast Action Router (zero Android / zero LLM imports).
 * Can be shared directly between Myra and VANI and unit-tested with plain JUnit.
 *
 * Priority:
 *  1. Safety guard (never switch relationship/secret mode by voice)
 *  2. Pending confirmation (e.g. WhatsApp draft send confirmation / cancel)
 *  3. Class 1 LOCAL_DEVICE (torch, battery, volume, brightness, ringer, nav, apps, panels, camera, media, drafts)
 *  4. Class 2 LOCAL_KNOWLEDGE (time/date, reminders, notes/memory, math, installed offline skills)
 *  5. Class 3 ONLINE_AI (live search, news, weather, open-ended reasoning)
 */
object OfflineIntentRouter {

    val APP_ALIASES: List<Pair<Regex, String>> = listOf(
        Regex("\\b(whatsapp|whats app|watsapp)\\b|व्हाट्सएप|व्हाट्सऐप") to "whatsapp",
        Regex("\\b(youtube music|yt music)\\b") to "youtube music",
        Regex("\\b(youtube|yt)\\b|यूट्यूब") to "youtube",
        Regex("\\b(instagram|insta)\\b|इंस्टाग्राम") to "instagram",
        Regex("\\b(telegram|tg)\\b|टेलीग्राम") to "telegram",
        Regex("\\b(chrome)\\b|क्रोम") to "chrome",
        Regex("\\b(spotify)\\b|स्पॉटिफ़ाई") to "spotify",
        Regex("\\b(google maps|maps)\\b|मैप्स") to "maps",
        Regex("\\b(gmail|email|mail)\\b|जीमेल|ईमेल") to "gmail",
        Regex("\\b(calculator|calc)\\b|कैलकुलेटर") to "calculator",
        Regex("\\b(calendar)\\b|कैलेंडर") to "calendar",
        Regex("\\b(contacts)\\b|कॉन्टैक्ट्स") to "contacts",
        Regex("\\b(gallery|photos)\\b|गैलरी|फोटो") to "gallery",
        Regex("\\b(clock)\\b|घड़ी") to "clock",
        Regex("\\b(play\\s*store)\\b|प्ले स्टोर") to "play store",
        Regex("\\b(messages?|sms app)\\b|मैसेज") to "messages",
        Regex("\\b(dialer|phone app)\\b|डायलर") to "phone",
        Regex("\\b(files?|file manager)\\b|फाइल|फ़ाइलें") to "files",
        Regex("\\b(termux)\\b") to "termux",
    )

    private val WAKE_PREFIX_RE = Regex(
        "^(?:(?:hey|ok|okay|hi|hello|suno|sun)\\s+)?(?:myra|mayra|मायरा|vani|वाणी|jaanu|babu|shona|sona)[,.:!\\s-]*",
        RegexOption.IGNORE_CASE,
    )

    private val ONLINE_RESEARCH_RE = Regex(
        "\\b(latest news|today'?s news|aaj ki khabar|taza khabar|breaking news|google karo|web search|search online|research karo|weather|mausam|cricket score|live score|stock price|who won)\\b|ताज़ा खबर|मौसम|न्यूज़",
        RegexOption.IGNORE_CASE,
    )

    private val STOP_LISTENING_RE = Regex(
        "\\b(stop listening|chup ho jao|bas karo|ruk jao|band karo sunna|bye myra|bye mayra|quiet please)\\b|चुप हो जाओ|बस करो|रुक जाओ",
        RegexOption.IGNORE_CASE,
    )

    private val VOICE_MODE_BLOCK_RE = Regex(
        "\\b(?:(?:girlfriend|gf|romantic|intense|secret\\s*settings?)\\s*(?:mode|level)?\\s*(?:on|off|change|switch|set|karo|kar\\s*do|banao|lagao|chalu|band|badlo)|(?:change|switch|set|enable|disable|turn\\s+on|turn\\s+off|activate|badlo|lagao)\\s*(?:to\\s*)?(?:girlfriend|gf|romantic|intense|18\\+|secret\\s*settings?)\\s*(?:mode|level)?)\\b|(?:गर्लफ्रेंड|रोमांटिक|इंटेंस)\\s*(?:मोड|लेवल)",
        RegexOption.IGNORE_CASE,
    )

    fun isVoiceModeChangeBlocked(raw: String): Boolean {
        val trimmed = raw.trim()
        return trimmed.isNotEmpty() && VOICE_MODE_BLOCK_RE.containsMatchIn(trimmed)
    }

    fun stripWakePrefix(raw: String): String =
        raw.trim().replace(WAKE_PREFIX_RE, "").trim()

    fun classify(
        raw: String,
        lastIntent: OfflineIntent? = null,
        hasPendingConfirmation: Boolean = false,
        installedSkillNames: List<String> = emptyList(),
    ): RouteDecision {
        val intent = match(raw, lastIntent, hasPendingConfirmation, installedSkillNames)
        if (intent != null) {
            return RouteDecision(
                executionClass = intent.executionClass,
                intent = intent,
                requiresInternet = false,
                reason = if (intent.executionClass == ExecutionClass.LOCAL_DEVICE) {
                    "Offline hardware / Android device action"
                } else {
                    "Offline local knowledge / utility / installed skill"
                },
            )
        }
        if (ONLINE_RESEARCH_RE.containsMatchIn(raw)) {
            return RouteDecision(
                executionClass = ExecutionClass.ONLINE_AI,
                intent = null,
                requiresInternet = true,
                reason = "Live web / weather / news requires internet",
            )
        }
        return RouteDecision(
            executionClass = ExecutionClass.ONLINE_AI,
            intent = null,
            requiresInternet = true,
            reason = "Open-ended reasoning handled by Cloud AI",
        )
    }

    fun match(
        raw: String,
        lastIntent: OfflineIntent? = null,
        hasPendingConfirmation: Boolean = false,
        installedSkillNames: List<String> = emptyList(),
    ): OfflineIntent? {
        val stripped = stripWakePrefix(raw)
        val text = stripped.ifEmpty { raw.trim() }
        if (text.isEmpty()) return null
        val low = text.lowercase()

        // 1. Voice-mode-change safety block (never change secret/GF mode via voice command)
        if (isVoiceModeChangeBlocked(raw)) {
            return OfflineIntent(
                type = OfflineIntentType.VOICE_MODE_BLOCKED,
                executionClass = ExecutionClass.LOCAL_DEVICE,
                confidence = 1f,
                label = "safety guard",
            )
        }

        // 2. Explicit pending confirmation (e.g. WhatsApp draft)
        if (hasPendingConfirmation) {
            if (Regex("^(yes|haan|ha|confirm|send|bhej do|bhej de|haan bhej do|ha bhej do|yes send|ok send|ok bhej do|theek hai bhej do)$|^(हाँ|भेज दो|हाँ भेज दो)$", RegexOption.IGNORE_CASE).matches(low)) {
                return OfflineIntent(
                    type = OfflineIntentType.CONFIRM_PENDING,
                    executionClass = ExecutionClass.LOCAL_DEVICE,
                    confidence = 0.99f,
                    label = "confirm action",
                )
            }
            if (Regex("^(no|nahi|cancel|mat bhejo|rehne do|stop|chhodo)$|^(नहीं|रद्द करो)$", RegexOption.IGNORE_CASE).matches(low)) {
                return OfflineIntent(
                    type = OfflineIntentType.CANCEL_PENDING,
                    executionClass = ExecutionClass.LOCAL_DEVICE,
                    confidence = 0.99f,
                    label = "cancel action",
                )
            }
        }

        // 3. Stop listening / quiet
        if (STOP_LISTENING_RE.containsMatchIn(text)) {
            return OfflineIntent(
                type = OfflineIntentType.STOP_LISTENING,
                executionClass = ExecutionClass.LOCAL_DEVICE,
                confidence = 0.98f,
                label = "stop listening",
            )
        }

        // 4. Context follow-ups ("thoda aur", "aur badhao", "ise band karo")
        if (lastIntent != null && Regex("^(?:thoda\\s+)?aur(?:\\s+(badhao|tez|zyada|up|kam|dheema|down))?$|^(?:ise|isko|usko)\\s+(?:band|off|stop)(?:\\s+(?:karo|kar))?$").matches(low)) {
            val isOff = Regex("(band|off|stop)").containsMatchIn(low)
            val isDown = Regex("(kam|dheema|down)").containsMatchIn(low)
            when (lastIntent.type) {
                OfflineIntentType.TORCH -> if (isOff) {
                    return OfflineIntent(OfflineIntentType.TORCH, ExecutionClass.LOCAL_DEVICE, 0.90f, "torch off", mapOf("enabled" to "false"))
                }
                OfflineIntentType.VOLUME -> return OfflineIntent(
                    OfflineIntentType.VOLUME,
                    ExecutionClass.LOCAL_DEVICE,
                    0.90f,
                    if (isOff) "volume mute" else if (isDown) "volume down" else "volume up",
                    mapOf("action" to if (isOff) "mute" else if (isDown) "down" else "up"),
                )
                OfflineIntentType.BRIGHTNESS -> return OfflineIntent(
                    OfflineIntentType.BRIGHTNESS,
                    ExecutionClass.LOCAL_DEVICE,
                    0.90f,
                    if (isDown || isOff) "brightness down" else "brightness up",
                    mapOf("action" to if (isOff) "min" else if (isDown) "down" else "up"),
                )
                OfflineIntentType.NAV_SCROLL -> return lastIntent.copy(confidence = 0.88f)
                else -> Unit
            }
        }

        // 5. Torch / Flashlight
        if (Regex("\\b(torch|flashlight|flash light|batti|light)\\b|टॉर्च|फ्लैशलाइट|लाइट").containsMatchIn(low)) {
            val off = Regex("\\b(off|band|close|stop|bujha|bujhao)\\b|बंद|बुझा").containsMatchIn(low)
            val on = Regex("\\b(on|chalu|jala|jalao|open|start|karo|kar)\\b|जला|चालू|ऑन").containsMatchIn(low)
            if (off || on || Regex("\\b(torch|flashlight|flash light)\\b|टॉर्च|फ्लैशलाइट").containsMatchIn(low)) {
                return OfflineIntent(
                    type = OfflineIntentType.TORCH,
                    executionClass = ExecutionClass.LOCAL_DEVICE,
                    confidence = 0.97f,
                    label = if (off) "torch off" else "torch on",
                    args = mapOf("enabled" to (!off).toString()),
                )
            }
        }

        // 6. Battery info
        if (Regex("\\b(battery|charging|charge|kitni battery|phone battery)\\b|बैटरी|चार्जिंग").containsMatchIn(low)) {
            return OfflineIntent(
                type = OfflineIntentType.BATTERY,
                executionClass = ExecutionClass.LOCAL_DEVICE,
                confidence = 0.96f,
                label = "battery",
            )
        }

        // 7. Volume control
        if (Regex("\\b(volume|awaz|awaaz|sound level)\\b|आवाज़|वॉल्यूम").containsMatchIn(low)) {
            val num = Regex("\\b(\\d{1,3})\\b").find(low)?.groupValues?.get(1)?.toIntOrNull()
            if (num != null) {
                return OfflineIntent(
                    OfflineIntentType.VOLUME,
                    ExecutionClass.LOCAL_DEVICE,
                    0.96f,
                    "volume $num%",
                    mapOf("level" to num.coerceIn(0, 100).toString()),
                )
            }
            val action = when {
                Regex("\\b(mute|zero|band)\\b|म्यूट").containsMatchIn(low) -> "mute"
                Regex("\\b(max|full)\\b|फुल").containsMatchIn(low) -> "max"
                Regex("\\b(up|badhao|badha|zyada|high|tej|increase)\\b|बढ़ा|तेज़").containsMatchIn(low) -> "up"
                Regex("\\b(down|kam|low|dheema|decrease|ghatao)\\b|कम|धीमा").containsMatchIn(low) -> "down"
                else -> "status"
            }
            return OfflineIntent(OfflineIntentType.VOLUME, ExecutionClass.LOCAL_DEVICE, 0.95f, "volume $action", mapOf("action" to action))
        }

        // 8. Brightness control (with safe settings-panel fallback)
        if (Regex("\\b(brightness|roshni|screen light)\\b|चमक|ब्राइटनेस").containsMatchIn(low)) {
            if (Regex("\\b(settings?|panel|open|kholo)\\b|सेटिंग").containsMatchIn(low)) {
                return OfflineIntent(OfflineIntentType.OPEN_SETTING_PANEL, ExecutionClass.LOCAL_DEVICE, 0.95f, "display settings", mapOf("target" to "display"))
            }
            val num = Regex("\\b(\\d{1,3})\\b").find(low)?.groupValues?.get(1)?.toIntOrNull()
            if (num != null) {
                return OfflineIntent(OfflineIntentType.BRIGHTNESS, ExecutionClass.LOCAL_DEVICE, 0.95f, "brightness $num%", mapOf("level" to num.coerceIn(5, 100).toString()))
            }
            val action = when {
                Regex("\\b(up|badhao|badha|zyada|high|tej|max|full|increase)\\b|बढ़ा|ज़्यादा").containsMatchIn(low) -> "up"
                Regex("\\b(down|kam|low|dheema|dim|decrease|ghatao|min)\\b|कम|धीमा").containsMatchIn(low) -> "down"
                else -> "panel"
            }
            return OfflineIntent(OfflineIntentType.BRIGHTNESS, ExecutionClass.LOCAL_DEVICE, 0.94f, "brightness $action", mapOf("action" to action))
        }

        // 9. Ringer modes
        if (Regex("\\b(silent|mute phone|phone mute|quiet mode)\\b|साइलेंट").containsMatchIn(low)) {
            return OfflineIntent(OfflineIntentType.RINGER, ExecutionClass.LOCAL_DEVICE, 0.94f, "ringer silent", mapOf("mode" to "silent"))
        }
        if (Regex("\\b(vibrate|vibration)\\b|वाइब्रेट").containsMatchIn(low)) {
            return OfflineIntent(OfflineIntentType.RINGER, ExecutionClass.LOCAL_DEVICE, 0.94f, "ringer vibrate", mapOf("mode" to "vibrate"))
        }
        if (Regex("\\b(unmute|normal mode|ring normal|sound on)\\b").containsMatchIn(low)) {
            return OfflineIntent(OfflineIntentType.RINGER, ExecutionClass.LOCAL_DEVICE, 0.94f, "ringer normal", mapOf("mode" to "normal"))
        }

        // 10. System settings panels (honest Android compatibility: never fake direct Wi-Fi/BT/NFC toggle)
        if (Regex("\\b(wi-?fi)\\b|वाईफाई").containsMatchIn(low) && Regex("\\b(on|off|open|kholo|settings?|panel|chalu|band)\\b|खोलो|सेटिंग").containsMatchIn(low)) {
            return OfflineIntent(OfflineIntentType.OPEN_SETTING_PANEL, ExecutionClass.LOCAL_DEVICE, 0.95f, "wifi panel", mapOf("target" to "wifi"))
        }
        if (Regex("\\b(bluetooth|bt)\\b|ब्लूटूथ").containsMatchIn(low) && Regex("\\b(on|off|open|kholo|settings?|panel|chalu|band)\\b|खोलो|सेटिंग").containsMatchIn(low)) {
            return OfflineIntent(OfflineIntentType.OPEN_SETTING_PANEL, ExecutionClass.LOCAL_DEVICE, 0.95f, "bluetooth settings", mapOf("target" to "bluetooth"))
        }
        if (Regex("\\b(nfc)\\b").containsMatchIn(low)) {
            return OfflineIntent(OfflineIntentType.OPEN_SETTING_PANEL, ExecutionClass.LOCAL_DEVICE, 0.95f, "nfc settings", mapOf("target" to "nfc"))
        }
        if (Regex("\\b(location|gps)\\b").containsMatchIn(low) && Regex("\\b(on|off|open|kholo|settings?)\\b").containsMatchIn(low)) {
            return OfflineIntent(OfflineIntentType.OPEN_SETTING_PANEL, ExecutionClass.LOCAL_DEVICE, 0.94f, "location settings", mapOf("target" to "location"))
        }
        if (Regex("\\b(accessibility)\\b").containsMatchIn(low) && Regex("\\b(open|kholo|settings?)\\b").containsMatchIn(low)) {
            return OfflineIntent(OfflineIntentType.OPEN_SETTING_PANEL, ExecutionClass.LOCAL_DEVICE, 0.95f, "accessibility settings", mapOf("target" to "accessibility"))
        }
        if (Regex("\\b(sound settings?|battery settings?|app permissions?)\\b").containsMatchIn(low)) {
            val tgt = when {
                "sound" in low -> "sound"
                "battery" in low -> "battery"
                else -> "permissions"
            }
            return OfflineIntent(OfflineIntentType.OPEN_SETTING_PANEL, ExecutionClass.LOCAL_DEVICE, 0.94f, "$tgt settings", mapOf("target" to tgt))
        }

        // 11. Navigation & Accessibility actions
        if (Regex("\\b(go home|home jao|home screen|home button|home par jao)\\b|होम स्क्रीन|होम पर जाओ").containsMatchIn(low)) {
            return OfflineIntent(OfflineIntentType.NAV_HOME, ExecutionClass.LOCAL_DEVICE, 0.97f, "home")
        }
        if (Regex("\\b(go back|back jao|peeche jao|piche jao|wapas jao|back button)\\b|पीछे जाओ|बैक").containsMatchIn(low)) {
            return OfflineIntent(OfflineIntentType.NAV_BACK, ExecutionClass.LOCAL_DEVICE, 0.97f, "back")
        }
        if (Regex("\\b(recent apps|recents|pichhle apps|running apps)\\b|रीसेंट ऐप्स").containsMatchIn(low)) {
            return OfflineIntent(OfflineIntentType.NAV_RECENTS, ExecutionClass.LOCAL_DEVICE, 0.95f, "recents")
        }
        if (Regex("\\b(quick settings|control center)\\b").containsMatchIn(low)) {
            return OfflineIntent(OfflineIntentType.QUICK_SETTINGS, ExecutionClass.LOCAL_DEVICE, 0.95f, "quick settings")
        }
        if (Regex("\\b(notification shade|notification panel|notifications kholo)\\b").containsMatchIn(low)) {
            return OfflineIntent(OfflineIntentType.NOTIFICATION_SHADE, ExecutionClass.LOCAL_DEVICE, 0.95f, "notification shade")
        }
        if (Regex("\\b(screenshot|screen shot|capture screen)\\b|स्क्रीनशॉट").containsMatchIn(low)) {
            return OfflineIntent(OfflineIntentType.SCREENSHOT, ExecutionClass.LOCAL_DEVICE, 0.95f, "screenshot")
        }
        if (Regex("\\b(read screen|screen padho|screen par kya hai)\\b|स्क्रीन पढ़ो").containsMatchIn(low)) {
            return OfflineIntent(OfflineIntentType.READ_SCREEN, ExecutionClass.LOCAL_DEVICE, 0.95f, "read screen")
        }
        if (Regex("\\b(scroll|neeche karo|upar karo|swipe)\\b|स्क्रॉल").containsMatchIn(low)) {
            val dir = when {
                Regex("\\b(up|upar|above)\\b|ऊपर").containsMatchIn(low) -> "up"
                Regex("\\b(left|baayein)\\b").containsMatchIn(low) -> "left"
                Regex("\\b(right|daayein)\\b").containsMatchIn(low) -> "right"
                else -> "down"
            }
            return OfflineIntent(OfflineIntentType.NAV_SCROLL, ExecutionClass.LOCAL_DEVICE, 0.95f, "scroll $dir", mapOf("direction" to dir))
        }
        val tapMatch = Regex("^(?:tap|click)\\s+(?:on\\s+)?(.+)").find(low)
        if (tapMatch != null) {
            return OfflineIntent(OfflineIntentType.TAP_TEXT, ExecutionClass.LOCAL_DEVICE, 0.90f, "tap screen", mapOf("text" to tapMatch.groupValues[1].trim()))
        }

        // 12. Notifications reading
        if (Regex("\\b(notifications?|whatsapp message)\\b|नोटिफिकेशन").containsMatchIn(low) &&
            Regex("\\b(padho|batao|read|check|dikhao|aaya|unread)\\b").containsMatchIn(low)
        ) {
            return OfflineIntent(OfflineIntentType.READ_NOTIFICATIONS, ExecutionClass.LOCAL_DEVICE, 0.94f, "notifications")
        }

        // 13. Time & Date (offline!)
        if (Regex("\\b(time|samay|waqt|kitne baje|baje hai|date|aaj ki tarikh|tarikh|today'?s date|aaj kaun sa din)\\b|समय|बजे|तारीख").containsMatchIn(low)) {
            return OfflineIntent(OfflineIntentType.TIME_DATE, ExecutionClass.LOCAL_KNOWLEDGE, 0.97f, "time & date")
        }

        // 14. Alarm & Timer
        if (Regex("\\balarm\\b|अलार्म").containsMatchIn(low) && "volume" !in low) {
            val m = Regex("(\\d{1,2})(?::(\\d{2}))?\\s*(am|pm)?").find(low)
            if (m != null) {
                var hour = m.groupValues[1].toIntOrNull() ?: 7
                val minute = m.groupValues[2].toIntOrNull() ?: 0
                val mer = m.groupValues[3]
                if (mer == "pm" && hour in 1..11) hour += 12
                if (mer == "am" && hour == 12) hour = 0
                return OfflineIntent(
                    OfflineIntentType.ALARM,
                    ExecutionClass.LOCAL_DEVICE,
                    0.95f,
                    "alarm",
                    mapOf("hour" to hour.coerceIn(0, 23).toString(), "minute" to minute.coerceIn(0, 59).toString()),
                )
            }
        }
        val timerMatch = Regex("(\\d+)\\s*(sec|secs|second|seconds|min|mins|minute|minutes|hr|hour|hours)\\s*(?:ka\\s+)?timer|timer\\s+(?:for\\s+)?(\\d+)\\s*(sec|secs|second|seconds|min|mins|minute|minutes|hr|hour|hours)").find(low)
        if (timerMatch != null) {
            val qty = (timerMatch.groupValues[1].ifEmpty { timerMatch.groupValues[3] }).toIntOrNull() ?: 1
            val unit = timerMatch.groupValues[2].ifEmpty { timerMatch.groupValues[4] }
            val mult = when {
                unit.startsWith("sec") -> 1
                unit.startsWith("h") -> 3600
                else -> 60
            }
            return OfflineIntent(
                OfflineIntentType.TIMER,
                ExecutionClass.LOCAL_DEVICE,
                0.95f,
                "timer",
                mapOf("seconds" to (qty * mult).coerceIn(1, 86400).toString()),
            )
        }

        // 15. Local Reminders (Room-persisted, 100% offline!)
        val remMin = Regex("remind(?:er)?(?:\\s+me)?\\s+(?:in\\s+)?(\\d+)\\s*(?:min|mins|minutes?)\\s+(?:to\\s+)?(.+)").find(low)
            ?: Regex("(\\d+)\\s*(?:min|mins|minute|minutes?)\\s+(?:baad|me)\\s+(?:yaad dilao|yaad dila dena|remind karo)\\s+(.+)").find(low)
        if (remMin != null) {
            return OfflineIntent(
                OfflineIntentType.REMINDER_ADD,
                ExecutionClass.LOCAL_KNOWLEDGE,
                0.96f,
                "add reminder",
                mapOf("minutes" to remMin.groupValues[1], "title" to remMin.groupValues[2].trim()),
            )
        }
        val remSimple = Regex("^(?:remind(?:er)?(?:\\s+me)?\\s+(?:to\\s+)?|yaad\\s+dilao\\s+)(.+)").find(text.trim())
        if (remSimple != null && !Regex("\\b(list|dikhao|batao|mere|my)\\b").containsMatchIn(low)) {
            return OfflineIntent(
                OfflineIntentType.REMINDER_ADD,
                ExecutionClass.LOCAL_KNOWLEDGE,
                0.90f,
                "add reminder",
                mapOf("minutes" to "30", "title" to remSimple.groupValues[1].trim()),
            )
        }
        if (Regex("\\b(list reminders|my reminders|mere reminders|reminders dikhao|reminders batao|show reminders)\\b").containsMatchIn(low)) {
            return OfflineIntent(OfflineIntentType.REMINDER_LIST, ExecutionClass.LOCAL_KNOWLEDGE, 0.96f, "reminders")
        }
        val remDone = Regex("(?:reminder\\s+done|complete\\s+reminder|reminder\\s+hatao)\\s+(.+)").find(low)
        if (remDone != null) {
            return OfflineIntent(OfflineIntentType.REMINDER_DONE, ExecutionClass.LOCAL_KNOWLEDGE, 0.90f, "complete reminder", mapOf("query" to remDone.groupValues[1].trim()))
        }

        // 16. Local Memory / Notes Save & Search (Room-persisted, 100% offline!)
        val noteSave = Regex("^(?:yaad rakhna|yaad rakho|remember(?:\\s+that)?|note likho|note save karo|save note)[:\\s-]+(.+)", RegexOption.IGNORE_CASE).find(text)
        if (noteSave != null) {
            return OfflineIntent(
                OfflineIntentType.NOTE_SAVE,
                ExecutionClass.LOCAL_KNOWLEDGE,
                0.95f,
                "save note",
                mapOf("fact" to noteSave.groupValues[1].trim()),
            )
        }
        val noteSearch = Regex("(?:search notes?|notes? me dhundo|memory search|yaad hai\\s+)(.+)").find(low)
        if (noteSearch != null) {
            return OfflineIntent(
                OfflineIntentType.NOTE_SEARCH,
                ExecutionClass.LOCAL_KNOWLEDGE,
                0.93f,
                "search notes",
                mapOf("query" to noteSearch.groupValues[1].replace("?", "").trim()),
            )
        }
        if (Regex("\\b(my memories|meri yaadein|list memories|kya yaad hai|show notes|mere notes)\\b").containsMatchIn(low)) {
            return OfflineIntent(OfflineIntentType.NOTE_SEARCH, ExecutionClass.LOCAL_KNOWLEDGE, 0.94f, "list notes", mapOf("query" to ""))
        }

        // 17. WhatsApp DRAFT (always requires explicit confirmation before opening/sending!)
        val waTo = Regex("whatsapp\\s+(?:par|pe|to)\\s+([a-z0-9\\s]{2,24}?)\\s+(?:ko\\s+)?(?:likho|message|msg|bhejo|draft)[:\\s-]+(.+)", RegexOption.IGNORE_CASE).find(text)
            ?: Regex("([a-z0-9\\s]{2,20}?)\\s+ko\\s+whatsapp\\s+(?:karo|bhejo|likho|message)[:\\s-]+(.+)", RegexOption.IGNORE_CASE).find(text)
        if (waTo != null) {
            return OfflineIntent(
                OfflineIntentType.WHATSAPP_DRAFT,
                ExecutionClass.LOCAL_DEVICE,
                0.94f,
                "whatsapp draft",
                mapOf("recipient" to waTo.groupValues[1].trim(), "message" to waTo.groupValues[2].trim()),
                needsConfirmation = true,
            )
        }

        // 18. Media controls & Music search
        if (Regex("\\b(next song|agla gaana|agla gana|gaana badlo|skip song|next track)\\b|अगला गाना").containsMatchIn(low)) {
            return OfflineIntent(OfflineIntentType.MEDIA_CONTROL, ExecutionClass.LOCAL_DEVICE, 0.96f, "next track", mapOf("action" to "next"))
        }
        if (Regex("\\b(previous song|pichhla gaana|pichla gana|previous track|last song)\\b|पिछला गाना").containsMatchIn(low)) {
            return OfflineIntent(OfflineIntentType.MEDIA_CONTROL, ExecutionClass.LOCAL_DEVICE, 0.96f, "previous track", mapOf("action" to "previous"))
        }
        if (Regex("\\b(music|song|gaana|gana)\\b|गाना|संगीत").containsMatchIn(low) && Regex("\\b(pause|stop|rok|roko|band)\\b|रोको").containsMatchIn(low)) {
            return OfflineIntent(OfflineIntentType.MEDIA_CONTROL, ExecutionClass.LOCAL_DEVICE, 0.95f, "pause media", mapOf("action" to "pause"))
        }
        if (Regex("\\b(gaana bajao|play song|youtube par)\\b").containsMatchIn(low)) {
            val q = low.replace("gaana bajao", "").replace("play song", "").replace("youtube par", "").replace("chalao", "").trim().ifEmpty { "romantic hindi song" }
            return OfflineIntent(OfflineIntentType.PLAY_MUSIC, ExecutionClass.LOCAL_DEVICE, 0.93f, "play music", mapOf("query" to q))
        }

        // 19. Camera & System Settings
        if (Regex("\\b(camera|selfie)\\b|कैमरा|सेल्फी").containsMatchIn(low) && Regex("\\b(open|kholo|start|chalu|lo)\\b|खोलो").containsMatchIn(low)) {
            return OfflineIntent(OfflineIntentType.OPEN_CAMERA, ExecutionClass.LOCAL_DEVICE, 0.96f, "camera")
        }
        if (Regex("\\b(settings?|setting)\\b|सेटिंग").containsMatchIn(low) && Regex("\\b(open|kholo)\\b|खोलो").containsMatchIn(low)) {
            return OfflineIntent(OfflineIntentType.OPEN_SETTING_PANEL, ExecutionClass.LOCAL_DEVICE, 0.95f, "settings", mapOf("target" to "settings"))
        }

        // 20. Open installed apps
        if (Regex("\\b(open|kholo|khol|launch|chala|chalao)\\b|खोलो|खोल").containsMatchIn(low)) {
            for ((pattern, app) in APP_ALIASES) {
                if (pattern.containsMatchIn(low)) {
                    return OfflineIntent(OfflineIntentType.OPEN_APP, ExecutionClass.LOCAL_DEVICE, 0.96f, "open $app", mapOf("app" to app))
                }
            }
            val generic = Regex("^(?:open|launch)\\s+([a-z0-9 ._'-]{2,28})$").find(low)
                ?: Regex("^([a-z0-9 ._'-]{2,28})\\s+(?:kholo|khol|open karo)$").find(low)
            if (generic != null) {
                val appName = generic.groupValues[1].trim()
                return OfflineIntent(OfflineIntentType.OPEN_APP, ExecutionClass.LOCAL_DEVICE, 0.82f, "open $appName", mapOf("app" to appName))
            }
        }

        // 21. Phone call lookup & SMS draft
        val callQuery = when {
            low.startsWith("call ") -> text.substring(5).trim()
            "ko call lagao" in low -> text.substringBefore("ko call lagao", "").trim()
            "ko call karo" in low -> text.substringBefore("ko call karo", "").trim()
            else -> null
        }
        if (!callQuery.isNullOrBlank()) {
            return OfflineIntent(OfflineIntentType.CALL_CONTACT, ExecutionClass.LOCAL_DEVICE, 0.93f, "call $callQuery", mapOf("query" to callQuery), needsConfirmation = true)
        }
        if (low.startsWith("sms ") || "message bhejo" in low) {
            return OfflineIntent(OfflineIntentType.SMS_DRAFT, ExecutionClass.LOCAL_DEVICE, 0.90f, "sms draft", needsConfirmation = true)
        }

        // 22. Downloaded offline skills listing / direct lookup
        if (Regex("\\b(list skills|meri skills|skills dikhao|installed skills|offline skills)\\b").containsMatchIn(low)) {
            return OfflineIntent(OfflineIntentType.LIST_SKILLS, ExecutionClass.LOCAL_KNOWLEDGE, 0.95f, "skills")
        }
        val skillMatch = installedSkillNames.firstOrNull { skillName ->
            val readable = skillName.replace('-', ' ').replace('_', ' ').lowercase()
            readable.length >= 3 && (low.contains("skill $readable") || low.contains("use $readable") || low == readable)
        }
        if (skillMatch != null) {
            return OfflineIntent(OfflineIntentType.RUN_LOCAL_SKILL, ExecutionClass.LOCAL_KNOWLEDGE, 0.88f, "skill $skillMatch", mapOf("name" to skillMatch))
        }

        // 23. Safe offline arithmetic (zero eval)
        val mathVal = evaluateSafeArithmetic(text)
        if (mathVal != null) {
            val formatted = if (mathVal == mathVal.roundToLong().toDouble()) mathVal.roundToLong().toString() else mathVal.toString()
            return OfflineIntent(OfflineIntentType.CALCULATE, ExecutionClass.LOCAL_KNOWLEDGE, 0.95f, "calculator", mapOf("result" to formatted, "expression" to text))
        }

        return null
    }

    /** Tiny recursive-descent arithmetic evaluator (+ - * / % parentheses; zero eval). */
    fun evaluateSafeArithmetic(raw: String): Double? {
        val cleaned = raw
            .replace(Regex("\\b(kitna hota hai|kitna hai|calculate|calc|what is|equals|batao|karo)\\b|कितना होता है|कितना है", RegexOption.IGNORE_CASE), "")
            .replace(Regex("[x×]", RegexOption.IGNORE_CASE), "*")
            .replace("÷", "/")
            .replace(Regex("\\bplus\\b", RegexOption.IGNORE_CASE), "+")
            .replace(Regex("\\bminus\\b", RegexOption.IGNORE_CASE), "-")
            .replace(Regex("\\b(times|into|guna)\\b", RegexOption.IGNORE_CASE), "*")
            .replace(Regex("\\b(divided by|divide|bhag)\\b", RegexOption.IGNORE_CASE), "/")
            .replace("?", "")
            .trim()
        if (cleaned.isEmpty() || !Regex("^[0-9+\\-*/().%\\s]+$").matches(cleaned) || !Regex("[+\\-*/%]").containsMatchIn(cleaned)) {
            return null
        }
        val tokens = Regex("\\d+(?:\\.\\d+)?|[+\\-*/()%]").findAll(cleaned).map { it.value }.toList()
        if (tokens.size < 3) return null
        var pos = 0

        fun parseExpr(): Double {
            var v = 0.0
            fun parseFactor(): Double {
                if (pos >= tokens.size) return Double.NaN
                return when (tokens[pos]) {
                    "(" -> {
                        pos++
                        val inner = parseExpr()
                        if (pos < tokens.size && tokens[pos] == ")") pos++
                        inner
                    }
                    "-" -> { pos++; -parseFactor() }
                    "+" -> { pos++; parseFactor() }
                    else -> tokens[pos++].toDoubleOrNull() ?: Double.NaN
                }
            }
            fun parseTerm(): Double {
                var t = parseFactor()
                while (pos < tokens.size && tokens[pos] in listOf("*", "/", "%")) {
                    val op = tokens[pos++]
                    val rhs = parseFactor()
                    if ((op == "/" || op == "%") && rhs == 0.0) return Double.NaN
                    t = when (op) {
                        "*" -> t * rhs
                        "/" -> t / rhs
                        else -> t % rhs
                    }
                }
                return t
            }
            v = parseTerm()
            while (pos < tokens.size && tokens[pos] in listOf("+", "-")) {
                val op = tokens[pos++]
                val rhs = parseTerm()
                v = if (op == "+") v + rhs else v - rhs
            }
            return v
        }

        val out = parseExpr()
        if (pos != tokens.size || !out.isFinite()) return null
        return ((out * 10000.0).roundToLong()) / 10000.0
    }
}
