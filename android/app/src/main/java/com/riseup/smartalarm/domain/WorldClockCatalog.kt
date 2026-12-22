package com.riseup.smartalarm.domain

data class WorldCity(
    val id: String,
    val city: String,
    val country: String,
    val zoneId: String
)

object WorldClockCatalog {
    val allCities: List<WorldCity> = listOf(
        WorldCity("yangon", "Yangon", "Myanmar", "Asia/Yangon"),
        WorldCity("mandalay", "Mandalay", "Myanmar", "Asia/Yangon"),
        WorldCity("bangkok", "Bangkok", "Thailand", "Asia/Bangkok"),
        WorldCity("singapore", "Singapore", "Singapore", "Asia/Singapore"),
        WorldCity("kuala_lumpur", "Kuala Lumpur", "Malaysia", "Asia/Kuala_Lumpur"),
        WorldCity("tokyo", "Tokyo", "Japan", "Asia/Tokyo"),
        WorldCity("seoul", "Seoul", "South Korea", "Asia/Seoul"),
        WorldCity("delhi", "New Delhi", "India", "Asia/Kolkata"),
        WorldCity("dubai", "Dubai", "UAE", "Asia/Dubai"),
        WorldCity("london", "London", "United Kingdom", "Europe/London"),
        WorldCity("paris", "Paris", "France", "Europe/Paris"),
        WorldCity("berlin", "Berlin", "Germany", "Europe/Berlin"),
        WorldCity("new_york", "New York", "United States", "America/New_York"),
        WorldCity("chicago", "Chicago", "United States", "America/Chicago"),
        WorldCity("los_angeles", "Los Angeles", "United States", "America/Los_Angeles"),
        WorldCity("toronto", "Toronto", "Canada", "America/Toronto"),
        WorldCity("sydney", "Sydney", "Australia", "Australia/Sydney"),
        WorldCity("auckland", "Auckland", "New Zealand", "Pacific/Auckland"),
        WorldCity("hong_kong", "Hong Kong", "China", "Asia/Hong_Kong"),
        WorldCity("taipei", "Taipei", "Taiwan", "Asia/Taipei"),
        WorldCity("jakarta", "Jakarta", "Indonesia", "Asia/Jakarta"),
        WorldCity("manila", "Manila", "Philippines", "Asia/Manila"),
        WorldCity("istanbul", "Istanbul", "Turkey", "Europe/Istanbul"),
        WorldCity("zurich", "Zurich", "Switzerland", "Europe/Zurich")
    )

    val defaultSelectedIds: Set<String> = setOf("yangon", "bangkok", "singapore", "tokyo", "london")

    fun findById(id: String): WorldCity? = allCities.firstOrNull { it.id == id }

    fun search(query: String): List<WorldCity> {
        val trimmed = query.trim().lowercase()
        if (trimmed.isEmpty()) return allCities
        return allCities.filter {
            it.city.lowercase().contains(trimmed) ||
                it.country.lowercase().contains(trimmed) ||
                it.zoneId.lowercase().contains(trimmed)
        }
    }
}
