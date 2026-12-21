package com.drinkbird.nexttram.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import androidx.wear.compose.material3.ListHeader
import androidx.wear.compose.material3.MaterialTheme
import androidx.wear.compose.material3.Text
import com.drinkbird.nexttram.R

/** The privacy policy in short, with the address of the full one. Google Play asks for it in the app. */
@Composable
fun PrivacyScreen() {
    ListScreen {
        item { ListHeader { Text(stringResource(R.string.privacy)) } }
        for (paragraph in listOf(
            R.string.privacy_no_data,
            R.string.privacy_location,
            R.string.privacy_sent,
            R.string.privacy_stored,
        )) {
            item { Note(stringResource(paragraph)) }
        }
        item {
            Note(stringResource(R.string.privacy_full), MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
