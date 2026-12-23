package com.critter.prototype

// Where things sit on the home screen, and how the app drawer behaves (from 0.25).
// No Android code in here, so the logic tests cover it.

/**
 * Where the ask bar sits on the home screen, and so where the ask panel sits while you talk.
 * [along] is how far down the screen it is, 0 at the top and 1 at the bottom: the owner wants to
 * drag it anywhere one day, and that would be stored as a number like this.
 */
enum class AskSpot(val id: String, val label: String, val along: Float) {
    Top("top", "Top", 0f),
    Middle("middle", "Middle", 0.5f),
    Bottom("bottom", "Bottom", 1f),
    ;

    companion object {
        /** Bottom, where it has always been, unless the owner moved it. */
        fun byId(id: String?): AskSpot = entries.firstOrNull { it.id == id } ?: Bottom
    }
}

/**
 * The room the face gets when the ask bar isn't at the bottom: whichever is taller, the space above
 * the bar or the space between the bar and the pinned apps. All in pixels from the top of the screen.
 * Returns the region's top and bottom, or null when there's no room worth drawing in.
 */
fun faceRoom(screenTop: Float, barTop: Float, barBottom: Float, lowerTop: Float): Pair<Float, Float>? {
    val above = barTop - screenTop
    val below = lowerTop - barBottom
    val room = if (above >= below) screenTop to barTop else barBottom to lowerTop
    return if (room.second - room.first < 40f) null else room
}

/** How the app drawer moves through the apps. Samsung's own Apps screen does both. */
enum class DrawerPaging(val id: String, val label: String) {
    /** Samsung's default ("custom order"): pages of icons, swiped sideways. */
    Pages("pages", "Pages, swipe sideways"),

    /** Samsung's alphabetical order since One UI 7: one long list, scrolled up and down. */
    Scroll("scroll", "One list, scroll up and down"),
    ;

    companion object {
        fun byId(id: String?): DrawerPaging = entries.firstOrNull { it.id == id } ?: Pages
    }
}

/** Where the drawer's search box sits. Samsung moved it to the bottom in One UI 7, for one-handed use. */
enum class SearchSpot(val id: String, val label: String) {
    Bottom("bottom", "Bottom"),
    Top("top", "Top"),
    ;

    companion object {
        fun byId(id: String?): SearchSpot = entries.firstOrNull { it.id == id } ?: Bottom
    }
}

/** The column counts the owner can pick for the drawer. */
val DRAWER_COLUMN_CHOICES = listOf(4, 5)
const val DRAWER_COLUMNS_DEFAULT = 5

/** How many rows of icons fit on one page, given the grid's height and one cell's height. At least 1. */
fun drawerRows(gridHeight: Float, cellHeight: Float): Int =
    if (cellHeight <= 0f) 1 else (gridHeight / cellHeight).toInt().coerceIn(1, 12)

/** The apps split into pages of [columns] × [rows]. Always at least one page, even with no apps. */
fun <T> drawerPages(apps: List<T>, columns: Int, rows: Int): List<List<T>> {
    val perPage = (columns.coerceAtLeast(1)) * (rows.coerceAtLeast(1))
    return if (apps.isEmpty()) listOf(emptyList()) else apps.chunked(perPage)
}

/** What a finished swipe on the home screen means. */
enum class Swipe { OpenApps, PullShade, Nothing }

/**
 * Decides a swipe on the home screen once the finger lifts. [dragged] is how far it moved, in pixels,
 * negative for up. [opened] is how far the drawer had followed the finger (0 to 1). A quarter of the way
 * is enough to open it; a downward swipe of [shadeAfter] pixels pulls the notification shade.
 */
fun swipeVerdict(dragged: Float, opened: Float, shadeAfter: Float, upOpens: Boolean, downPulls: Boolean): Swipe = when {
    upOpens && dragged < 0f && opened >= 0.25f -> Swipe.OpenApps
    downPulls && dragged >= shadeAfter -> Swipe.PullShade
    else -> Swipe.Nothing
}

/** How far the drawer has followed a finger that moved [dragged] pixels (up is negative) on a screen [height] tall. */
fun drawerFollow(dragged: Float, height: Float): Float =
    if (height <= 0f) 0f else (-dragged / (height * 0.5f)).coerceIn(0f, 1f)
