package br.com.robyy2k.droidboost

import java.util.Locale

/**
 * Bilíngue PT/EN seguindo o idioma do sistema: português -> PT,
 * qualquer outro idioma -> EN. Dicionário interno equivalente a
 * values/values-en (a UI é montada em código); os recursos em
 * res/values e res/values-en cobrem os textos declarativos.
 */
object Lang {
    val en: Boolean get() = Locale.getDefault().language != "pt"
    fun t(pt: String, enText: String): String = if (en) enText else pt
}
