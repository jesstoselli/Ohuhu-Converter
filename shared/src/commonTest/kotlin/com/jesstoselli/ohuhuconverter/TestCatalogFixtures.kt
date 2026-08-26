package com.jesstoselli.ohuhuconverter

val validCatalogJson =
    """
    {
      "metadata": {
        "schemaVersion": 1,
        "catalogVersion": "test",
        "generatedAt": "2026-08-23T00:00:00Z",
        "sourceSummaries": []
      },
      "markers": [
        {"id":"copic:b00","system":"copic","code":"B00","name":"Frost Blue","reviewStatus":"imported","sourceOnly":false},
        {"id":"copic:120","system":"copic","code":"120","name":"Black","reviewStatus":"imported","sourceOnly":false},
        {"id":"ohuhu_current:120","system":"ohuhu_current","code":"120","name":"Black","reviewStatus":"verified","sourceOnly":false},
        {"id":"ohuhu_former:120","system":"ohuhu_former","code":"120","name":"Black","reviewStatus":"verified","sourceOnly":false},
        {"id":"ohuhu_current:b05","system":"ohuhu_current","code":"B05","name":"Blue Horizon","reviewStatus":"verified","sourceOnly":false},
        {"id":"ohuhu_current:b03","system":"ohuhu_current","code":"B03","name":"Robin's Egg Blue","reviewStatus":"verified","sourceOnly":false},
        {"id":"ohuhu_former:b030","system":"ohuhu_former","code":"B030","name":"Robin's Egg Blue","reviewStatus":"verified","sourceOnly":false}
      ],
      "ohuhuColors": [
        {
          "id":"ohuhu_color:b03",
          "currentMarkerId":"ohuhu_current:b03",
          "formerMarkerId":"ohuhu_former:b030",
          "hex":"#8FD3D8",
          "rgb":{"red":143,"green":211,"blue":216},
          "cmyk":{"cyan":34,"magenta":2,"yellow":0,"black":15},
          "brightness":190.15,
          "reviewStatus":"verified"
        }
      ],
      "matches": [
        {
          "id":"match:copic:b00->ohuhu_former:b030",
          "sourceMarkerId":"copic:b00",
          "targetMarkerId":"ohuhu_former:b030",
          "quality":"unspecified",
          "source":{"document":"fixture.pdf","page":1,"row":1},
          "reviewStatus":"imported",
          "note":null
        }
      ],
      "markerSets": [
        {"id":"set:48-pastel-sweetness","name":"48 Pastel Sweetness","expectedSize":48},
        {"id":"set:320-colors","name":"320 Colors","expectedSize":320}
      ],
      "setMemberships": [
        {"markerId":"ohuhu_current:b03","setId":"set:48-pastel-sweetness"},
        {"markerId":"ohuhu_current:b03","setId":"set:320-colors"}
      ]
    }
    """.trimIndent()

fun searchFixtureCatalog() =
    com.jesstoselli.ohuhuconverter.catalog.CatalogDecoder().decode(validCatalogJson)

fun paletteFixtureCatalog(size: Int): com.jesstoselli.ohuhuconverter.domain.Catalog {
    val markers = (1..size).map { index ->
        com.jesstoselli.ohuhuconverter.domain.MarkerIdentity(
            id = "ohuhu_current:c$index",
            system = com.jesstoselli.ohuhuconverter.domain.MarkerSystem.OhuhuCurrent,
            code = "C$index",
            name = "Color $index",
            reviewStatus = com.jesstoselli.ohuhuconverter.domain.ReviewStatus.Verified,
            sourceOnly = false,
        )
    }
    val colors = markers.mapIndexed { index, marker ->
        com.jesstoselli.ohuhuconverter.domain.OhuhuColor(
            id = "color:${marker.code}",
            currentMarkerId = marker.id,
            formerMarkerId = "former:${marker.code}",
            hex = "#${(0x334455 + index * 0x050505).toString(16).padStart(6, '0')}",
            rgb = com.jesstoselli.ohuhuconverter.domain.Rgb(51 + index * 5, 68 + index * 5, 85 + index * 5),
            cmyk = com.jesstoselli.ohuhuconverter.domain.Cmyk(0, 0, 0, 0),
            brightness = 60.0 + index,
            reviewStatus = com.jesstoselli.ohuhuconverter.domain.ReviewStatus.Verified,
        )
    }
    return com.jesstoselli.ohuhuconverter.domain.Catalog(
        metadata = com.jesstoselli.ohuhuconverter.domain.CatalogMetadata(1, "test", "now", emptyList()),
        markers = markers,
        ohuhuColors = colors,
        matches = emptyList(),
        markerSets = emptyList(),
        setMemberships = emptyList(),
    )
}
