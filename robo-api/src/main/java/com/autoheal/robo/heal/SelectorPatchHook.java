package com.autoheal.robo.heal;

import java.util.Optional;

public interface SelectorPatchHook {

    Optional<PatchResult> applyPatch(
            String selectorKey,
            String oldSelector,
            String newSelector,
            String provider,
            double confidence,
            String reasoning
    );
}
