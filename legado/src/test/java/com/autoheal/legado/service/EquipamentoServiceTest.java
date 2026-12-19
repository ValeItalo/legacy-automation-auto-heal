package com.autoheal.legado.service;

import com.autoheal.legado.model.Equipamento;
import com.autoheal.legado.model.EquipamentoStatus;
import com.autoheal.legado.repository.EquipamentoRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class EquipamentoServiceTest {

    @Mock
    private EquipamentoRepository repository;

    private EquipamentoService service;

    @BeforeEach
    void setUp() {
        service = new EquipamentoService(repository);
    }

    @Test
    void shouldSaveValidEquipamento() {
        when(repository.existsByHostnameIgnoreCase("sw-core-01")).thenReturn(false);
        when(repository.save(any(Equipamento.class))).thenAnswer(inv -> {
            Equipamento e = inv.getArgument(0);
            e.setId(1L);
            return e;
        });

        Equipamento saved = service.cadastrar("sw-core-01", "10.0.0.1", "Cisco 9300", "DC-SP-01", EquipamentoStatus.ATIVO);

        assertThat(saved.getId()).isEqualTo(1L);
        assertThat(saved.getHostname()).isEqualTo("sw-core-01");
        assertThat(saved.getIp()).isEqualTo("10.0.0.1");
        verify(repository).save(any(Equipamento.class));
    }

    @Test
    void shouldRejectInvalidIpAddress() {
        assertThatThrownBy(() ->
                service.cadastrar("sw-core-02", "999.10.0.1", "Cisco 9300", "DC-SP-01", EquipamentoStatus.ATIVO))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("IP");
    }

    @Test
    void shouldRejectDuplicateHostname() {
        when(repository.existsByHostnameIgnoreCase("sw-core-01")).thenReturn(true);

        assertThatThrownBy(() ->
                service.cadastrar("sw-core-01", "10.0.0.2", "Cisco 9300", "DC-SP-01", EquipamentoStatus.ATIVO))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("hostname");
    }

    @Test
    void shouldListPaginatedWithTenPerPage() {
        Page<Equipamento> expected = new PageImpl<>(List.of(new Equipamento()));
        when(repository.findAllByOrderByIdDesc(PageRequest.of(0, 10))).thenReturn(expected);

        Page<Equipamento> result = service.listarPaginado(0);

        assertThat(result.getContent()).hasSize(1);
        verify(repository).findAllByOrderByIdDesc(PageRequest.of(0, 10));
    }
}
