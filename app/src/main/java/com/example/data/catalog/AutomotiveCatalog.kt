package com.example.data.catalog

import com.example.data.model.RarityTier

enum class CatalogCategory {
    CAR,
    BIKE
}

data class CarCatalogEntry(
    val id: String,
    val manufacturer: String,
    val model: String,
    val generation: String,
    val productionYears: String,
    val trims: List<String>,
    val engineSpec: String,
    val performanceSpec: String,
    val rarity: RarityTier,
    val spotterCues: String,
    val officialSource: String,
    val category: CatalogCategory = CatalogCategory.CAR
)

object AutomotiveCatalog {
    val entries: List<CarCatalogEntry> by lazy {
        GERMAN_AND_ITALIAN_CATALOG + JDM_US_UK_GLOBAL_CATALOG + MOTORCYCLE_AND_BIKE_CATALOG
    }

    val allManufacturers: List<String> by lazy {
        entries.map { it.manufacturer }.distinct().sorted()
    }

    val carManufacturers: List<String> by lazy {
        entries.filter { it.category == CatalogCategory.CAR }.map { it.manufacturer }.distinct().sorted()
    }

    val bikeManufacturers: List<String> by lazy {
        entries.filter { it.category == CatalogCategory.BIKE }.map { it.manufacturer }.distinct().sorted()
    }
}
