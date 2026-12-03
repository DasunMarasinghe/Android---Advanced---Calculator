package com.dasun.calculator

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private enum class KeyKind { Number, Operator, Function, Equals, Sci }

@Composable
fun CalculatorScreen(
    state: CalcState,
    onAction: (CalcAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    val haptic = LocalHapticFeedback.current

    val wrappedOnAction: (CalcAction) -> Unit = { action ->
        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        onAction(action)
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(12.dp),
    ) {
        // ---- Mode Selector Top Bar ----
        ModeSelectorBar(
            selectedMode = state.appMode,
            onSelectMode = { wrappedOnAction(CalcAction.SwitchMode(it)) }
        )

        Spacer(Modifier.height(8.dp))

        when (state.appMode) {
            AppMode.STANDARD -> StandardCalculatorView(state = state, onAction = wrappedOnAction)
            AppMode.SCIENTIFIC -> ScientificCalculatorView(state = state, onAction = wrappedOnAction)
            AppMode.BASE_CONVERTER -> BaseConverterView(state = state, onAction = wrappedOnAction)
            AppMode.DATA_STORAGE -> DataStorageView(state = state, onAction = wrappedOnAction)
        }
    }
}

@Composable
private fun ModeSelectorBar(
    selectedMode: AppMode,
    onSelectMode: (AppMode) -> Unit
) {
    LazyRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        items(AppMode.entries) { mode ->
            FilterChip(
                selected = (mode == selectedMode),
                onClick = { onSelectMode(mode) },
                label = { Text(mode.title, fontSize = 13.sp) }
            )
        }
    }
}

// =========================================================================================
// STANDARD CALCULATOR VIEW & HISTORY
// =========================================================================================

@Composable
private fun ColumnScope.StandardCalculatorView(
    state: CalcState,
    onAction: (CalcAction) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .weight(1f),
        verticalArrangement = Arrangement.Bottom,
        horizontalAlignment = Alignment.End,
    ) {
        // Display History Preview if available
        if (state.history.isNotEmpty()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    "History (${state.history.size})",
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    "Clear",
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.clickable { onAction(CalcAction.ClearHistory) }
                )
            }
            Spacer(Modifier.height(4.dp))
        }

        Text(
            text = state.expression,
            fontSize = 32.sp,
            lineHeight = 38.sp,
            textAlign = TextAlign.End,
            maxLines = 3,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(Modifier.height(8.dp))
        Text(
            text = state.result,
            fontSize = resultFontSize(state.result),
            textAlign = TextAlign.End,
            maxLines = 1,
            color = if (state.isError) MaterialTheme.colorScheme.error
            else MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.fillMaxWidth(),
        )
    }

    Spacer(Modifier.height(12.dp))

    // Keypad
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .weight(1.6f),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        KeyRow {
            Key("C", KeyKind.Function, weight = 2f, description = "Clear") { onAction(CalcAction.Clear) }
            Key("⌫", KeyKind.Function, description = "Delete") { onAction(CalcAction.Delete) }
            Key("÷", KeyKind.Operator, description = "Divide") { onAction(CalcAction.Operator('÷')) }
        }
        KeyRow {
            DigitKey(7, onAction); DigitKey(8, onAction); DigitKey(9, onAction)
            Key("×", KeyKind.Operator, description = "Multiply") { onAction(CalcAction.Operator('×')) }
        }
        KeyRow {
            DigitKey(4, onAction); DigitKey(5, onAction); DigitKey(6, onAction)
            Key("−", KeyKind.Operator, description = "Minus") { onAction(CalcAction.Operator('−')) }
        }
        KeyRow {
            DigitKey(1, onAction); DigitKey(2, onAction); DigitKey(3, onAction)
            Key("+", KeyKind.Operator, description = "Plus") { onAction(CalcAction.Operator('+')) }
        }
        KeyRow {
            Key("0", KeyKind.Number, weight = 2f) { onAction(CalcAction.Digit(0)) }
            Key(".", KeyKind.Number, description = "Decimal point") { onAction(CalcAction.Decimal) }
            Key("=", KeyKind.Equals, description = "Equals") { onAction(CalcAction.Equals) }
        }
    }
}

