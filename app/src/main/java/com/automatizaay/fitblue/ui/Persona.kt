package com.automatizaay.fitblue.ui

import androidx.annotation.ColorRes
import com.automatizaay.fitblue.BuildConfig
import com.automatizaay.fitblue.R

object Persona {
    val isEle: Boolean get() = BuildConfig.IS_ELE
    val label: String get() = if (isEle) "Ele" else "Ela"

    @get:ColorRes
    val headerBgRes: Int
        get() = if (isEle) R.color.header_bg_ele else R.color.header_bg_ela

    @get:ColorRes
    val notifBgRes: Int
        get() = if (isEle) R.color.relay_bg_ele else R.color.relay_bg_ela
}
