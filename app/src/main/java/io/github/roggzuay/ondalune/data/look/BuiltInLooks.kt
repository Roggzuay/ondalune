package io.github.roggzuay.ondalune.data.look

import android.content.res.AssetManager

object BuiltInLooks {
    private val files = listOf("ondalune", "atomic", "rubber-hose", "chrome-y2k", "paper", "midnight")
    fun all(assets: AssetManager): List<Look> = files.map { stem ->
        val result = assets.open("themes/$stem.ondalune-theme.json").bufferedReader().use { LookCodec.decode(it.readText()) }
        check(result is LookResult.Ok) { "Invalid built-in theme $stem: $result" }
        result.look.copy(id = "builtin:$stem")
    }
}
