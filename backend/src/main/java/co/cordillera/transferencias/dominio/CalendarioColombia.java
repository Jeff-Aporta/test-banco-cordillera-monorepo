// #4.3 tope diario
package co.cordillera.transferencias.dominio;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.time.ZoneOffset;

import org.springframework.stereotype.Component;

@Component
public class CalendarioColombia {

    // #6 UTC servidor, UTC-5 cliente
    public static final ZoneId ZONA = ZoneId.of("America/Bogota");

    private final Clock reloj;

    public CalendarioColombia(Clock reloj) {
        this.reloj = reloj;
    }

    public Instant ahora() {
        return reloj.instant();
    }

    // #4.1 pico quincena 2.700/min
    public LocalDate fechaColombia(Instant instante) {
        return LocalDate.ofInstant(instante, ZONA);
    }

    // #4.3 cupo diario disponible
    public LocalDateTime inicioDiaUtc(Instant instante) {
        LocalDate dia = fechaColombia(instante);
        Instant inicio = dia.atStartOfDay(ZONA).toInstant();
        return LocalDateTime.ofInstant(inicio, ZoneOffset.UTC);
    }

    public LocalDateTime finDiaUtc(Instant instante) {
        LocalDate dia = fechaColombia(instante).plusDays(1);
        Instant fin = dia.atStartOfDay(ZONA).toInstant();
        return LocalDateTime.ofInstant(fin, ZoneOffset.UTC);
    }

    // #4.2 fechaHora -05:00
    public String formatear(LocalDateTime utc) {
        return OffsetDateTime.ofInstant(utc.toInstant(ZoneOffset.UTC), ZONA).toString();
    }
}
