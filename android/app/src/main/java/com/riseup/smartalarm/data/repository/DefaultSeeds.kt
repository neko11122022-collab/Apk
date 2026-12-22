package com.riseup.smartalarm.data.repository

import com.riseup.smartalarm.data.local.entity.MotivationQuoteEntity
import com.riseup.smartalarm.data.local.entity.RoutineTaskEntity
import com.riseup.smartalarm.data.local.entity.SoundItemEntity

object DefaultSeeds {

    val builtInSounds: List<SoundItemEntity> = listOf(
        SoundItemEntity(
            uri = "builtin://horizon_pulse",
            title = "Horizon Pulse",
            subtitle = "Crisp rising blue-chord tone",
            isBuiltIn = true
        ),
        SoundItemEntity(
            uri = "builtin://morning_beacon",
            title = "Morning Beacon",
            subtitle = "Clear alternating chime",
            isBuiltIn = true
        ),
        SoundItemEntity(
            uri = "builtin://zen_glass",
            title = "Zen Glass",
            subtitle = "Soft harmonic wake wave",
            isBuiltIn = true
        ),
        SoundItemEntity(
            uri = "builtin://solar_strike",
            title = "Solar Strike",
            subtitle = "High-energy sharp alarm",
            isBuiltIn = true
        ),
        SoundItemEntity(
            uri = "system://default_alarm",
            title = "Device Default Alarm",
            subtitle = "Android system ringtone",
            isBuiltIn = true
        )
    )

    val motivationQuotes: List<MotivationQuoteEntity> = listOf(
        MotivationQuoteEntity(
            text = "Win the first hour of the morning and you win the day.",
            author = "RISEUP Daily",
            language = "en",
            isFavorite = true
        ),
        MotivationQuoteEntity(
            text = "Discipline weighs ounces, while regret weighs tons.",
            author = "Jim Rohn",
            language = "en"
        ),
        MotivationQuoteEntity(
            text = "Small steps repeated every sunrise build extraordinary results.",
            author = "RISEUP Daily",
            language = "en"
        ),
        MotivationQuoteEntity(
            text = "Do not negotiate with the snooze button. Rise with purpose.",
            author = "RISEUP Daily",
            language = "en"
        ),
        MotivationQuoteEntity(
            text = "မနက်ခင်းကို အနိုင်ယူနိုင်သူဟာ တစ်နေ့တာလုံးကို အနိုင်ယူနိုင်ပါတယ်။",
            author = "RISEUP မြန်မာ",
            language = "my",
            isFavorite = true
        ),
        MotivationQuoteEntity(
            text = "ကြိုးစားမှုသေးသေးလေးတွေကို နေ့တိုင်းပြုလုပ်ခြင်းက ကြီးမားတဲ့အောင်မြင်မှုကို ဖန်တီးပေးပါတယ်။",
            author = "RISEUP မြန်မာ",
            language = "my"
        ),
        MotivationQuoteEntity(
            text = "အိပ်မက်တွေကို အကောင်အထည်ဖော်ဖို့ အကောင်းဆုံးအချိန်က ဒီမနက်ခင်းပါပဲ။",
            author = "RISEUP မြန်မာ",
            language = "my"
        ),
        MotivationQuoteEntity(
            text = "ခက်ခဲတဲ့ခြေလှမ်းတိုင်းဟာ သင့်ကို ပိုမိုသန်မာတဲ့လူတစ်ယောက် ဖြစ်စေပါတယ်။",
            author = "RISEUP မြန်မာ",
            language = "my"
        )
    )

    val starterRoutineTasks: List<RoutineTaskEntity> = listOf(
        RoutineTaskEntity(title = "Drink a full glass of water", reminderEnabled = false, reminderHour = 6, reminderMinute = 30, sortOrder = 0),
        RoutineTaskEntity(title = "Stretch for 5 minutes", reminderEnabled = false, reminderHour = 6, reminderMinute = 40, sortOrder = 1),
        RoutineTaskEntity(title = "Write top 3 priorities for today", reminderEnabled = false, reminderHour = 7, reminderMinute = 0, sortOrder = 2)
    )
}
