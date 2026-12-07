package br.com.malhou.ui

import br.com.malhou.ui.components.mockupResourceName
import kotlin.test.Test
import kotlin.test.assertEquals

class MockupNameTest {
    @Test
    fun machineIdBecomesValidResourceName() {
        assertEquals("machine_leg_press45_pl", mockupResourceName("machine", "LEG-PRESS45-PL"))
    }

    @Test
    fun exerciseIdKeepsUnderscores() {
        assertEquals("exercise_supino_maquina_sentado", mockupResourceName("exercise", "supino_maquina_sentado"))
    }
}
