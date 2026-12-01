package es.caib.sistramit.core.service.component.flujo.pasos.pagar;

import java.util.ArrayList;
import java.util.List;

import es.caib.sistramit.core.service.model.integracion.PagoComponentVerificacion;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import es.caib.sistra2.commons.utils.ConstantesNumero;
import es.caib.sistramit.core.api.exception.AccionPasoNoPermitidaException;
import es.caib.sistramit.core.api.exception.ErrorConfiguracionException;
import es.caib.sistramit.core.api.model.comun.types.TypeSiNo;
import es.caib.sistramit.core.api.model.flujo.DatosSesionPago;
import es.caib.sistramit.core.api.model.flujo.DetalleEstadoPagoIncorrecto;
import es.caib.sistramit.core.api.model.flujo.DetallePasoPagar;
import es.caib.sistramit.core.api.model.flujo.Pago;
import es.caib.sistramit.core.api.model.flujo.ParametrosAccionPaso;
import es.caib.sistramit.core.api.model.flujo.RetornoPago;
import es.caib.sistramit.core.api.model.flujo.types.TypeAccionPaso;
import es.caib.sistramit.core.api.model.flujo.types.TypeEstadoDocumento;
import es.caib.sistramit.core.api.model.flujo.types.TypeEstadoPagoIncorrecto;
import es.caib.sistramit.core.api.model.flujo.types.TypePresentacion;
import es.caib.sistramit.core.api.model.security.ConstantesSeguridad;
import es.caib.sistramit.core.api.model.system.types.TypePropiedadConfiguracion;
import es.caib.sistramit.core.service.component.flujo.pasos.AccionPaso;
import es.caib.sistramit.core.service.component.integracion.PagoComponent;
import es.caib.sistramit.core.service.component.literales.Literales;
import es.caib.sistramit.core.service.component.system.ConfiguracionComponent;
import es.caib.sistramit.core.service.model.flujo.DatosInternosPasoPagar;
import es.caib.sistramit.core.service.model.flujo.DatosPaso;
import es.caib.sistramit.core.service.model.flujo.DatosPersistenciaPaso;
import es.caib.sistramit.core.service.model.flujo.DocumentoPasoPersistencia;
import es.caib.sistramit.core.service.model.flujo.ReferenciaFichero;
import es.caib.sistramit.core.service.model.flujo.RespuestaAccionPaso;
import es.caib.sistramit.core.service.model.flujo.RespuestaEjecutarAccionPaso;
import es.caib.sistramit.core.service.model.flujo.VariablesFlujo;
import es.caib.sistramit.core.service.model.integracion.DefinicionTramiteSTG;
import es.caib.sistramit.core.service.model.integracion.PagoComponentRedireccion;
import es.caib.sistramit.core.service.repository.dao.FlujoPasoDao;
import es.caib.sistramit.core.service.repository.dao.PagoExternoDao;
import es.caib.sistramit.core.service.util.UtilsFlujo;

/**
 * Acción que permite iniciar pago electrónico en el paso Pagar.
 *
 * @author Indra
 *
 */
@Component("accionPtIniciarPago")
public final class AccionIniciarPago implements AccionPaso {

    /** Dao paso. */
    @Autowired
    private FlujoPasoDao dao;
    /** Dao ticket pago. */
    @Autowired
    private PagoExternoDao pagoExternoDao;
    /** Literales negocio. */
    @Autowired
    private Literales literales;
    /** Atributo pago component. */
    @Autowired
    private PagoComponent pagoExternoComponent;
    /** Configuracion. */
    @Autowired
    private ConfiguracionComponent configuracionComponent;

