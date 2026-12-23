package com.riseup.smartalarm.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.riseup.smartalarm.R
import com.riseup.smartalarm.data.local.entity.MotivationQuoteEntity
import com.riseup.smartalarm.ui.components.GlassCard
import com.riseup.smartalarm.ui.components.ScreenHeader
import com.riseup.smartalarm.ui.components.SegmentedControl
import com.riseup.smartalarm.ui.motion.LiquidGlassButton
import com.riseup.smartalarm.ui.motion.LiquidGlassIconButton
import com.riseup.smartalarm.ui.motion.RiseUpMotion
import com.riseup.smartalarm.ui.theme.LocalGlassTokens

@Composable
fun MotivationScreen(
    quotes: List<MotivationQuoteEntity>,
    onBack: () -> Unit,
    onAddQuote: (text: String, author: String) -> Unit,
    onToggleFavorite: (MotivationQuoteEntity) -> Unit,
    onDeleteQuote: (MotivationQuoteEntity) -> Unit
) {
    val tokens = LocalGlassTokens.current
    var filterIndex by remember { mutableIntStateOf(0) }
    var showAddDialog by remember { mutableStateOf(false) }

    val filtered = remember(quotes, filterIndex) {
        when (filterIndex) {
            1 -> quotes.filter { it.language == "en" }
            2 -> quotes.filter { it.language == "my" }
            3 -> quotes.filter { it.isCustom }
            else -> quotes
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 20.dp)
            .padding(top = 12.dp)
    ) {
        ScreenHeader(
            title = stringResource(R.string.motivation_title),
            subtitle = "${quotes.size} messages saved",
            onBack = onBack,
            trailing = {
                LiquidGlassIconButton(
                    onClick = { showAddDialog = true },
                    filled = true
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = stringResource(R.string.add_quote),
                        tint = tokens.accent
                    )
                }
            }
        )

        SegmentedControl(
            options = listOf(
                stringResource(R.string.filter_all),
                stringResource(R.string.filter_english),
                stringResource(R.string.filter_myanmar),
                stringResource(R.string.filter_personal)
            ),
            selectedIndex = filterIndex,
            onSelect = { filterIndex = it }
        )

        Spacer(modifier = Modifier.height(14.dp))

        LazyColumn(
            contentPadding = PaddingValues(bottom = 100.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(filtered, key = { it.id }) { quote ->
                val favScale by animateFloatAsState(
                    targetValue = if (quote.isFavorite) 1.15f else 1f,
                    animationSpec = RiseUpMotion.GentleBounce,
                    label = "fav_scale"
                )
                val favTint by animateColorAsState(
                    targetValue = if (quote.isFavorite) tokens.accent else tokens.secondaryText,
                    animationSpec = RiseUpMotion.SoftColor,
                    label = "fav_tint"
                )
                GlassCard(
                    modifier = Modifier.animateItem(
                        fadeInSpec = tween(220),
                        placementSpec = RiseUpMotion.PageOffset,
                        fadeOutSpec = tween(160)
                    ),
                    accentHighlight = quote.isFavorite
                ) {
                    Text(
                        text = quote.text,
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "${quote.author} · ${quote.language.uppercase()}",
                            style = MaterialTheme.typography.bodySmall,
                            color = tokens.secondaryText
                        )
                        Row {
                            LiquidGlassIconButton(
                                onClick = { onToggleFavorite(quote) },
                                size = 36.dp
                            ) {
                                Icon(
                                    imageVector = if (quote.isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                                    contentDescription = "Favorite",
                                    tint = favTint,
                                    modifier = Modifier.graphicsLayer {
                                        scaleX = favScale
                                        scaleY = favScale
                                    }
                                )
                            }
                            if (quote.isCustom) {
                                LiquidGlassIconButton(
                                    onClick = { onDeleteQuote(quote) },
                                    size = 36.dp
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.DeleteOutline,
                                        contentDescription = stringResource(R.string.delete_alarm),
                                        tint = tokens.secondaryText
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddDialog) {
        var text by remember { mutableStateOf("") }
        var author by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showAddDialog = false },
            shape = RoundedCornerShape(28.dp),
            containerColor = if (tokens.isDark) Color(0xF0121621) else Color.White,
            title = { Text(stringResource(R.string.add_quote)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = text,
                        onValueChange = { text = it },
                        label = { Text(stringResource(R.string.quote_text_hint)) },
                        shape = RoundedCornerShape(14.dp)
                    )
                    OutlinedTextField(
                        value = author,
                        onValueChange = { author = it },
                        label = { Text(stringResource(R.string.author_hint)) },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp)
                    )
                }
            },
            confirmButton = {
                LiquidGlassButton(
                    onClick = {
                        if (text.isNotBlank()) {
                            onAddQuote(text, author)
                            showAddDialog = false
                        }
                    },
                    isPrimary = true,
                    shape = RoundedCornerShape(18.dp),
                    contentPadding = PaddingValues(horizontal = 18.dp, vertical = 10.dp)
                ) {
                    Text(stringResource(R.string.save), color = Color.White)
                }
            },
            dismissButton = {
                TextButton(onClick = { showAddDialog = false }) {
                    Text(stringResource(R.string.cancel))
                }
            }
        )
    }
}
