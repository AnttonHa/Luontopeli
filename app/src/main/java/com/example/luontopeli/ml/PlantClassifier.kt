package com.example.luontopeli.ml

import android.content.Context
import android.net.Uri
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.label.ImageLabeling
import com.google.mlkit.vision.label.defaults.ImageLabelerOptions
import kotlinx.coroutines.tasks.await

/**
 * ML Kit -pohjainen kuvanluokittelija.
 * Käyttää Googlen valmista on-device -mallia yleisten kohteiden tunnistamiseen.
 */
class PlantClassifier {

    // Käytetään oletusasetuksia (varmuusraja 0.5)
    private val labeler = ImageLabeling.getClient(ImageLabelerOptions.DEFAULT_OPTIONS)

    /**
     * Tunnistaa kohteet annetusta kuvasta.
     * @param uri Kuvan URI-osoite
     * @param context Android-konteksti
     * @return ClassificationResult (Success, NoMatch tai Error)
     */
    suspend fun classify(uri: Uri, context: Context): ClassificationResult {
        return try {
            val image = InputImage.fromFilePath(context, uri)
            val labels = labeler.process(image).await()

            if (labels.isNotEmpty()) {
                val topResult = labels[0]
                
                // Tarkistetaan onko kyseessä luontokohde (lisätty sienet)
                val isNature = labels.any { label -> 
                    val text = label.text.lowercase()
                    text.contains("plant") || text.contains("flower") || 
                    text.contains("tree") || text.contains("leaf") || 
                    text.contains("nature") || text.contains("forest") ||
                    text.contains("fungus") || text.contains("mushroom")
                }

                if (isNature) {
                    ClassificationResult.Success(
                        label = translateLabel(topResult.text),
                        confidence = topResult.confidence
                    )
                } else {
                    ClassificationResult.NotNature(labels)
                }
            } else {
                ClassificationResult.NoMatch
            }
        } catch (e: Exception) {
            ClassificationResult.Error(e.message ?: "Tuntematon virhe tunnistuksessa")
        }
    }

    /**
     * Sulkee ML Kit -asiakkaan resurssien säästämiseksi.
     */
    fun close() {
        labeler.close()
    }

    /**
     * Yksinkertainen kääntäjä yleisimmille ML Kit -leimoille.
     */
    private fun translateLabel(label: String): String {
        return when (label.lowercase()) {
            "plant" -> "Kasvi"
            "flower" -> "Kukka"
            "tree" -> "Puu"
            "leaf" -> "Lehti"
            "grass" -> "Ruoho"
            "nature" -> "Luonto"
            "forest" -> "Metsä"
            "vegetable" -> "Kasvis"
            "fungus" -> "Sieni"
            "mushroom" -> "Sieni"
            "edible mushroom" -> "Ruokasieni"
            else -> label
        }
    }
}
