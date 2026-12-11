package com.drinkbird.nexttram.domain

enum class Line { RED, GREEN }

/** The feed's two directions. Screens never show these words: see [terminus]. */
enum class Direction {
    INBOUND, OUTBOUND;

    val opposite get() = if (this == INBOUND) OUTBOUND else INBOUND
}

data class Stop(
    val code: String,
    val name: String,
    val line: Line,
    val latitude: Double,
    val longitude: Double,
)

// In the city centre the Green Line splits: these stops have trams one way only.
private val northboundOnly = setOf("WES", "OGP", "OUP")
private val southboundOnly = setOf("TRY", "MAR", "PAR")

// Where a line ends, or its branch does: no trams go further.
private val inboundEnds = setOf("TPT", "CON", "BRO")
private val outboundEnds = setOf("TAL", "SAG", "BRI")

// After Belgard the Red Line splits in two.
private val tallaghtBranch = setOf("COO", "HOS", "TAL")
private val saggartBranch = setOf("FET", "CVN", "CIT", "FOR", "SAG")

/** The directions that trams leave this stop in. */
val Stop.directions: List<Direction>
    get() = when (code) {
        in northboundOnly, in outboundEnds -> listOf(Direction.INBOUND)
        in southboundOnly, in inboundEnds -> listOf(Direction.OUTBOUND)
        else -> Direction.entries
    }

/** Where trams in this direction end up, which is how people name a direction. */
fun Stop.terminus(direction: Direction): String = when (line) {
    Line.GREEN -> if (direction == Direction.INBOUND) "Broombridge" else "Brides Glen"
    Line.RED -> when {
        direction == Direction.INBOUND -> "The Point"
        code in tallaghtBranch -> "Tallaght"
        code in saggartBranch -> "Saggart"
        else -> "Tallaght / Saggart"
    }
}
