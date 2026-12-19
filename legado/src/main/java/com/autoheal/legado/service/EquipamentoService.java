package com.autoheal.legado.service;

import com.autoheal.legado.model.Equipamento;
import com.autoheal.legado.model.EquipamentoStatus;
import com.autoheal.legado.repository.EquipamentoRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.regex.Pattern;

@Service
public class EquipamentoService {

    public static final int PAGE_SIZE = 10;

    private static final Pattern IPV4_PATTERN = Pattern.compile(
            "^((25[0-5]|2[0-4]\\d|1\\d\\d|[1-9]?\\d)\\.){3}(25[0-5]|2[0-4]\\d|1\\d\\d|[1-9]?\\d)$"
    );

    private final EquipamentoRepository repository;

    public EquipamentoService(EquipamentoRepository repository) {
        this.repository = repository;
    }

    @Transactional
    public Equipamento cadastrar(String hostname, String ip, String modelo, String localizacao, EquipamentoStatus status) {
        String cleanHostname = requireNonBlank(hostname, "Hostname é obrigatório.");
        String cleanIp = requireNonBlank(ip, "Endereço IP é obrigatório.");
        String cleanModelo = requireNonBlank(modelo, "Modelo é obrigatório.");
        String cleanLocalizacao = requireNonBlank(localizacao, "Localização é obrigatória.");
        EquipamentoStatus resolvedStatus = status != null ? status : EquipamentoStatus.ATIVO;

        if (!IPV4_PATTERN.matcher(cleanIp).matches()) {
            throw new IllegalArgumentException("Endereço IP inválido: " + cleanIp);
        }

        if (repository.existsByHostnameIgnoreCase(cleanHostname)) {
            throw new IllegalArgumentException("Já existe um equipamento com o hostname informado: " + cleanHostname);
        }

        Equipamento equipamento = new Equipamento(cleanHostname, cleanIp, cleanModelo, cleanLocalizacao, resolvedStatus);
        return repository.save(equipamento);
    }

    @Transactional(readOnly = true)
    public Page<Equipamento> listarPaginado(int page) {
        int safePage = Math.max(page, 0);
        return repository.findAllByOrderByIdDesc(PageRequest.of(safePage, PAGE_SIZE));
    }

    private String requireNonBlank(String value, String message) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(message);
        }
        return value.trim();
    }
}
