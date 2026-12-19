package co.cordillera.transferencias;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import co.cordillera.transferencias.dominio.Gmf;

class PruebasGmf {

    // #4.3 GMF 4 por mil
    @Test
    @DisplayName("850.000 pesos pagan 3.400 de GMF")
    void gmfDeOchoCientosMil() {
        assertThat(Gmf.calcular(850_000L, false)).isEqualTo(3_400L);
    }

    // #4.3 GMF sobre el monto
    @Test
    @DisplayName("1.000.000 de monto pagan 4.000 de GMF")
    void gmfDeUnMillon() {
        assertThat(Gmf.calcular(1_000_000L, false)).isEqualTo(4_000L);
    }

    @Test
    @DisplayName("Las mitades suben al redondear")
    void redondeoConMitadesSuben() {
        assertThat(Gmf.calcular(1_375L, false)).isEqualTo(6L);
        assertThat(Gmf.calcular(12_500L, false)).isEqualTo(50L);
        assertThat(Gmf.calcular(13_750L, false)).isEqualTo(55L);
    }

    // #4.3 cuenta exenta GMF
    @Test
    @DisplayName("Las cuentas exentas no pagan GMF")
    void cuentaExentaNoPagaGmf() {
        assertThat(Gmf.calcular(850_000L, true)).isZero();
    }

    @Test
    @DisplayName("El GMF nunca supera el 0,4 % del monto")
    void gmfProporcional() {
        assertThat(Gmf.calcular(3_000_000L, false)).isEqualTo(12_000L);
        assertThat(Gmf.calcular(1_000L, false)).isEqualTo(4L);
    }
}