// =========================================================================================
// SCIENTIFIC CALCULATOR VIEW
// =========================================================================================

@Composable
private fun ColumnScope.ScientificCalculatorView(
    state: CalcState,
    onAction: (CalcAction) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .weight(1f),
        verticalArrangement = Arrangement.Bottom,
        horizontalAlignment = Alignment.End,
    ) {
        Text(
            text = state.expression,
            fontSize = 28.sp,
            lineHeight = 34.sp,
            textAlign = TextAlign.End,
            maxLines = 3,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = state.result,
            fontSize = resultFontSize(state.result),
            textAlign = TextAlign.End,
            maxLines = 1,
            color = if (state.isError) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.fillMaxWidth(),
        )
    }

    Spacer(Modifier.height(10.dp))

    // Scientific Keypad
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .weight(2f),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        // Sci Row 1: sin, cos, tan, log, ln
        KeyRow {
            Key("sin", KeyKind.Sci) { onAction(CalcAction.TextSymbol("sin(")) }
            Key("cos", KeyKind.Sci) { onAction(CalcAction.TextSymbol("cos(")) }
            Key("tan", KeyKind.Sci) { onAction(CalcAction.TextSymbol("tan(")) }
            Key("log", KeyKind.Sci) { onAction(CalcAction.TextSymbol("log(")) }
            Key("ln", KeyKind.Sci) { onAction(CalcAction.TextSymbol("ln(")) }
        }
        // Sci Row 2: √, ^, (, ), %
        KeyRow {
            Key("√", KeyKind.Sci) { onAction(CalcAction.TextSymbol("√(")) }
            Key("^", KeyKind.Sci) { onAction(CalcAction.TextSymbol("^")) }
            Key("(", KeyKind.Sci) { onAction(CalcAction.TextSymbol("(")) }
            Key(")", KeyKind.Sci) { onAction(CalcAction.TextSymbol(")")) }
            Key("%", KeyKind.Sci) { onAction(CalcAction.TextSymbol("%")) }
        }
        // Standard Row 1
        KeyRow {
            Key("C", KeyKind.Function, weight = 2f) { onAction(CalcAction.Clear) }
            Key("⌫", KeyKind.Function) { onAction(CalcAction.Delete) }
            Key("÷", KeyKind.Operator) { onAction(CalcAction.Operator('÷')) }
            Key("π", KeyKind.Sci) { onAction(CalcAction.TextSymbol("π")) }
        }
        // Standard Row 2
        KeyRow {
            DigitKey(7, onAction); DigitKey(8, onAction); DigitKey(9, onAction)
            Key("×", KeyKind.Operator) { onAction(CalcAction.Operator('×')) }
        }
        // Standard Row 3
        KeyRow {
            DigitKey(4, onAction); DigitKey(5, onAction); DigitKey(6, onAction)
            Key("−", KeyKind.Operator) { onAction(CalcAction.Operator('−')) }
        }
        // Standard Row 4
        KeyRow {
            DigitKey(1, onAction); DigitKey(2, onAction); DigitKey(3, onAction)
            Key("+", KeyKind.Operator) { onAction(CalcAction.Operator('+')) }
        }
        // Standard Row 5
        KeyRow {
            Key("0", KeyKind.Number, weight = 2f) { onAction(CalcAction.Digit(0)) }
            Key(".", KeyKind.Number) { onAction(CalcAction.Decimal) }
            Key("=", KeyKind.Equals) { onAction(CalcAction.Equals) }
        }
    }
}

// =========================================================================================
// ICT BASE CONVERTER VIEW (BIN / OCT / DEC / HEX)
// =========================================================================================