    @Override
    public RespuestaEjecutarAccionPaso ejecutarAccionPaso(
            final DatosPaso pDatosPaso, final DatosPersistenciaPaso pDpp,
            final TypeAccionPaso pAccionPaso,
            final ParametrosAccionPaso pParametros,
            final DefinicionTramiteSTG pDefinicionTramite,
            final VariablesFlujo pVariablesFlujo) {

        // Recogemos parametros
        final String idPago = (String) UtilsFlujo
                .recuperaParametroAccionPaso(pParametros, "idPago", true);
        TypeSiNo reiniciar = (TypeSiNo) UtilsFlujo
                .recuperaParametroAccionPaso(pParametros, "reiniciar", false);
        if (reiniciar == null) {
            reiniciar = TypeSiNo.NO;
        }

        // Obtenemos datos internos del paso
        final DatosInternosPasoPagar pDipa = (DatosInternosPasoPagar) pDatosPaso.internalData();

        // Obtenemos info de detalle para el pago
        final Pago pago = ((DetallePasoPagar) pDipa.getDetallePaso()).getPago(idPago);

        // Validaciones previas a iniciar pago
        PagoComponentVerificacion pagoAnterior = validacionesPago(pDipa, pago, reiniciar, pDefinicionTramite, pVariablesFlujo);

        // Procedemos con el inicio de pago teniendo en cuenta si hay un pago anterior confirmado
        final String urlInicioPago = procesarInicioPagoPasarela(pDipa, pDpp, pago, pagoAnterior,
                pDefinicionTramite, pVariablesFlujo);

        // Obtenemos sesion de pago
        final DatosSesionPago sesionPago = pDipa.recuperarSesionPago(idPago);

        // Devolvemos respuesta
        final RespuestaAccionPaso rp = new RespuestaAccionPaso();
        rp.addParametroRetorno("url", urlInicioPago);
        rp.addParametroRetorno("sesionPago", sesionPago);
        rp.addParametroRetorno("pagoAnteriorConfirmado", TypeSiNo.fromBoolean(pagoAnterior != null));
        final RespuestaEjecutarAccionPaso rep = new RespuestaEjecutarAccionPaso();
        rep.setRespuestaAccionPaso(rp);
        return rep;
    }


    /**
     * Realiza validaciones previas al pago.
     *
     * @param pDipa
     *            Datos interno paso pago
     * @param pPago
     *            Datos pago
     * @param pReiniciar
     *            Indica si reinicia el pago
     *
     * @return PagoComponentVerificacion si hay un pago anterior confirmado (null en caso contrario)
     */
    private PagoComponentVerificacion validacionesPago(final DatosInternosPasoPagar pDipa, final Pago pPago,
                                                final TypeSiNo pReiniciar, final DefinicionTramiteSTG pDefinicionTramite,
                                                final VariablesFlujo pVariablesFlujo) {

        // - El pago debe estar en estado pendiente de realizar (si no se reinicia)
        if (pPago.getRellenado() != TypeEstadoDocumento.SIN_RELLENAR
                && pReiniciar == TypeSiNo.NO) {
            throw new AccionPasoNoPermitidaException("El pagament ja ha estat iniciat");
        }

        // - Verificamos si se permite presentacion electronica
        if (!pPago.getPresentacionesPermitidas().contains(TypePresentacion.ELECTRONICA)) {
            throw new ErrorConfiguracionException(
                    "El pagament s'ha realitzat mitjançant una forma de presentació que no està permessa");
        }

        // Verifica si alguna sesion de pago anterior se ha confirmado
        PagoComponentVerificacion pagoAnterior =  ControladorPasoPagarHelper.getInstance()
                .verificarPagosAnteriores(pagoExternoComponent, pDipa, pPago.getId(),
                                            pDefinicionTramite, pVariablesFlujo);

        // Devolvemos pago anterior confirmado (null si no hay)
        return pagoAnterior;

    }

