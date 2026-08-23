package com.jesstoselli.ohuhuconverter.catalog

import ohuhuconverter.shared.generated.resources.Res

class BundledCatalogRepository(
    private val decoder: CatalogDecoder = CatalogDecoder(),
) : CatalogRepository {
    override suspend fun load() = runCatching {
        val text = Res.readBytes("files/catalog.json").decodeToString()
        decoder.decode(text)
    }
}
