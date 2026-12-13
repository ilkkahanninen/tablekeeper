package tablekeeper.core

/** Domain errors; App's StatusPages maps each to an HTTP status. */
class NotFound(what: String) : RuntimeException("$what not found")
class BadRequest(msg: String) : RuntimeException(msg)
/** A form that was refused: every mistake at once, as the form field's name -> what to do about it. */
class FormErrors(val fields: Map<String, String>) : RuntimeException(fields.values.joinToString(". "))
class HiddenFromAudience : RuntimeException("This node is GM-only and can't be printed for players")
