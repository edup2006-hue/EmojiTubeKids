package com.emojitube.kids.data

import android.content.Context
import android.graphics.Paint
import com.emojitube.kids.EmojiCategory
import com.emojitube.kids.EmojiItem

object EmojiRepository {

    private class Row(
        val group: Int,
        val emoji: String,
        val label: String,
        val skins: List<String>,
    )

    private class CatDef(val group: Int, val icon: String, val title: String)

    private val CATS = listOf(
        CatDef(0, "😀", "Carinhas"),
        CatDef(1, "👋", "Pessoas"),
        CatDef(3, "🐶", "Animais e natureza"),
        CatDef(4, "🍎", "Comida"),
        CatDef(5, "🚗", "Viagens e lugares"),
        CatDef(6, "⚽", "Atividades"),
        CatDef(7, "💡", "Objetos"),
        CatDef(8, "💖", "Símbolos"),
        CatDef(9, "🏁", "Bandeiras"),
    )

    /** Lê assets/emojis.tsv e devolve só os emojis que este aparelho consegue desenhar. */
    fun load(context: Context): List<EmojiCategory> {
        val rows = ArrayList<Row>()
        context.assets.open("emojis.tsv").bufferedReader(Charsets.UTF_8).useLines { lines ->
            for (line in lines) {
                val p = line.split('\t')
                if (p.size < 3) continue
                val g = p[0].toIntOrNull() ?: continue
                val skins = if (p.size > 3 && p[3].isNotBlank()) {
                    p[3].split(' ').filter { it.isNotBlank() }
                } else {
                    emptyList()
                }
                rows.add(Row(g, p[1], p[2], skins))
            }
        }

        val paint = Paint()
        val supported = rows.filter { paint.hasGlyph(it.emoji) }
        // Se por algum motivo quase nada passar no teste, mostra tudo.
        val useFilter = supported.size >= 200
        val usable = if (useFilter) supported else rows

        val result = ArrayList<EmojiCategory>()
        for (def in CATS) {
            val items = usable
                .filter { it.group == def.group }
                .distinctBy { it.emoji }
                .map { r ->
                    val skins = if (useFilter) r.skins.filter { s -> paint.hasGlyph(s) } else r.skins
                    EmojiItem(r.emoji, r.label, skins)
                }
            if (items.isNotEmpty()) result.add(EmojiCategory(def.icon, def.title, items))
        }
        return result
    }
}
