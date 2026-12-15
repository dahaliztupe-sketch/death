package com.deathvalleyos.game.sim

/**
 * Authoritative offline catalog of 36 helpdesk tickets across all 4 chapters:
 * GARAGE (12: 4 INTERN, 4 LEVEL_1, 4 LEVEL_2), VALLEY (8), OPEN_DESERT (8), LEGACY (8).
 */
object TicketData {

    val allTickets: List<SupportTicket> =
        GarageTicketsData.tickets +
            ValleyAndDesertTicketsData.valleyTickets +
            ValleyAndDesertTicketsData.desertTickets +
            LegacyTicketsData.tickets

    private val ticketsById: Map<String, SupportTicket> = allTickets.associateBy { it.id }

    fun ticketsForChapter(chapter: Chapter): List<SupportTicket> = when (chapter) {
        Chapter.GARAGE -> GarageTicketsData.tickets
        Chapter.VALLEY -> ValleyAndDesertTicketsData.valleyTickets
        Chapter.OPEN_DESERT -> ValleyAndDesertTicketsData.desertTickets
        Chapter.LEGACY -> LegacyTicketsData.tickets
    }

    fun findById(id: String): SupportTicket? =
        ticketsById[id] ?: ProceduralTicketGenerator.findOrNull(id)
}
