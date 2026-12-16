package io.github.roggzuay.ondalune.data.look

import io.github.roggzuay.ondalune.data.model.*
import io.github.roggzuay.ondalune.data.recipe.RecipeCodec
import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject
import org.json.JSONTokener

object LookCodec {
    const val Format = "ondalune-theme"
    const val Version = 1
    const val MaxBytes = 16 * 1024
    const val IdPattern = "^[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}$"
    const val SeedPattern = "^#[0-9A-Fa-f]{6}$"
    private val idPattern = Regex(IdPattern)
    private val seedPattern = Regex(SeedPattern)
    private val forbidden = Regex(RecipeCodec.TextForbiddenPattern)
    private val createdAt = Regex(RecipeCodec.CreatedAtPattern)

    fun decode(text: String): LookResult {
        fun invalid(message: String) = LookResult.Invalid(listOf(LookError("(file)", message)))
        if (text.toByteArray(Charsets.UTF_8).size > MaxBytes) return invalid("Larger than 16 KiB")
        val clean = text.removePrefix("\uFEFF")
        RecipeCodec.nestingProblem(clean)?.let { return invalid(it) }
        val root = try {
            val tokens = JSONTokener(clean)
            val value = tokens.nextValue()
            if (value !is JSONObject || tokens.nextClean() != '\u0000') return invalid("Expected one JSON object")
            value
        } catch (_: JSONException) { return invalid("Invalid JSON")
        } catch (_: StackOverflowError) { return invalid("Nested too deeply") }
        val version = root.opt("version")
        if (root.opt("format") == Format && version is Number && version.toDouble().isFinite() &&
            version.toDouble() == kotlin.math.floor(version.toDouble()) && version.toDouble() > Version) return LookResult.TooNew
        val walk = Walk()
        val look = walk.look(root)
        return if (walk.errors.isEmpty()) LookResult.Ok(look) else LookResult.Invalid(walk.errors)
    }