    /**
     * Inicia pago en la pasarela.
     *
     * @param pDipa              Datos internos paso
     * @param pDpp               Datos persistencia paso
     * @param pDetallePago       Detalle del pago
     * @param pagoAnteriorConfirmado Pago anterior confirmado (null si no hay)
     * @param pDefinicionTramite Definición trámite
     * @param pVariablesFlujo    Variables flujo
     * @return Url inicio pago
     */
    private String procesarInicioPagoPasarela(final DatosInternosPasoPagar pDipa,
                                              final DatosPersistenciaPaso pDpp, final Pago pDetallePago,
                                              PagoComponentVerificacion pagoAnteriorConfirmado, final DefinicionTramiteSTG pDefinicionTramite,
                                              final VariablesFlujo pVariablesFlujo) {
        // Crea datos sesion pago
        final DatosSesionPago sesionPago = ControladorPasoPagarHelper
                .getInstance()
                .crearSesionPagoPasarela(TypePresentacion.ELECTRONICA,
                        pVariablesFlujo.getIdSesionTramitacion(), pDipa,
                        pDetallePago.getId(), pVariablesFlujo.getIdioma(),
                        pDefinicionTramite);

        // Si hay pago anterior confirmado, actualizamos sesion de pago con datos del pago anterior, en caso contrario
        // generamos sesion contra pasarela
        PagoComponentRedireccion urlInicioPago = null;
        if (pagoAnteriorConfirmado != null ) {
            // Hay pago anterior confirmado: actualizamos sesion de pago con datos del pago anterior
            sesionPago.setIdentificadorPago(pagoAnteriorConfirmado.getIdentificador());
            sesionPago.setFechaPago(pagoAnteriorConfirmado.getFechaPago());
            sesionPago.setLocalizador(pagoAnteriorConfirmado.getLocalizador());
            sesionPago.setMetodoPagoSeleccionado(pagoAnteriorConfirmado.getMetodoPago());
        } else {
            // No hay pago anterior confirmado: abrimos sesion pago en pasarela externa y establecemos nuevo identificador
            urlInicioPago = abrirSesionPagoPasarela(pDipa, pDetallePago, pVariablesFlujo, sesionPago);
            sesionPago.setIdentificadorPago(urlInicioPago.getIdentificador());
        }

        // Actualizamos persistencia y detalle de pago
        // - Actualizamos detalle
        actualizarDetallePago(pDipa, pDetallePago.getId(), pagoAnteriorConfirmado, pVariablesFlujo);
        // - Actualizamos persistencia
        actualizarPersistencia(pDipa, pDpp, pDetallePago.getId(), sesionPago, pagoAnteriorConfirmado,
                pVariablesFlujo.getIdSesionTramitacion());

        // Cacheamos datos de sesion de pago en datos internos paso
        pDipa.addSesionPago(pDetallePago.getId(), sesionPago);

        // Devolvemos respuesta
        return (urlInicioPago != null ? urlInicioPago.getUrl() : null);
    }

    private PagoComponentRedireccion abrirSesionPagoPasarela(DatosInternosPasoPagar pDipa, Pago pDetallePago, VariablesFlujo pVariablesFlujo, DatosSesionPago sesionPago) {
        // Generamos url callback
        // - Creamos ticket
        final RetornoPago retornoPago = new RetornoPago();
        retornoPago.setIdSesionTramitacion(
                pVariablesFlujo.getIdSesionTramitacion());
        retornoPago.setIdPaso(pDipa.getIdPaso());
        retornoPago.setIdPago(pDetallePago.getId());
        retornoPago.setUsuario(pVariablesFlujo.getUsuarioAutenticado());
        final String ticket = pagoExternoDao.generarTicketPago(retornoPago);
        // - Construimos url
        final String urlCallback = configuracionComponent
                .obtenerPropiedadConfiguracion(
                        TypePropiedadConfiguracion.SISTRAMIT_URL)
                + ConstantesSeguridad.PUNTOENTRADA_RETORNO_GESTOR_PAGO_EXTERNO
                + "?" + ConstantesSeguridad.PARAM_TICKETAUTH + "=" + ticket;

        // Inicia sesion de pago en pasarela externa
        final PagoComponentRedireccion urlInicioPago = pagoExternoComponent
                .iniciarPagoElectronico(sesionPago, urlCallback,
                        pVariablesFlujo.isDebugEnabled());
        return urlInicioPago;
    }

    /**
     * Actualiza detalle de pago.
     *
     * @param pDipa
     *            Datos internos paso
     * @param idPago
     *            idPago
     * @param pVariablesFlujo
     *            Variables flujo
     */
    private void actualizarDetallePago(final DatosInternosPasoPagar pDipa,
            final String idPago, final PagoComponentVerificacion pagoAnteriorConfirmado,
            final VariablesFlujo pVariablesFlujo) {
        final DetallePasoPagar detallePasoPagar = (DetallePasoPagar) pDipa.getDetallePaso();
        final Pago detallePago = detallePasoPagar.getPago(idPago);
        // Actualizamos detalle de pago en funcion de si hay un pago anterior confirmado
        if (pagoAnteriorConfirmado != null) {
            // Hay pago anterior confirmado: actualizamos detalle de pago con datos del pago anterior
            detallePago.setRellenado(TypeEstadoDocumento.RELLENADO_CORRECTAMENTE);
            detallePago.setPresentacion(TypePresentacion.ELECTRONICA);
            detallePago.setEstadoIncorrecto(null);
        } else {
            // No hay pago anterior confirmado: actualizamos detalle de pago con estado incorrecto para indicar que voy
            // a intentar pagar
            final String msgError = ControladorPasoPagarHelper.getInstance()
                    .generarMensajeEstadoIncorrecto(literales,
                            pVariablesFlujo.getIdioma(),
                            TypeEstadoPagoIncorrecto.PAGO_INICIADO, null, null);
            detallePago.setRellenado(TypeEstadoDocumento.RELLENADO_INCORRECTAMENTE);
            detallePago.setPresentacion(TypePresentacion.ELECTRONICA);
            detallePago.setEstadoIncorrecto(new DetalleEstadoPagoIncorrecto(
                    TypeEstadoPagoIncorrecto.PAGO_INICIADO, msgError, null, null));
        }
    }

