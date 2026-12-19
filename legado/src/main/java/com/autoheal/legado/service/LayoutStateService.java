package com.autoheal.legado.service;

import org.springframework.stereotype.Service;

import java.util.concurrent.atomic.AtomicBoolean;

@Service
public class LayoutStateService {

    private final AtomicBoolean broken = new AtomicBoolean(false);

    public boolean isBroken() {
        return broken.get();
    }

    public void quebrar() {
        broken.set(true);
    }

    public void restaurar() {
        broken.set(false);
    }
}