    private class Walk {
        val errors = mutableListOf<LookError>()
        private fun bad(path: String, message: String): Nothing? { errors += LookError(path, message); return null }
        private fun text(value: Any?, path: String, max: Int, min: Int = 0): String? =
            if (value is String && value.codePointCount(0, value.length) in min..max && !forbidden.containsMatchIn(value)) value
            else bad(path, "Use plain text, $min–$max characters, without links or hidden controls")
        private fun bool(value: Any?, path: String): Boolean? = value as? Boolean ?: bad(path, "Expected true or false")
        private fun number(value: Any?, path: String, min: Float, max: Float): Float? =
            if (value is Number && value.toDouble().isFinite() && value.toDouble() in min.toDouble()..max.toDouble()) value.toFloat()
            else bad(path, "Expected a number from $min to $max")
        private fun <E> enum(value: Any?, path: String, names: Map<E, String>): E? =
            names.entries.firstOrNull { it.value == value }?.key ?: bad(path, "Unknown option")
        private fun obj(value: Any?, path: String, read: (String, Any?, String) -> Any?): Map<String, Any?>? {
            if (value !is JSONObject) return bad(path, "Expected an object")
            val values = linkedMapOf<String, Any?>()
            for (key in value.keys()) values[key] = read(key, value.opt(key), if (path.isEmpty()) key else "$path.$key")
            return values
        }
        /** Fields that live in an option table, beside the ones this part reads itself. */
        private fun option(group: OptionGroup<*>, key: String, value: Any?, path: String): Any? {
            val field = group.fields.firstOrNull { it.name == key } ?: return bad(path, "Unknown field")
            return field.type.read(value, path, errors)
        }
        private fun patch(group: OptionGroup<*>, values: Map<String, Any?>): OptionPatch {
            val names = group.fields.map { it.name }.toSet()
            return OptionPatch(buildMap { values.forEach { (key, value) -> if (key in names && value != null) put(key, value) } })
        }
        private fun page(group: OptionGroup<*>, value: Any?, path: String): OptionPatch? =
            if (value is JSONObject) group.patch(value, path, errors) else bad(path, "Expected an object")
        private fun readHome(value: Any?, path: String): HomeChoice? {
            if (value == "default") return HomeChoice.Default
            if (value !is JSONArray) return bad(path, "Expected default or a list of Home sections")
            if (value.length() !in 1..HomeSection.entries.size) return bad(path, "Choose 1–12 Home sections")
            val sections = (0 until value.length()).mapNotNull { enum(value.opt(it), "$path[$it]", LookNames.HomeSections) }
            if (sections.distinct().size != sections.size) return bad(path, "Home sections must be unique")
            return HomeChoice.Sections(sections)
        }
        /** The order of the bar. Themes made by 2.4.0 to 2.4.2 hold five `{id, space}` objects; their gaps are dropped. */
        private fun readNavigation(value: Any?, path: String): NavigationLayout? {
            val limits = NavigationLayout.MinShown..NavigationLayout.MaxShown
            if (value !is JSONArray || value.length() !in limits) return bad(path, "Choose ${limits.first}–${limits.last} navigation buttons")
            if (value.opt(0) is JSONObject) return readSpacedNavigation(value, path)
            val ids = (0 until value.length()).mapNotNull { i ->
                (value.opt(i) as? String)?.takeIf { it in NavigationLayout.Known } ?: bad("$path[$i]", "Unknown destination")
            }
            if (ids.size != value.length()) return null
            if (ids.distinct().size != ids.size) return bad(path, "Each destination can be used once")
            val missing = NavigationLayout.Required - ids.toSet()
            if (missing.isNotEmpty()) return bad(path, "Home and Library must be on the bar")
            return NavigationLayout(ids)
        }
        private fun readSpacedNavigation(value: JSONArray, path: String): NavigationLayout? {
            if (value.length() != 5) return bad(path, "Expected all five navigation buttons")
            val buttons = (0 until value.length()).mapNotNull { i ->
                val p = "$path[$i]"
                val values = obj(value.opt(i), p) { key, v, field -> when (key) {
                    "id" -> if (v in NavigationLayout.Default.ids) v as String else bad(field, "Unknown destination")
                    "space" -> number(v, field, 0f, 1f)
                    else -> bad(field, "Unknown field")
                } } ?: return@mapNotNull null
                for (key in listOf("id", "space")) if (!values.containsKey(key)) bad("$p.$key", "Required")
                val id = values["id"] as? String ?: return@mapNotNull null
                val space = values["space"] as? Float ?: return@mapNotNull null
                id to space
            }
            if (buttons.size == 5 && (buttons.map { it.first }.toSet().size != 5 || buttons.zipWithNext().any { (a, b) -> a.second > b.second }))
                return bad(path, "Each destination must occur once, with positions in increasing order")
            return NavigationLayout(buttons.map { it.first })
        }
        private fun colors(value: Any?, path: String): LookColors? {
            val values = obj(value, path) { key, v, p -> when (key) {
                "mode" -> enum(v, p, LookNames.AppThemeModes)
                "source" -> enum(v, p, LookNames.AppColorSources)
                "seed" -> if (v is String && seedPattern.matches(v)) v else bad(p, "Expected #RRGGBB")
                "palette" -> enum(v, p, LookNames.ThemePalettes)
                "contrast" -> number(v, p, -1f, 1f)
                else -> bad(p, "Unknown field")
            } } ?: return null
            if (values["source"] == AppColorSource.CUSTOM && !values.containsKey("seed")) bad("$path.seed", "A custom colour needs a seed")
            return LookColors(
                mode = values["mode"] as? AppThemeMode,
                source = values["source"] as? AppColorSource,
                seed = values["seed"] as? String,
                palette = values["palette"] as? ThemePalette,
                contrast = values["contrast"] as? Float
            )
        }
        private fun text(value: Any?, path: String): LookText? {
            val values = obj(value, path) { key, v, p -> when (key) {
                "header" -> enum(v, p, LookNames.AppFonts)
                "body" -> enum(v, p, LookNames.AppFonts)
                "monoBadges" -> bool(v, p)
                "eyebrows" -> bool(v, p)
                else -> bad(p, "Unknown field")
            } } ?: return null
            return LookText(
                header = values["header"] as? AppFont,
                body = values["body"] as? AppFont,
                monoBadges = values["monoBadges"] as? Boolean,
                eyebrows = values["eyebrows"] as? Boolean
            )
        }
        private fun shapes(value: Any?, path: String): LookShapes? {
            val values = obj(value, path) { key, v, p -> when (key) {
                "corners" -> enum(v, p, LookNames.CornerStylePresets)
                "art" -> enum(v, p, LookNames.ArtShapes)
                "rowArt" -> enum(v, p, LookNames.ArtShapes)
                "artBorder" -> bool(v, p)
                "standardShapes" -> bool(v, p)
                else -> bad(p, "Unknown field")
            } } ?: return null
            return LookShapes(
                corners = values["corners"] as? CornerStylePreset,
                art = values["art"] as? ArtShape,
                rowArt = values["rowArt"] as? ArtShape,
                artBorder = values["artBorder"] as? Boolean,
                standardShapes = values["standardShapes"] as? Boolean
            )
        }
        private fun lists(value: Any?, path: String): LookLists? {
            val values = obj(value, path) { key, v, p -> when (key) {
                "cardRows" -> bool(v, p)
                "cardTiles" -> bool(v, p)
                "shelfPlayButtons" -> bool(v, p)
                "nowPlayingRow" -> enum(v, p, LookNames.NowPlayingRows)
                "codecBadges" -> bool(v, p)
                else -> option(PageOptionFields.Lists, key, v, p)
            } } ?: return null
            return LookLists(
                cardRows = values["cardRows"] as? Boolean,
                cardTiles = values["cardTiles"] as? Boolean,
                shelfPlayButtons = values["shelfPlayButtons"] as? Boolean,
                nowPlayingRow = values["nowPlayingRow"] as? NowPlayingRow,
                codecBadges = values["codecBadges"] as? Boolean,
                options = patch(PageOptionFields.Lists, values)
            )
        }
        private fun home(value: Any?, path: String): LookHome? {
            val values = obj(value, path) { key, v, p -> when (key) {
                "sections" -> readHome(v, p)
                else -> option(PageOptionFields.Home, key, v, p)
            } } ?: return null
            return LookHome(
                sections = values["sections"] as? HomeChoice,
                options = patch(PageOptionFields.Home, values)
            )
        }
        private fun hero(value: Any?, path: String): LookHero? {
            val values = obj(value, path) { key, v, p -> when (key) {
                "layout" -> enum(v, p, LookNames.HeroLayouts)
                "shapes" -> enum(v, p, LookNames.HeroShapeSets)
                "variety" -> enum(v, p, LookNames.HeroVarietys)
                else -> bad(p, "Unknown field")
            } } ?: return null
            return LookHero(
                layout = values["layout"] as? HeroLayout,
                shapes = values["shapes"] as? HeroShapeSet,
                variety = values["variety"] as? HeroVariety
            )
        }
        private fun player(value: Any?, path: String): LookPlayer? {
            val values = obj(value, path) { key, v, p -> when (key) {
                "background" -> enum(v, p, LookNames.PlayerBackgroundAnimationStyles)
                "seekBar" -> enum(v, p, LookNames.SeekBarStyles)
                "remainingTime" -> bool(v, p)
                "formatBadge" -> bool(v, p)
                "starButton" -> bool(v, p)
                else -> bad(p, "Unknown field")
            } } ?: return null
            return LookPlayer(
                background = values["background"] as? PlayerBackgroundAnimationStyle,
                seekBar = values["seekBar"] as? SeekBarStyle,
                remainingTime = values["remainingTime"] as? Boolean,
                formatBadge = values["formatBadge"] as? Boolean,
                starButton = values["starButton"] as? Boolean
            )
        }
        private fun navigation(value: Any?, path: String): LookNavigation? {
            val values = obj(value, path) { key, v, p -> when (key) {
                "dock" -> enum(v, p, LookNames.DockStyles)
                "hideMiniPlayerOnScroll" -> bool(v, p)
                "buttons" -> readNavigation(v, p)
                else -> option(PageOptionFields.Nav, key, v, p)
            } } ?: return null
            return LookNavigation(
                dock = values["dock"] as? DockStyle,
                hideMiniPlayerOnScroll = values["hideMiniPlayerOnScroll"] as? Boolean,
                buttons = values["buttons"] as? NavigationLayout,
                options = patch(PageOptionFields.Nav, values)
            )
        }
        private fun feel(value: Any?, path: String): LookFeel? {
            val values = obj(value, path) { key, v, p -> when (key) {
                "motion" -> enum(v, p, LookNames.MotionStyles)
                "haptics" -> bool(v, p)
                else -> bad(p, "Unknown field")
            } } ?: return null
            return LookFeel(
                motion = values["motion"] as? MotionStyle,
                haptics = values["haptics"] as? Boolean
            )
        }
        fun look(root: JSONObject): Look {
            val values = obj(root, "") { key, value, path -> when (key) {
                "format" -> if (value == Format) value else bad(path, "Expected ondalune-theme")
                "version" -> if (value is Number && value.toDouble() == Version.toDouble()) value else bad(path, "Expected version 1")
                "id" -> if (value is String && idPattern.matches(value)) value else bad(path, "Expected a lowercase UUID")
                "name" -> text(value, path, 60, 1)
                "author" -> text(value, path, 40)
                "description" -> text(value, path, 280)
                "createdAt" -> if (value is String && value.length <= RecipeCodec.MaxCreatedAt && createdAt.matches(value)) value else bad(path, "Expected a UTC time")
                "colors" -> colors(value, path)
                "text" -> text(value, path)
                "shapes" -> shapes(value, path)
                "lists" -> lists(value, path)
                "home" -> home(value, path)
                "hero" -> hero(value, path)
                "player" -> player(value, path)
                "navigation" -> navigation(value, path)
                "feel" -> feel(value, path)
                "library" -> page(PageOptionFields.Library, value, path)
                "album" -> page(PageOptionFields.Album, value, path)
                "artist" -> page(PageOptionFields.Artist, value, path)
                else -> bad(path, "Unknown field")
            } }!!
            for (key in listOf("format", "version", "id", "name")) if (!values.containsKey(key)) bad(key, "Required")
            return Look(
                id = values["id"] as? String ?: "",
                name = values["name"] as? String ?: "",
                author = values["author"] as? String,
                description = values["description"] as? String,
                createdAt = values["createdAt"] as? String,
                colors = values["colors"] as? LookColors,
                text = values["text"] as? LookText,
                shapes = values["shapes"] as? LookShapes,
                lists = values["lists"] as? LookLists,
                home = values["home"] as? LookHome,
                hero = values["hero"] as? LookHero,
                player = values["player"] as? LookPlayer,
                navigation = values["navigation"] as? LookNavigation,
                feel = values["feel"] as? LookFeel,
                library = values["library"] as? OptionPatch,
                album = values["album"] as? OptionPatch,
                artist = values["artist"] as? OptionPatch
            )
        }
    }