    /**
     * Actualiza persistencia.
     *
     * @param pDipa                  Datos internos paso
     * @param pDpp                   Datos persistencia
     * @param pSesionPago            Sesion pago
     * @param pagoAnteriorConfirmado
     * @param pIdSesionTramitacion   Id sesion tramitacion
     */
    private void actualizarPersistencia(final DatosInternosPasoPagar pDipa,
                                        final DatosPersistenciaPaso pDpp, final String idPago,
                                        final DatosSesionPago pSesionPago,
                                        PagoComponentVerificacion pagoAnteriorConfirmado, final String pIdSesionTramitacion) {
        final DocumentoPasoPersistencia documentoPersistencia = pDpp
                .getDocumentoPasoPersistencia(idPago, ConstantesNumero.N1);

        // Actualizamos persistencia en funcion de si hay un pago anterior confirmado
        if (pagoAnteriorConfirmado != null) {
            // - Marcamos este documento como rellenado correctamente para indicar que ya se ha realizado el pago
            documentoPersistencia.setEstado(TypeEstadoDocumento.RELLENADO_CORRECTAMENTE);
            documentoPersistencia.setPagoEstadoIncorrecto(null);
            documentoPersistencia.setPagoErrorPasarela(null);
            documentoPersistencia.setPagoMensajeErrorPasarela(null);
            documentoPersistencia.setPagoIdentificador(pSesionPago.getIdentificadorPago());
            documentoPersistencia.setPagoNifSujetoPasivo(pSesionPago.getSujetoPasivo().getNif());
            documentoPersistencia.setPagoIdentificador(pSesionPago.getIdentificadorPago());
        } else {
            // - Marcamos este documento como rellenado incorrectamente para indicar que voy a intentar pagar
            documentoPersistencia.setEstado(TypeEstadoDocumento.RELLENADO_INCORRECTAMENTE);
            documentoPersistencia.setPagoEstadoIncorrecto(TypeEstadoPagoIncorrecto.PAGO_INICIADO);
            documentoPersistencia.setPagoErrorPasarela(null);
            documentoPersistencia.setPagoMensajeErrorPasarela(null);
            documentoPersistencia.setPagoNifSujetoPasivo(pSesionPago.getSujetoPasivo().getNif());
            documentoPersistencia.setPagoIdentificador(pSesionPago.getIdentificadorPago());
        }

        // - Marcamos para borrar los ficheros anteriores
        final List<ReferenciaFichero> ficsPersistenciaBorrar = new ArrayList<>();
        ficsPersistenciaBorrar
                .addAll(documentoPersistencia.obtenerReferenciasFicherosPago());
        // - Insertamos nuevos ficheros
        final byte[] xmlPago = ControladorPasoPagarHelper.getInstance().toXML(pSesionPago);
        final ReferenciaFichero referenciaDocumentoXML = dao
                .insertarFicheroPersistencia(idPago + ".xml", xmlPago,
                        pIdSesionTramitacion);
        if (pagoAnteriorConfirmado != null) {
            // - Si hay pago anterior confirmado, insertamos justificante de pago
            final ReferenciaFichero refJustificante = dao
                    .insertarFicheroPersistencia(idPago + ".pdf",
                            pagoAnteriorConfirmado.getJustificantePDF(),
                            pIdSesionTramitacion);
            documentoPersistencia.setPagoJustificantePdf(refJustificante);
        }
        // - Actualizamos en persistencia el documento
        documentoPersistencia.setFichero(referenciaDocumentoXML);
        dao.establecerDatosDocumento(pDipa.getIdSesionTramitacion(), pDipa.getIdPaso(), documentoPersistencia);

        // - Eliminamos ficheros anteriores
        for (final ReferenciaFichero refFic : ficsPersistenciaBorrar) {
            dao.eliminarFicheroPersistencia(refFic);
        }
    }

}
