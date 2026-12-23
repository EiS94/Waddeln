package com.schaubeck.waddeln.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import com.schaubeck.waddeln.platform.Log
import kotlinx.coroutines.CancellationException
import kotlin.io.encoding.Base64
import com.schaubeck.waddeln.resources.Res
import com.schaubeck.waddeln.resources.allStringArrayResources
import com.schaubeck.waddeln.resources.allStringResources
import org.jetbrains.compose.resources.StringArrayResource
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.getString
import org.jetbrains.compose.resources.getStringArray

/**
 * All texts of the app, read once at start. Compose resources are read asynchronously, but view
 * models build speech bubbles and messages right away; they take their texts from here.
 */
class Strings(private val texts: Map<String, String>, private val arrays: Map<String, List<String>>) {

    /** The text [id] with its placeholders (%1$s, %2$d, ...) filled in from [args]. */
    fun get(id: StringResource, vararg args: Any): String = format(texts.getValue(id.key), args)

    fun array(id: StringArrayResource): List<String> = arrays.getValue(id.key)

    companion object {
        /** Written by the Compose resources plugin from values/strings.xml. */
        private const val FILE = "values/strings.commonMain.cvr"

        /**
         * Reads the file with all texts once. The library's own getString reads it again for every single
         * text, which delayed the start in the browser by a second or more; it only steps in if the file
         * is not as expected (e.g. after an update of the library).
         */
        suspend fun load(): Strings {
            val read = try {
                parse(Res.readBytes(FILE).decodeToString())
            } catch (e: CancellationException) {
                throw e
            } catch (e: Throwable) {
                Log.w("Strings", "Text file not readable, reading the texts one by one", e)
                Strings(emptyMap(), emptyMap())
            }
            return Strings(
                texts = Res.allStringResources.values.associate { it.key to (read.texts[it.key] ?: getString(it)) },
                arrays = Res.allStringArrayResources.values.associate { it.key to (read.arrays[it.key] ?: getStringArray(it)) },
            )
        }

        /** Lines like `string|key|<Base64>` and `string-array|key|<Base64>,<Base64>`; others are left out. */
        internal fun parse(file: String): Strings {
            val texts = mutableMapOf<String, String>()
            val arrays = mutableMapOf<String, List<String>>()
            for (line in file.lineSequence()) {
                val parts = line.split('|')
                if (parts.size != 3) continue
                val (type, key, value) = parts
                when (type) {
                    "string" -> texts[key] = decode(value)
                    "string-array" -> arrays[key] = value.split(',').map(::decode)
                }
            }
            return Strings(texts, arrays)
        }

        private fun decode(value: String): String = Base64.decode(value).decodeToString()

        private val PLACEHOLDER = Regex("""%(\d+)\$[ds]""")

        /** Fills in positional placeholders the way Compose resources and Android do for text and numbers. */
        fun format(template: String, args: Array<out Any>): String =
            if (args.isEmpty()) template else PLACEHOLDER.replace(template) { match ->
                args.getOrNull(match.groupValues[1].toInt() - 1)?.toString() ?: match.value
            }
    }
}

/** The texts for the screens, provided once by the app. */
val LocalStrings = staticCompositionLocalOf<Strings> { error("No texts provided") }

/** The text [id]. The screens use this instead of the library's function of the same name, which reads each text from the file. */
@Composable
fun stringResource(id: StringResource, vararg args: Any): String = LocalStrings.current.get(id, *args)
