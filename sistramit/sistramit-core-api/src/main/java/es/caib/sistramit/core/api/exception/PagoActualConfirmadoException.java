package es.caib.sistramit.core.api.exception;

import es.caib.sistramit.core.api.model.comun.types.TypeNivelExcepcion;

/**
 * Excepción si se intenta cancelar pago y el pago ya ha sido confirmado.
 *
 * @author Indra
 *
 */
@SuppressWarnings("serial")
public final class PagoActualConfirmadoException extends ServiceRollbackException {

    @Override
    public TypeNivelExcepcion getNivel() {
        // PagoException FATAL.
        return TypeNivelExcepcion.FATAL;
    }

    /**
     * Constructor PagoException.
     *
     * @param pIdentificador
     *            Identificador del pago.
     * @param pLocalizadorPago
     *            Localizador del pago.
     */
    public PagoActualConfirmadoException(final String pIdentificador, final String pLocalizadorPago) {
        super("No se puede cancelar pago con identificador " + pIdentificador + " porque ya está confirmado (localizador: " + pLocalizadorPago + ")");
    }

}
