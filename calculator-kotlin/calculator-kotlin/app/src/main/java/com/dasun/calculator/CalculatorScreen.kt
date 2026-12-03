package com.dasun.calculator

import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private enum class KeyKind { Number, Operator, Function, Equals }

@Composable
fun CalculatorScreen(
    state: CalcState,
    onAction: (CalcAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(16.dp),
    ) {
        // ---- Display ----
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            verticalArrangement = Arrangement.Bottom,
            horizontalAlignment = Alignment.End,
        ) {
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

        Spacer(Modifier.height(16.dp))

        // ---- Keypad ----
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1.6f),
            verticalArrangement = Arrangement.spacedBy(12.dp),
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
}

/** Shrinks long answers so they still fit on one line. */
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
        horizontalArrangement = Arrangement.spacedBy(12.dp),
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
        KeyKind.Equals -> ButtonDefaults.buttonColors() // primary colour
    }
    Button(
        onClick = onClick,
        shape = RoundedCornerShape(28.dp),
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
        Text(label, fontSize = 28.sp)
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
