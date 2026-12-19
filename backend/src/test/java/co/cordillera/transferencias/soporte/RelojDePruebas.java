package co.cordillera.transferencias.soporte;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.concurrent.atomic.AtomicReference;

public class RelojDePruebas extends Clock {

    private final AtomicReference<Instant> instante;
    // #6 servidor en UTC
    private final ZoneId zona = ZoneOffset.UTC;

    public RelojDePruebas() {
        this(Instant.now());
    }

    public RelojDePruebas(Instant instante) {
        this.instante = new AtomicReference<>(instante);
    }

    public void fijar(Instant nuevo) {
        this.instante.set(nuevo);
    }

    @Override
    public ZoneId getZone() {
        return zona;
    }

    @Override
    public Clock withZone(ZoneId zona) {
        return this;
    }

    @Override
    public Instant instant() {
        return instante.get();
    }
}