    fun encode(look: Look): String = JSONObject().apply {
        put("format", Format)
        put("version", Version)
        put("id", look.id)
        put("name", look.name)
        look.author?.let { put("author", it) }
        look.description?.let { put("description", it) }
        look.createdAt?.let { put("createdAt", it) }
        look.colors?.let { section -> put("colors", JSONObject().apply {
            section.mode?.let { put("mode", LookNames.AppThemeModes.getValue(it)) }
            section.source?.let { put("source", LookNames.AppColorSources.getValue(it)) }
            section.seed?.let { put("seed", it) }
            section.palette?.let { put("palette", LookNames.ThemePalettes.getValue(it)) }
            section.contrast?.let { put("contrast", it) }
        }) }
        look.text?.let { section -> put("text", JSONObject().apply {
            section.header?.let { put("header", LookNames.AppFonts.getValue(it)) }
            section.body?.let { put("body", LookNames.AppFonts.getValue(it)) }
            section.monoBadges?.let { put("monoBadges", it) }
            section.eyebrows?.let { put("eyebrows", it) }
        }) }
        look.shapes?.let { section -> put("shapes", JSONObject().apply {
            section.corners?.let { put("corners", LookNames.CornerStylePresets.getValue(it)) }
            section.art?.let { put("art", LookNames.ArtShapes.getValue(it)) }
            section.rowArt?.let { put("rowArt", LookNames.ArtShapes.getValue(it)) }
            section.artBorder?.let { put("artBorder", it) }
            section.standardShapes?.let { put("standardShapes", it) }
        }) }
        look.lists?.let { section -> put("lists", JSONObject().apply {
            section.cardRows?.let { put("cardRows", it) }
            section.cardTiles?.let { put("cardTiles", it) }
            section.shelfPlayButtons?.let { put("shelfPlayButtons", it) }
            section.nowPlayingRow?.let { put("nowPlayingRow", LookNames.NowPlayingRows.getValue(it)) }
            section.codecBadges?.let { put("codecBadges", it) }
            putOptions(section.options, PageOptionFields.Lists)
        }) }
        look.home?.let { section -> put("home", JSONObject().apply {
            section.sections?.let { put("sections", when (it) { HomeChoice.Default -> "default"; is HomeChoice.Sections -> JSONArray(it.list.map { section -> LookNames.HomeSections.getValue(section) }) }) }
            putOptions(section.options, PageOptionFields.Home)
        }) }
        look.hero?.let { section -> put("hero", JSONObject().apply {
            section.layout?.let { put("layout", LookNames.HeroLayouts.getValue(it)) }
            section.shapes?.let { put("shapes", LookNames.HeroShapeSets.getValue(it)) }
            section.variety?.let { put("variety", LookNames.HeroVarietys.getValue(it)) }
        }) }
        look.player?.let { section -> put("player", JSONObject().apply {
            section.background?.let { put("background", LookNames.PlayerBackgroundAnimationStyles.getValue(it)) }
            section.seekBar?.let { put("seekBar", LookNames.SeekBarStyles.getValue(it)) }
            section.remainingTime?.let { put("remainingTime", it) }
            section.formatBadge?.let { put("formatBadge", it) }
            section.starButton?.let { put("starButton", it) }
        }) }
        look.navigation?.let { section -> put("navigation", JSONObject().apply {
            section.dock?.let { put("dock", LookNames.DockStyles.getValue(it)) }
            section.hideMiniPlayerOnScroll?.let { put("hideMiniPlayerOnScroll", it) }
            section.buttons?.let { put("buttons", JSONArray(it.sanitized().ids)) }
            putOptions(section.options, PageOptionFields.Nav)
        }) }
        look.feel?.let { section -> put("feel", JSONObject().apply {
            section.motion?.let { put("motion", LookNames.MotionStyles.getValue(it)) }
            section.haptics?.let { put("haptics", it) }
        }) }
        look.library?.let { put("library", it.toJson(PageOptionFields.Library)) }
        look.album?.let { put("album", it.toJson(PageOptionFields.Album)) }
        look.artist?.let { put("artist", it.toJson(PageOptionFields.Artist)) }
    }.toString(2)

    private fun JSONObject.putOptions(patch: OptionPatch, group: OptionGroup<*>) {
        val json = patch.toJson(group)
        json.keys().forEach { put(it, json.get(it)) }
    }
}
