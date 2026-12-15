package dev.deftu.resowolution.util

import org.polyfrost.oneconfig.api.platform.v1.Platform

//? if >=1.21 {
import net.minecraft.locale.Language
//?} else {
/*import net.minecraft.client.Minecraft
*///?}

object Translations {
    // On 1.8.9 OneConfig's lookup formats a missing key as null and throws, so missing keys come back as-is.
    fun get(key: String, vararg args: Any?): String {
        val i18n = Platform.i18n()
        return if (i18n.hasTranslation(key)) i18n.translateString(key, *args) else key
    }

    /** A value whose identity changes whenever another language is loaded. */
    fun language(): Any? {
        //? if >=1.21 {
        return Language.getInstance()
        //?} else {
        /*return Minecraft.getInstance().languageManager.language
        *///?}
    }
}
