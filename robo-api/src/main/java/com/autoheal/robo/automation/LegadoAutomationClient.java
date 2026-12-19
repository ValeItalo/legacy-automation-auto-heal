package com.autoheal.robo.automation;

import java.util.List;

public interface LegadoAutomationClient {

    RunExecutionResult executeRegistrationAndExtract(Long runId, List<EquipmentItem> equipments);
}
