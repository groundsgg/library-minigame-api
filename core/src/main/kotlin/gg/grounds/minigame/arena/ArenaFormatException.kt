package gg.grounds.minigame.arena

/**
 * Thrown when arena data cannot be read.
 *
 * The message always names the [path] into the document, because the alternative — "invalid
 * point" against a file with two hundred of them — is not a usable error for whoever
 * authored the map.
 *
 * @property path dotted path to the offending value, e.g. `groups.team:red[2]`
 */
class ArenaFormatException(val path: String, message: String, cause: Throwable? = null) :
    IllegalArgumentException("$path: $message", cause)
