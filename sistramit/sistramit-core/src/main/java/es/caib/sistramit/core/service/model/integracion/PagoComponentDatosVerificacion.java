package es.caib.sistramit.core.service.model.integracion;

import es.caib.sistramit.core.api.model.flujo.Persona;

import java.io.Serializable;

/**
 * Datos que se puede pasar para verificar.
 *
 * @author Indra
 *
 */
@SuppressWarnings("serial")
public final class PagoComponentDatosVerificacion implements Serializable {

    /** Sujeto pasivo. */
    private Persona sujetoPasivo;

    /** Modelo pago. */
    private String modelo;

    /** Concepto pago. */
    private String concepto;

    /** Código tasa (opcional según pasarela pago). */
    private String tasaId;

    /** Importe (en cents). */
    private int importe;

    /** Multiplicador (cuando el pago implique multiplicar n veces el importe). */
    private int multiplicador = 1;

    /**
     * Obtiene el sujeto pasivo.
     *
     * @return sujeto pasivo
     */
    public Persona getSujetoPasivo() {
        return sujetoPasivo;
    }

    /**
     * Establece el sujeto pasivo.
     *
     * @param sujetoPasivo sujeto pasivo
     */
    public void setSujetoPasivo(Persona sujetoPasivo) {
        this.sujetoPasivo = sujetoPasivo;
    }

    /**
     * Obtiene el modelo de pago.
     *
     * @return modelo de pago
     */
    public String getModelo() {
        return modelo;
    }

    /**
     * Establece el modelo de pago.
     *
     * @param modelo modelo de pago
     */
    public void setModelo(String modelo) {
        this.modelo = modelo;
    }

    /**
     * Obtiene el concepto de pago.
     *
     * @return concepto de pago
     */
    public String getConcepto() {
        return concepto;
    }

    /**
     * Establece el concepto de pago.
     *
     * @param concepto concepto de pago
     */
    public void setConcepto(String concepto) {
        this.concepto = concepto;
    }

    /**
     * Obtiene el identificador de la tasa.
     *
     * @return identificador de la tasa
     */
    public String getTasaId() {
        return tasaId;
    }

    /**
     * Establece el identificador de la tasa.
     *
     * @param tasaId identificador de la tasa
     */
    public void setTasaId(String tasaId) {
        this.tasaId = tasaId;
    }

    /**
     * Obtiene el importe en céntimos.
     *
     * @return importe en céntimos
     */
    public int getImporte() {
        return importe;
    }

    /**
     * Establece el importe en céntimos.
     *
     * @param importe importe en céntimos
     */
    public void setImporte(int importe) {
        this.importe = importe;
    }

    /**
     * Obtiene el multiplicador del importe.
     *
     * @return multiplicador del importe
     */
    public int getMultiplicador() {
        return multiplicador;
    }

    /**
     * Establece el multiplicador del importe.
     *
     * @param multiplicador multiplicador del importe
     */
    public void setMultiplicador(int multiplicador) {
        this.multiplicador = multiplicador;
    }
}
