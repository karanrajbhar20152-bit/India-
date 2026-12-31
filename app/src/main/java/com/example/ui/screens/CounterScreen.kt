package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.MonetizationOn
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.domain.CurrencyCalculator
import com.example.model.Denomination
import com.example.ui.CounterFilter
import com.example.ui.CounterUiState
import com.example.ui.components.DenominationRowCard
import com.example.ui.components.GrandTotalCard
import com.example.ui.components.QuickActionBar
import com.example.ui.components.SectionHeader
import com.example.ui.theme.AshokaNavyDeep
import com.example.ui.theme.IndiaGreen
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SaffronDeep
import com.example.ui.theme.SpaceGrotesk

@Composable
fun CounterScreen(
    uiState: CounterUiState,
    onSelectFilter: (CounterFilter) -> Unit,
    onQuantityTextChanged: (Denomination, String) -> Unit,
    onIncrement: (Denomination) -> Unit,
    onDecrement: (Denomination) -> Unit,
    onResetDenomination: (Denomination) -> Unit,
    onSaveClick: () -> Unit,
    onShareClick: () -> Unit,
    onPdfClick: () -> Unit,
    onClearAllClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val listState = rememberLazyListState()
    val showStickyTotal by remember {
        derivedStateOf { listState.firstVisibleItemIndex > 0 }
    }

    val showCoins = uiState.selectedFilter == CounterFilter.ALL || uiState.selectedFilter == CounterFilter.COINS
    val showNotes = uiState.selectedFilter == CounterFilter.ALL || uiState.selectedFilter == CounterFilter.NOTES

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 720.dp)
                .testTag("counter_list"),
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = 12.dp,
                bottom = 84.dp
            ),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item(key = "grand_total_hero") {
                GrandTotalCard(summary = uiState.summary)
            }

            item(key = "quick_actions") {
                QuickActionBar(
                    enabled = !uiState.summary.isEmpty,
                    onSaveClick = onSaveClick,
                    onShareClick = onShareClick,
                    onPdfClick = onPdfClick,
                    onClearClick = onClearAllClick
                )
            }

            item(key = "filter_chips") {
                FilterChipStrip(
                    selectedFilter = uiState.selectedFilter,
                    onSelectFilter = onSelectFilter
                )
            }

            if (showCoins) {
                item(key = "coins_header") {
                    SectionHeader(
                        title = stringResource(R.string.section_coins),
                        accentColor = IndiaGreen,
                        subtotal = uiState.summary.coinsTotalAmount,
                        pieceCount = uiState.summary.coinsCount,
                        unitLabel = "coins"
                    )
                }

                itemsIndexed(
                    items = Denomination.COINS,
                    key = { _, denom -> denom.key }
                ) { index, denomination ->
                    val isLastItem = index == Denomination.COINS.lastIndex && !showNotes
                    DenominationRowCard(
                        denomination = denomination,
                        quantityText = uiState.quantityTexts[denomination] ?: "",
                        quantity = uiState.summary.quantityOf(denomination),
                        imeAction = if (isLastItem) ImeAction.Done else ImeAction.Next,
                        onQuantityTextChange = { onQuantityTextChanged(denomination, it) },
                        onIncrement = { onIncrement(denomination) },
                        onDecrement = { onDecrement(denomination) },
                        onReset = { onResetDenomination(denomination) }
                    )
                }
            }

            if (showNotes) {
                item(key = "notes_header") {
                    Spacer(modifier = Modifier.height(if (showCoins) 4.dp else 0.dp))
                    SectionHeader(
                        title = stringResource(R.string.section_notes),
                        accentColor = SaffronDeep,
                        subtotal = uiState.summary.notesTotalAmount,
                        pieceCount = uiState.summary.notesCount,
                        unitLabel = "notes"
                    )
                }

                itemsIndexed(
                    items = Denomination.NOTES,
                    key = { _, denom -> denom.key }
                ) { index, denomination ->
                    val isLastItem = index == Denomination.NOTES.lastIndex
                    DenominationRowCard(
                        denomination = denomination,
                        quantityText = uiState.quantityTexts[denomination] ?: "",
                        quantity = uiState.summary.quantityOf(denomination),
                        imeAction = if (isLastItem) ImeAction.Done else ImeAction.Next,
                        onQuantityTextChange = { onQuantityTextChanged(denomination, it) },
                        onIncrement = { onIncrement(denomination) },
                        onDecrement = { onDecrement(denomination) },
                        onReset = { onResetDenomination(denomination) }
                    )
                }
            }
        }

        // Compact floating mini total bar when scrolled past the main Grand Total card
        AnimatedVisibility(
            visible = showStickyTotal,
            enter = fadeIn() + slideInVertically { -it },
            exit = fadeOut() + slideOutVertically { -it },
            modifier = Modifier
                .align(Alignment.TopCenter)
                .widthIn(max = 720.dp)
                .padding(horizontal = 16.dp, vertical = 8.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(50),
                color = AshokaNavyDeep,
                shadowElevation = 6.dp,
                border = BorderStroke(1.dp, PureWhite.copy(alpha = 0.16f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.AccountBalanceWallet,
                            contentDescription = null,
                            tint = PureWhite.copy(alpha = 0.85f),
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "${CurrencyCalculator.formatIndianNumber(uiState.summary.totalPieces)} pcs",
                            style = MaterialTheme.typography.labelMedium.copy(
                                color = PureWhite.copy(alpha = 0.82f),
                                fontFeatureSettings = "tnum"
                            ),
                            maxLines = 1
                        )
                    }

                    Text(
                        text = CurrencyCalculator.formatInr(uiState.summary.grandTotalAmount),
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontFamily = SpaceGrotesk,
                            fontWeight = FontWeight.Bold,
                            color = PureWhite,
                            fontFeatureSettings = "tnum"
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
private fun FilterChipStrip(
    selectedFilter: CounterFilter,
    onSelectFilter: (CounterFilter) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 2.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        FilterChip(
            selected = selectedFilter == CounterFilter.ALL,
            onClick = { onSelectFilter(CounterFilter.ALL) },
            label = {
                Text(
                    text = stringResource(R.string.filter_all),
                    maxLines = 1
                )
            },
            leadingIcon = {
                Icon(
                    imageVector = Icons.Filled.Apps,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp)
                )
            },
            colors = FilterChipDefaults.filterChipColors(
                selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                selectedLabelColor = MaterialTheme.colorScheme.primary,
                selectedLeadingIconColor = MaterialTheme.colorScheme.primary
            ),
            modifier = Modifier.testTag("filter_all")
        )
        FilterChip(
            selected = selectedFilter == CounterFilter.COINS,
            onClick = { onSelectFilter(CounterFilter.COINS) },
            label = {
                Text(
                    text = "${stringResource(R.string.filter_coins)} (5)",
                    maxLines = 1
                )
            },
            leadingIcon = {
                Icon(
                    imageVector = Icons.Filled.MonetizationOn,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp)
                )
            },
            colors = FilterChipDefaults.filterChipColors(
                selectedContainerColor = IndiaGreen.copy(alpha = 0.14f),
                selectedLabelColor = IndiaGreen,
                selectedLeadingIconColor = IndiaGreen
            ),
            modifier = Modifier.testTag("filter_coins")
        )
        FilterChip(
            selected = selectedFilter == CounterFilter.NOTES,
            onClick = { onSelectFilter(CounterFilter.NOTES) },
            label = {
                Text(
                    text = "${stringResource(R.string.filter_notes)} (6)",
                    maxLines = 1
                )
            },
            leadingIcon = {
                Icon(
                    imageVector = Icons.Filled.Payments,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp)
                )
            },
            colors = FilterChipDefaults.filterChipColors(
                selectedContainerColor = SaffronDeep.copy(alpha = 0.14f),
                selectedLabelColor = SaffronDeep,
                selectedLeadingIconColor = SaffronDeep
            ),
            modifier = Modifier.testTag("filter_notes")
        )
    }
}
