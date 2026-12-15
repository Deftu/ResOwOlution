package dev.deftu.resowolution.util

class TranslatedText(val key: String) {
    private var language: Any? = UNSET
    private var text = key

    fun get(): String {
        val current = Translations.language()
        if (current !== language) {
            language = current
            text = Translations.get(key)
        }

        return text
    }

    override fun toString(): String = get()

    private companion object {
        val UNSET = Any()
    }
}
