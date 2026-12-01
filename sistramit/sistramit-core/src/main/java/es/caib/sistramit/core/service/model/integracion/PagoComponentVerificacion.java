package es.caib.sistramit.core.service.model.integracion;

import java.io.Serializable;
import java.util.Date;

/**
 * Datos finalización pago.
 *
 * @author Indra
 *
 */
@SuppressWarnings("serial")
public final class PagoComponentVerificacion implements Serializable {

    /** Idenfiticador pago. */
    private String identificador;

    /** Indica si se ha podido verificar. */
    private boolean verificado;

    /** Indica si se ha pagado. */
    private boolean pagado;

    /** Al verificar un pago se puede pasar como parámetros los datos para verificar */
    private boolean datosCorrectos = true;

    /** Indica mensaje de error. */
    private String codigoError;

    /** Indica mensaje de error. */
    private String mensajeError;

    /** Fecha pago. */
    private Date fechaPago;

    /** Identificador pago en pasarela. */
    private String localizador;

    /** PDF Justificante. */
    private byte[] justificantePDF;

    /** Método de pago seleccionado (depende de la pasarela). */
    private String metodoPago;


    /**
     * Método de acceso a identificador.
     *
     * @return identificador
     */
    public String getIdentificador() {
        return identificador;
    }

    /**
     * Método para establecer identificador.
     *
     * @param identificador
     *            identificador a establecer
     */
    public void setIdentificador(String identificador) {
        this.identificador = identificador;
    }

    /**
     * Método de acceso a verificado.
     * 
     * @return verificado
     */
    public boolean isVerificado() {
        return verificado;
    }

    /**
     * Método para establecer verificado.
     * 
     * @param verificado
     *            verificado a establecer
     */
    public void setVerificado(boolean verificado) {
        this.verificado = verificado;
    }

    /**
     * Método de acceso a pagado.
     * 
     * @return pagado
     */
    public boolean isPagado() {
        return pagado;
    }

    /**
     * Método para establecer pagado.
     * 
     * @param pagado
     *            pagado a establecer
     */
    public void setPagado(boolean pagado) {
        this.pagado = pagado;
    }

    /**
     * Método de acceso a codigoError.
     * 
     * @return codigoError
     */
    public String getCodigoError() {
        return codigoError;
    }

    /**
     * Método para establecer codigoError.
     * 
     * @param codigoError
     *            codigoError a establecer
     */
    public void setCodigoError(String codigoError) {
        this.codigoError = codigoError;
    }

    /**
     * Método de acceso a mensajeError.
     * 
     * @return mensajeError
     */
    public String getMensajeError() {
        return mensajeError;
    }

    /**
     * Método para establecer mensajeError.
     * 
     * @param mensajeError
     *            mensajeError a establecer
     */
    public void setMensajeError(String mensajeError) {
        this.mensajeError = mensajeError;
    }

    /**
     * Método de acceso a fechaPago.
     * 
     * @return fechaPago
     */
    public Date getFechaPago() {
        return fechaPago;
    }

    /**
     * Método para establecer fechaPago.
     * 
     * @param fechaPago
     *            fechaPago a establecer
     */
    public void setFechaPago(Date fechaPago) {
        this.fechaPago = fechaPago;
    }

    /**
     * Método de acceso a localizador.
     * 
     * @return localizador
     */
    public String getLocalizador() {
        return localizador;
    }

    /**
     * Método para establecer localizador.
     * 
     * @param localizador
     *            localizador a establecer
     */
    public void setLocalizador(String localizador) {
        this.localizador = localizador;
    }

    /**
     * Método de acceso a justificantePDF.
     * 
     * @return justificantePDF
     */
    public byte[] getJustificantePDF() {
        return justificantePDF;
    }

    /**
     * Método para establecer justificantePDF.
     * 
     * @param justificantePDF
     *            justificantePDF a establecer
     */
    public void setJustificantePDF(byte[] justificantePDF) {
        this.justificantePDF = justificantePDF;
    }

    /**
     * Método para establecer el valor de metodoPago.
     * @param metodoPago el valor a establecer
     */
    public void setMetodoPago(String metodoPago) {
        this.metodoPago = metodoPago;
    }

    /**
     * Método para obtener el valor de metodoPago.
     * @return metodoPago
     */
    public String getMetodoPago() {
        return metodoPago;
    }

    /**
     * Método para establecer el valor de datosCorrectos.
     * @param datosCorrectos el valor a establecer
     */
    public void setDatosCorrectos(boolean datosCorrectos) {
        this.datosCorrectos = datosCorrectos;
    }

    /**
     * Método para obtener el valor de datosCorrectos.
     * @return datosCorrectos
     */
    public boolean isDatosCorrectos() {
        return datosCorrectos;
    }
}
