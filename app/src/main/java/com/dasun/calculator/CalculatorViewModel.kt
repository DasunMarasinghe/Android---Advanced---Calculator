package com.dasun.calculator

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel

/** Holds the calculator state so it survives screen rotation. */
class CalculatorViewModel : ViewModel() {

    var state by mutableStateOf(CalcState())
        private set

    fun onAction(action: CalcAction) {
        state = CalculatorLogic.reduce(state, action)
    }
}
