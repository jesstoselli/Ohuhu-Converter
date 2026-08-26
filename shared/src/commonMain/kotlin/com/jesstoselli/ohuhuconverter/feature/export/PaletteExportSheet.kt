package com.jesstoselli.ohuhuconverter.feature.export

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import ohuhuconverter.shared.generated.resources.Res
import ohuhuconverter.shared.generated.resources.export_palette
import ohuhuconverter.shared.generated.resources.export_palette_title
import ohuhuconverter.shared.generated.resources.save_image
import ohuhuconverter.shared.generated.resources.share_image
import org.jetbrains.compose.resources.stringResource

@Composable
fun PaletteExportIconButton(onClick: () -> Unit) {
    val label = stringResource(Res.string.export_palette)
    val color = MaterialTheme.colorScheme.primary
    IconButton(onClick = onClick, modifier = Modifier.semantics { contentDescription = label }) {
        Canvas(Modifier.size(24.dp)) {
            val stroke = Stroke(width = 2.2.dp.toPx(), cap = StrokeCap.Round)
            drawLine(color, Offset(size.width * .5f, size.height * .08f), Offset(size.width * .5f, size.height * .62f), strokeWidth = stroke.width, cap = stroke.cap)
            drawLine(color, Offset(size.width * .5f, size.height * .08f), Offset(size.width * .28f, size.height * .3f), strokeWidth = stroke.width, cap = stroke.cap)
            drawLine(color, Offset(size.width * .5f, size.height * .08f), Offset(size.width * .72f, size.height * .3f), strokeWidth = stroke.width, cap = stroke.cap)
            drawPath(
                path = androidx.compose.ui.graphics.Path().apply {
                    moveTo(size.width * .18f, size.height * .48f)
                    lineTo(size.width * .18f, size.height * .9f)
                    lineTo(size.width * .82f, size.height * .9f)
                    lineTo(size.width * .82f, size.height * .48f)
                },
                color = color,
                style = stroke,
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PaletteExportSheet(
    content: PaletteExportContent,
    coordinator: PaletteExportCoordinator,
    onDismiss: () -> Unit,
    onResult: (PaletteExportResult) -> Unit,
) {
    val scope = rememberCoroutineScope()
    var working by remember { mutableStateOf(false) }

    fun execute(operation: suspend () -> PaletteExportResult) {
        if (working) return
        working = true
        scope.launch {
            val result = operation()
            working = false
            onResult(result)
            if (result == PaletteExportResult.Saved || result == PaletteExportResult.SharePresented) onDismiss()
        }
    }

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp).padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(stringResource(Res.string.export_palette_title), style = MaterialTheme.typography.headlineSmall)
            Button(
                onClick = { execute { coordinator.save(content) } },
                enabled = !working,
                modifier = Modifier.fillMaxWidth().height(52.dp),
            ) {
                Text(stringResource(Res.string.save_image))
            }
            OutlinedButton(
                onClick = { execute { coordinator.share(content) } },
                enabled = !working,
                modifier = Modifier.fillMaxWidth().height(52.dp),
            ) {
                Text(stringResource(Res.string.share_image))
            }
        }
    }
}