@Composable
private fun ColumnScope.BaseConverterView(
    state: CalcState,
    onAction: (CalcAction) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .weight(1f)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text("ICT Number Base Converter", fontWeight = FontWeight.Bold, fontSize = 16.sp)

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            BaseSystem.entries.forEach { base ->
                FilterChip(
                    selected = (base == state.selectedBase),
                    onClick = { onAction(CalcAction.SelectBase(base)) },
                    label = { Text(base.name, fontSize = 12.sp) }
                )
            }
        }

        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                BaseResultRow("DEC (Base 10):", state.baseResult.dec, isSelected = state.selectedBase == BaseSystem.DEC)
                BaseResultRow("BIN (Base 2):", state.baseResult.bin, isSelected = state.selectedBase == BaseSystem.BIN)
                BaseResultRow("OCT (Base 8):", state.baseResult.oct, isSelected = state.selectedBase == BaseSystem.OCT)
                BaseResultRow("HEX (Base 16):", state.baseResult.hex, isSelected = state.selectedBase == BaseSystem.HEX)
                if (state.baseResult.isError) {
                    Text(state.baseResult.errorMessage, color = MaterialTheme.colorScheme.error, fontSize = 12.sp)
                }
            }
        }
    }

    Spacer(Modifier.height(8.dp))

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .weight(1.4f),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf('A', 'B', 'C', 'D', 'E', 'F').forEach { char ->
                val enabled = IctLogic.isValidDigitForBase(char, state.selectedBase)
                Button(
                    onClick = { onAction(CalcAction.BaseDigit(char)) },
                    enabled = enabled,
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(0.dp),
                    modifier = Modifier.weight(1f).fillMaxHeight(0.35f)
                ) {
                    Text(char.toString(), fontSize = 18.sp)
                }
            }
        }

        KeyRow {
            Key("C", KeyKind.Function, weight = 2f) { onAction(CalcAction.BaseClear) }
            Key("⌫", KeyKind.Function, weight = 2f) { onAction(CalcAction.BaseDelete) }
        }

        KeyRow {
            BaseDigitButton('7', state.selectedBase, onAction)
            BaseDigitButton('8', state.selectedBase, onAction)
            BaseDigitButton('9', state.selectedBase, onAction)
        }
        KeyRow {
            BaseDigitButton('4', state.selectedBase, onAction)
            BaseDigitButton('5', state.selectedBase, onAction)
            BaseDigitButton('6', state.selectedBase, onAction)
        }
        KeyRow {
            BaseDigitButton('1', state.selectedBase, onAction)
            BaseDigitButton('2', state.selectedBase, onAction)
            BaseDigitButton('3', state.selectedBase, onAction)
        }
        KeyRow {
            BaseDigitButton('0', state.selectedBase, onAction, weight = 3f)
        }
    }
}

@Composable
private fun BaseResultRow(label: String, value: String, isSelected: Boolean) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(
                if (isSelected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)
                else MaterialTheme.colorScheme.surfaceVariant,
                shape = RoundedCornerShape(4.dp)
            )
            .padding(vertical = 4.dp, horizontal = 6.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal, fontSize = 13.sp)
        Text(
            text = value,
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.Bold,
            fontSize = 14.sp,
            color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
        )
    }
}

@Composable
private fun RowScope.BaseDigitButton(
    digit: Char,
    selectedBase: BaseSystem,
    onAction: (CalcAction) -> Unit,
    weight: Float = 1f
) {
    val enabled = IctLogic.isValidDigitForBase(digit, selectedBase)
    Button(
        onClick = { onAction(CalcAction.BaseDigit(digit)) },
        enabled = enabled,
        shape = RoundedCornerShape(20.dp),
        colors = ButtonDefaults.filledTonalButtonColors(),
        contentPadding = PaddingValues(0.dp),
        modifier = Modifier.weight(weight).fillMaxHeight()
    ) {
        Text(digit.toString(), fontSize = 22.sp)
    }
}

// =========================================================================================
// ICT DATA STORAGE CONVERTER VIEW
// =========================================================================================

