package es.caib.sistramit.core.api.exception;

import es.caib.sistramit.core.api.model.comun.types.TypeNivelExcepcion;

/**
 * Excepción que indica que hay un pago anterior confirmado con datos incorrectos (no coinciden con datos actuales de pago).
 *
 * @author Indra
 *
 */
@SuppressWarnings("serial")
public final class PagoAnteriorConfirmadoDatosIncorrectosException extends ServiceRollbackException {

    @Override
    public TypeNivelExcepcion getNivel() {
        // PagoException FATAL.
        return TypeNivelExcepcion.FATAL;
    }

    /**
     * Constructor PagoException.
     *
     * @param pIdentificador   Identificador del pago.
     * @param pLocalizadorPago Localizador del pago.
     * @param pDatosActuales
     */
    public PagoAnteriorConfirmadoDatosIncorrectosException(final String pIdentificador, final String pLocalizadorPago, String pDatosActuales) {
        super("Pago anterior con identificador " + pIdentificador + "(localizador: " + pLocalizadorPago + ") confirmado con datos que no coinciden con pago actual: " + pDatosActuales);
    }

}
