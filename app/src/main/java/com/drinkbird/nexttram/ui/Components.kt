package com.drinkbird.nexttram.ui

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.wear.compose.foundation.lazy.TransformingLazyColumn
import androidx.wear.compose.foundation.lazy.TransformingLazyColumnItemScope
import androidx.wear.compose.foundation.lazy.TransformingLazyColumnScope
import androidx.wear.compose.foundation.lazy.rememberTransformingLazyColumnState
import androidx.wear.compose.material3.Button
import androidx.wear.compose.material3.ButtonDefaults
import androidx.wear.compose.material3.MaterialTheme
import androidx.wear.compose.material3.ScreenScaffold
import androidx.wear.compose.material3.SurfaceTransformation
import androidx.wear.compose.material3.Text
import androidx.wear.compose.material3.lazy.rememberTransformationSpec
import androidx.wear.compose.material3.lazy.transformedHeight

/** A screen that scrolls, by touch or with the crown. */
@Composable
fun ListScreen(content: TransformingLazyColumnScope.() -> Unit) {
    val list = rememberTransformingLazyColumnState()
    ScreenScaffold(scrollState = list) { padding ->
        TransformingLazyColumn(state = list, contentPadding = padding, content = content)
    }
}

/** A button as wide as the screen, that shrinks towards the round screen's top and bottom. */
@Composable
fun TransformingLazyColumnItemScope.ListButton(
    text: String,
    onClick: () -> Unit,
    isMain: Boolean = false,
    secondaryText: String? = null,
    textColor: Color = Color.Unspecified,
) {
    val spec = rememberTransformationSpec()
    Button(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth().transformedHeight(this, spec),
        transformation = SurfaceTransformation(spec),
        colors = if (isMain) ButtonDefaults.buttonColors() else ButtonDefaults.filledTonalButtonColors(),
        label = {
            // Beside a second line, as in the list of favourites, both start at the left.
            val align = if (secondaryText == null) TextAlign.Center else TextAlign.Start
            Text(text, Modifier.fillMaxWidth(), color = textColor, textAlign = align)
        },
        secondaryLabel = secondaryText?.let { { Text(it) } },
    )
}

@Composable
fun Note(text: String, color: Color = MaterialTheme.colorScheme.onSurface) {
    Text(
        text,
        Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp),
        style = MaterialTheme.typography.bodyMedium,
        color = color,
        textAlign = TextAlign.Center,
    )
}
