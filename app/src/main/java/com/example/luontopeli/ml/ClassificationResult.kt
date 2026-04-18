package com.example.luontopeli.ml

import com.google.mlkit.vision.label.ImageLabel

/**
 * ML Kit -tunnistuksen tulosvaihtoehdot.
 */
sealed class ClassificationResult {
    /** Tunnistus onnistui: label = nimi, confidence = varmuus (0-1) */
    data class Success(val label: String, val confidence: Float) : ClassificationResult()
    /** Tunnistus ei löytänyt mitään tai varmuus oli liian matala */
    object NoMatch : ClassificationResult()
    /** Tunnistus löysi jotain, mutta se ei vaikuta olevan luontokohde */
    data class NotNature(val allLabels: List<ImageLabel>) : ClassificationResult()
    /** Tapahtui virhe (esim. tiedostoa ei löytynyt) */
    data class Error(val message: String) : ClassificationResult()
}
