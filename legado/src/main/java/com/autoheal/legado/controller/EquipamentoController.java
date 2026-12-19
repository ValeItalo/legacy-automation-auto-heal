package com.autoheal.legado.controller;

import com.autoheal.legado.model.Equipamento;
import com.autoheal.legado.model.EquipamentoStatus;
import com.autoheal.legado.service.EquipamentoService;
import com.autoheal.legado.service.LayoutStateService;
import org.springframework.data.domain.Page;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.Map;

@Controller
public class EquipamentoController {

    private final EquipamentoService equipamentoService;
    private final LayoutStateService layoutStateService;

    public EquipamentoController(EquipamentoService equipamentoService, LayoutStateService layoutStateService) {
        this.equipamentoService = equipamentoService;
        this.layoutStateService = layoutStateService;
    }

    @GetMapping("/")
    public String home() {
        return "redirect:/equipamentos";
    }

    @GetMapping("/equipamentos")
    public String listar(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(required = false) Boolean sucesso,
            Model model) {
        Page<Equipamento> equipamentos = equipamentoService.listarPaginado(page);
        model.addAttribute("equipamentos", equipamentos);
        model.addAttribute("broken", layoutStateService.isBroken());
        model.addAttribute("sucesso", Boolean.TRUE.equals(sucesso));
        return "equipamentos-lista";
    }

    @GetMapping("/equipamentos/novo")
    public String novoForm(Model model) {
        model.addAttribute("broken", layoutStateService.isBroken());
        model.addAttribute("statuses", EquipamentoStatus.values());
        return "equipamentos-novo";
    }

    @PostMapping("/equipamentos")
    public String salvar(@RequestParam Map<String, String> params, Model model) {
        String hostname = firstPresent(params, "hostname", "campo_host_02");
        String ip = firstPresent(params, "ip", "campo_ip_rede");
        String modelo = firstPresent(params, "modelo", "campo_modelo_eq");
        String localizacao = firstPresent(params, "localizacao", "campo_local_eq");
        String statusStr = firstPresent(params, "status", "campo_status_eq");

        try {
            EquipamentoStatus status = (statusStr == null || statusStr.isBlank())
                    ? EquipamentoStatus.ATIVO
                    : EquipamentoStatus.valueOf(statusStr.trim().toUpperCase());
            equipamentoService.cadastrar(hostname, ip, modelo, localizacao, status);
            return "redirect:/equipamentos?sucesso=true";
        } catch (IllegalArgumentException ex) {
            model.addAttribute("erro", ex.getMessage());
            model.addAttribute("broken", layoutStateService.isBroken());
            model.addAttribute("statuses", EquipamentoStatus.values());
            model.addAttribute("hostnameVal", hostname);
            model.addAttribute("ipVal", ip);
            model.addAttribute("modeloVal", modelo);
            model.addAttribute("localizacaoVal", localizacao);
            model.addAttribute("statusVal", statusStr);
            return "equipamentos-novo";
        }
    }

    private String firstPresent(Map<String, String> params, String primaryKey, String brokenKey) {
        String primary = params.get(primaryKey);
        if (primary != null && !primary.isBlank()) {
            return primary;
        }
        return params.get(brokenKey);
    }
}
