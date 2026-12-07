package dev.dettmer.deltip.ui

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.SwapVert
import androidx.compose.material3.Card
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import dev.dettmer.deltip.logic.PriceFormatter
import dev.dettmer.deltip.model.AppMode
import dev.dettmer.deltip.model.PercentDirection
import dev.dettmer.deltip.model.VatDirection
import dev.dettmer.deltip.state.AppViewModel
import deltip.composeapp.generated.resources.Res
import deltip.composeapp.generated.resources.card_final_price
import deltip.composeapp.generated.resources.card_gross
import deltip.composeapp.generated.resources.card_net
import deltip.composeapp.generated.resources.card_original_price
import deltip.composeapp.generated.resources.label_copied
import deltip.composeapp.generated.resources.label_direction_discount
import deltip.composeapp.generated.resources.label_direction_markup
import deltip.composeapp.generated.resources.label_discount
import deltip.composeapp.generated.resources.label_markup
import deltip.composeapp.generated.resources.label_gross
import deltip.composeapp.generated.resources.label_net
import deltip.composeapp.generated.resources.label_price
import deltip.composeapp.generated.resources.label_swap_direction
import deltip.composeapp.generated.resources.label_vat
import org.jetbrains.compose.resources.stringResource
import kotlinx.coroutines.delay

@Composable
fun SinglePriceScreen(viewModel: AppViewModel) {
    val input by viewModel.singlePriceInput.collectAsState()
    val result by viewModel.singleResult.collectAsState()
    val vatResult by viewModel.vatResult.collectAsState()
    val settings by viewModel.appSettings.collectAsState()

    val focusRequester = remember { FocusRequester() }
    LaunchedEffect(Unit) { focusRequester.requestFocus() }

    // ----- Clear-on-Click when field is already focused -----
    val interactionSource = remember { MutableInteractionSource() }
    var isFocused by remember { mutableStateOf(false) }
    var wasFocusedBeforePress by remember { mutableStateOf(false) }

    LaunchedEffect(interactionSource) {
        interactionSource.interactions.collect { interaction ->
            when (interaction) {
                is PressInteraction.Press -> {
                    wasFocusedBeforePress = isFocused
                }
                is PressInteraction.Release -> {
                    if (wasFocusedBeforePress && input.isNotEmpty()) {
                        viewModel.clearInput()
                    }
                }
                else -> Unit
            }
        }
    }

    var showCopiedHint by remember { mutableStateOf(false) }
    val activeResult: Any? = if (settings.mode == AppMode.RABATT) result else vatResult
    LaunchedEffect(activeResult) {
        if (activeResult != null) {
            delay(350)
            showCopiedHint = true
            delay(1500)
            showCopiedHint = false
        } else {
            showCopiedHint = false
        }
    }

    Column {
        when (settings.mode) {
            AppMode.RABATT -> {
                // Richtung: Rabatt abziehen oder Aufschlag draufrechnen (Prozentwert steht in der SettingsBar)
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    SegmentedButton(
                        shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
                        selected = settings.percentDirection == PercentDirection.DOWN,
                        onClick = { viewModel.updatePercentDirection(PercentDirection.DOWN) },
                    ) { Text(stringResource(Res.string.label_direction_discount)) }
                    SegmentedButton(
                        shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
                        selected = settings.percentDirection == PercentDirection.UP,
                        onClick = { viewModel.updatePercentDirection(PercentDirection.UP) },
                    ) { Text(stringResource(Res.string.label_direction_markup)) }
                }

                Spacer(Modifier.height(4.dp))

                OutlinedTextField(
                    value = input,
                    onValueChange = viewModel::updateSinglePrice,
                    label = { Text(stringResource(Res.string.label_price)) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    interactionSource = interactionSource,
                    modifier = Modifier
                        .fillMaxWidth()
                        .focusRequester(focusRequester)
                        .onFocusChanged { isFocused = it.isFocused },
                )

                Spacer(Modifier.height(16.dp))

                if (result != null) {
                    Card(Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(16.dp)) {
                            val percentText = if (settings.discountPercent == settings.discountPercent.toLong().toDouble())
                                settings.discountPercent.toLong().toString()
                            else
                                settings.discountPercent.toString()
                            Text(stringResource(Res.string.card_original_price, PriceFormatter.format(result!!.original, settings.currencySymbol)))
                            val amountLabel = if (settings.percentDirection == PercentDirection.UP) Res.string.label_markup else Res.string.label_discount
                            Text(stringResource(amountLabel, percentText, PriceFormatter.format(result!!.discount, settings.currencySymbol)))
                            Text(
                                stringResource(Res.string.card_final_price, PriceFormatter.format(result!!.finalPrice, settings.currencySymbol)),
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    }

                    if (showCopiedHint) {
                        Spacer(Modifier.height(4.dp))
                        Text(stringResource(Res.string.label_copied), style = MaterialTheme.typography.bodySmall)
                    }
                }
            }

            AppMode.MWST -> {
                // Compact control row: 19%/7% segmented selector + swap direction button
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    SingleChoiceSegmentedButtonRow(modifier = Modifier.weight(1f)) {
                        SegmentedButton(
                            shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
                            selected = settings.vatPercent == 19.0,
                            onClick = { viewModel.updateVatPercent(19.0) },
                        ) { Text("19 %") }
                        SegmentedButton(
                            shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
                            selected = settings.vatPercent == 7.0,
                            onClick = { viewModel.updateVatPercent(7.0) },
                        ) { Text("7 %") }
                    }
                    IconButton(onClick = viewModel::toggleVatDirection) {
                        Icon(Icons.Default.SwapVert, contentDescription = stringResource(Res.string.label_swap_direction))
                    }
                }

                Spacer(Modifier.height(4.dp))

                val inputLabel = when (settings.vatDirection) {
                    VatDirection.GROSS_TO_NET -> stringResource(Res.string.label_gross)
                    VatDirection.NET_TO_GROSS -> stringResource(Res.string.label_net)
                }

                OutlinedTextField(
                    value = input,
                    onValueChange = viewModel::updateSinglePrice,
                    label = { Text(inputLabel) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    interactionSource = interactionSource,
                    modifier = Modifier
                        .fillMaxWidth()
                        .focusRequester(focusRequester)
                        .onFocusChanged { isFocused = it.isFocused },
                )

                Spacer(Modifier.height(16.dp))

                if (vatResult != null) {
                    Card(Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(16.dp)) {
                            val percentText = if (settings.vatPercent == settings.vatPercent.toLong().toDouble())
                                settings.vatPercent.toLong().toString()
                            else
                                settings.vatPercent.toString()
                            val grossIsCopyTarget = settings.vatDirection == VatDirection.NET_TO_GROSS
                            Text(
                                stringResource(Res.string.card_gross, PriceFormatter.format(vatResult!!.gross, settings.currencySymbol)),
                                fontWeight = if (grossIsCopyTarget) FontWeight.Bold else FontWeight.Normal,
                            )
                            Text(stringResource(Res.string.label_vat, percentText, PriceFormatter.format(vatResult!!.vatAmount, settings.currencySymbol)))
                            Text(
                                stringResource(Res.string.card_net, PriceFormatter.format(vatResult!!.net, settings.currencySymbol)),
                                fontWeight = if (!grossIsCopyTarget) FontWeight.Bold else FontWeight.Normal,
                            )
                        }
                    }

                    if (showCopiedHint) {
                        Spacer(Modifier.height(4.dp))
                        Text(stringResource(Res.string.label_copied), style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }
    }
}