@Composable
private fun ColumnScope.DataStorageView(
    state: CalcState,
    onAction: (CalcAction) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .weight(1f)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text("ICT Storage Unit Converter", fontWeight = FontWeight.Bold, fontSize = 16.sp)

        LazyRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            items(StorageUnit.entries) { unit ->
                FilterChip(
                    selected = (unit == state.selectedStorageUnit),
                    onClick = { onAction(CalcAction.SelectStorageUnit(unit)) },
                    label = { Text(unit.symbol, fontSize = 12.sp) }
                )
            }
        }

        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                StorageResultRow("Bits (b)", state.storageResult.bit)
                StorageResultRow("Bytes (B)", state.storageResult.byte)
                StorageResultRow("Kibibytes (KiB - 1024 B)", state.storageResult.kib)
                StorageResultRow("Kilobytes (KB - 1000 B)", state.storageResult.kb)
                StorageResultRow("Mebibytes (MiB - 1024 KiB)", state.storageResult.mib)
                StorageResultRow("Megabytes (MB - 1000 KB)", state.storageResult.mb)
                StorageResultRow("Gibibytes (GiB - 1024 MiB)", state.storageResult.gib)
                StorageResultRow("Gigabytes (GB - 1000 MB)", state.storageResult.gb)
            }
        }
    }

    Spacer(Modifier.height(8.dp))

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .weight(1.3f),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        KeyRow {
            Key("C", KeyKind.Function, weight = 2f) { onAction(CalcAction.StorageClear) }
            Key("⌫", KeyKind.Function, weight = 2f) { onAction(CalcAction.StorageDelete) }
        }
        KeyRow {
            StorageDigitKey(7, onAction); StorageDigitKey(8, onAction); StorageDigitKey(9, onAction)
        }
        KeyRow {
            StorageDigitKey(4, onAction); StorageDigitKey(5, onAction); StorageDigitKey(6, onAction)
        }
        KeyRow {
            StorageDigitKey(1, onAction); StorageDigitKey(2, onAction); StorageDigitKey(3, onAction)
        }
        KeyRow {
            StorageDigitKey(0, onAction, weight = 2f)
            Key(".", KeyKind.Number) { onAction(CalcAction.StorageDecimal) }
        }
    }
}

@Composable
private fun StorageResultRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold, fontSize = 13.sp)
    }
}

@Composable
private fun RowScope.StorageDigitKey(digit: Int, onAction: (CalcAction) -> Unit, weight: Float = 1f) {
    Key(digit.toString(), KeyKind.Number, weight = weight) { onAction(CalcAction.StorageDigit(digit)) }
}

// =========================================================================================
// HELPERS & PREVIEW
// =========================================================================================

private fun resultFontSize(text: String) = when {
    text.length <= 9 -> 64.sp
    text.length <= 13 -> 48.sp
    else -> 36.sp
}

@Composable
private fun ColumnScope.KeyRow(content: @Composable RowScope.() -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .weight(1f),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        content = content,
    )
}

@Composable
private fun RowScope.DigitKey(digit: Int, onAction: (CalcAction) -> Unit) {
    Key(digit.toString(), KeyKind.Number) { onAction(CalcAction.Digit(digit)) }
}

@Composable
private fun RowScope.Key(
    label: String,
    kind: KeyKind,
    weight: Float = 1f,
    description: String? = null,
    onClick: () -> Unit,
) {
    val colors = when (kind) {
        KeyKind.Number -> ButtonDefaults.filledTonalButtonColors()
        KeyKind.Operator -> ButtonDefaults.buttonColors(
            containerColor = MaterialTheme.colorScheme.secondaryContainer,
            contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
        )
        KeyKind.Function -> ButtonDefaults.buttonColors(
            containerColor = MaterialTheme.colorScheme.tertiaryContainer,
            contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
        )
        KeyKind.Sci -> ButtonDefaults.buttonColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant,
            contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        KeyKind.Equals -> ButtonDefaults.buttonColors()
    }
    Button(
        onClick = onClick,
        shape = RoundedCornerShape(20.dp),
        colors = colors,
        contentPadding = PaddingValues(0.dp),
        modifier = Modifier
            .weight(weight)
            .fillMaxHeight()
            .then(
                if (description != null) Modifier.semantics { contentDescription = description }
                else Modifier
            ),
    ) {
        Text(label, fontSize = 20.sp)
    }
}

@Preview(showBackground = true, widthDp = 360, heightDp = 720)
@Composable
private fun CalculatorPreview() {
    MaterialTheme {
        CalculatorScreen(
            state = CalcState(expression = "12×3+4", result = "40"),
            onAction = {},
        )
    }
}
