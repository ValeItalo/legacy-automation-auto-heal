package com.autoheal.legado.service;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class LayoutStateServiceTest {

    @Test
    void shouldToggleBrokenState() {
        LayoutStateService state = new LayoutStateService();

        assertThat(state.isBroken()).isFalse();

        state.quebrar();
        assertThat(state.isBroken()).isTrue();

        state.restaurar();
        assertThat(state.isBroken()).isFalse();
    }
}
