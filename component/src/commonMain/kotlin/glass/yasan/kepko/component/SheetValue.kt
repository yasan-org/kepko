package glass.yasan.kepko.component

/**
 * The positions a bottom sheet can rest in.
 */
public enum class SheetValue {

    /** The sheet is off screen. */
    Hidden,

    /** The sheet is as tall as its content, up to the height of the screen. */
    Expanded,

    /** The sheet covers half of the screen. Only available when the content is taller than that. */
    PartiallyExpanded,
}
