package com.jesstoselli.ohuhuconverter.catalog

import com.jesstoselli.ohuhuconverter.domain.Catalog

fun interface CatalogRepository {
    suspend fun load(): Result<Catalog>
}
