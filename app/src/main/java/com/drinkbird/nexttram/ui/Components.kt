package com.drinkbird.nexttram.ui

import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.wear.compose.foundation.lazy.TransformingLazyColumn
import androidx.wear.compose.foundation.lazy.TransformingLazyColumnItemScope
import androidx.wear.compose.foundation.lazy.TransformingLazyColumnScope
import androidx.wear.compose.foundation.lazy.rememberTransformingLazyColumnState
import androidx.wear.compose.material3.Button
import androidx.wear.compose.material3.ButtonDefaults
import androidx.wear.compose.material3.ListHeader
import androidx.wear.compose.material3.ListHeaderDefaults
import androidx.wear.compose.material3.MaterialTheme
import androidx.wear.compose.material3.RadioButton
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

/**
 * How far a list's last lines of text stay from the bottom of the screen, as a part of its height.
 * Any lower, and a round screen is narrower than the text.
 */
private const val TEXT_BOTTOM_PADDING = 0.22f

/** Shrinks and fades the item towards the round screen's top and bottom, as buttons do. */
@Composable
fun Modifier.shrinkAtEdges(item: TransformingLazyColumnItemScope): Modifier {
    val spec = rememberTransformationSpec()
    return transformedHeight(item, spec).graphicsLayer {
        with(spec) { applyContainerTransformation(with(item) { scrollProgress }) }
    }
}

@Composable
fun TransformingLazyColumnItemScope.Header(content: @Composable RowScope.() -> Unit) {
    val spec = rememberTransformationSpec()
    ListHeader(
        Modifier.fillMaxWidth().transformedHeight(this, spec)
            .minimumVerticalContentPadding(ListHeaderDefaults.minimumTopListContentPadding, 0.dp),
        transformation = SurfaceTransformation(spec),
        content = content,
    )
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
        // Keeps the last button of a list where the round screen is wide enough for all of it.
        modifier = Modifier.fillMaxWidth().transformedHeight(this, spec)
            .minimumVerticalContentPadding(ButtonDefaults.minimumVerticalListContentPadding),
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

/** One of a few options. */
@Composable
fun TransformingLazyColumnItemScope.Choice(
    text: String,
    isSelected: Boolean,
    onSelect: () -> Unit,
    secondaryText: String? = null,
) {
    val spec = rememberTransformationSpec()
    RadioButton(
        selected = isSelected,
        onSelect = onSelect,
        modifier = Modifier.fillMaxWidth().transformedHeight(this, spec),
        transformation = SurfaceTransformation(spec),
        label = { Text(text) },
        secondaryLabel = secondaryText?.let { { Text(it) } },
    )
}

@Composable
fun TransformingLazyColumnItemScope.Note(
    text: String,
    color: Color = MaterialTheme.colorScheme.onSurface,
) {
    val bottom = LocalConfiguration.current.screenHeightDp.dp * TEXT_BOTTOM_PADDING
    Text(
        text,
        Modifier.minimumVerticalContentPadding(0.dp, bottom).shrinkAtEdges(this)
            .fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp),
        style = MaterialTheme.typography.bodyMedium,
        color = color,
        textAlign = TextAlign.Center,
    )
}
