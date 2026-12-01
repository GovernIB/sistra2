package es.caib.sistramit.core.service.component.flujo.pasos.pagar;

import es.caib.sistramit.core.api.model.flujo.types.TypePresentacion;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import es.caib.sistra2.commons.utils.ConstantesNumero;
import es.caib.sistramit.core.api.exception.AccionPasoNoPermitidaException;
import es.caib.sistramit.core.api.model.comun.types.TypeSiNo;
import es.caib.sistramit.core.api.model.flujo.DatosSesionPago;
import es.caib.sistramit.core.api.model.flujo.DetalleEstadoPagoIncorrecto;
import es.caib.sistramit.core.api.model.flujo.DetallePasoPagar;
import es.caib.sistramit.core.api.model.flujo.Pago;
import es.caib.sistramit.core.api.model.flujo.PagoVerificacion;
import es.caib.sistramit.core.api.model.flujo.ParametrosAccionPaso;
import es.caib.sistramit.core.api.model.flujo.types.TypeAccionPaso;
import es.caib.sistramit.core.api.model.flujo.types.TypeEstadoDocumento;
import es.caib.sistramit.core.api.model.flujo.types.TypeEstadoPagoIncorrecto;
import es.caib.sistramit.core.service.component.flujo.pasos.AccionPaso;
import es.caib.sistramit.core.service.component.integracion.PagoComponent;
import es.caib.sistramit.core.service.component.literales.Literales;
import es.caib.sistramit.core.service.model.flujo.DatosInternosPasoPagar;
import es.caib.sistramit.core.service.model.flujo.DatosPaso;
import es.caib.sistramit.core.service.model.flujo.DatosPersistenciaPaso;
import es.caib.sistramit.core.service.model.flujo.DocumentoPasoPersistencia;
import es.caib.sistramit.core.service.model.flujo.ReferenciaFichero;
import es.caib.sistramit.core.service.model.flujo.RespuestaAccionPaso;
import es.caib.sistramit.core.service.model.flujo.RespuestaEjecutarAccionPaso;
import es.caib.sistramit.core.service.model.flujo.VariablesFlujo;
import es.caib.sistramit.core.service.model.integracion.DefinicionTramiteSTG;
import es.caib.sistramit.core.service.model.integracion.PagoComponentVerificacion;
import es.caib.sistramit.core.service.repository.dao.FlujoPasoDao;
import es.caib.sistramit.core.service.util.UtilsFlujo;
import es.caib.sistramit.core.service.util.UtilsSTG;

import java.util.ArrayList;

/**
 * Acción que verifica si se ha realizado un paso en la pasarela.
 *
 * @author Indra
 *
 */
@Component("accionPtVerificarPagoPasarela")
public final class AccionVerificarPagoPasarela implements AccionPaso {

	/** Atributo pago component. */
	@Autowired
	private PagoComponent pagoExternoComponent;
	/** Dao paso. */
	@Autowired
	private FlujoPasoDao dao;
	/** Literales negocio. */
	@Autowired
	private Literales literales;

	@Override
	public RespuestaEjecutarAccionPaso ejecutarAccionPaso(final DatosPaso pDatosPaso, final DatosPersistenciaPaso pDpp,
			final TypeAccionPaso pAccionPaso, final ParametrosAccionPaso pParametros,
			final DefinicionTramiteSTG pDefinicionTramite, final VariablesFlujo pVariablesFlujo) {

		// Recogemos parametros
		final String idPago = (String) UtilsFlujo.recuperaParametroAccionPaso(pParametros, "idPago", true);

		// Obtenemos datos internos del paso
		final DatosInternosPasoPagar pDipa = (DatosInternosPasoPagar) pDatosPaso.internalData();

		// Obtenemos info de detalle para el pago
		final Pago pago = ((DetallePasoPagar) pDipa.getDetallePaso()).getPago(idPago);
		DatosSesionPago sesionPago = pDipa.recuperarSesionPago(idPago);

		// Validaciones previas a iniciar pago
		validacionesPago(pDipa, pago);

		// Verificar si el pago actual se ha realizado (sin verificar datos adicionales)
		final PagoComponentVerificacion pagoActual = pagoExternoComponent.verificarPagoElectronico(
				sesionPago.getIdentificadorPago(),
				sesionPago.getEntidadId(),
				null,
				sesionPago.isSimulado(),
				UtilsSTG.isDebugEnabled(pDefinicionTramite));

		// Si no se ha realizado, verificamos pagos anteriores
		PagoComponentVerificacion pagoAnterior = null;
		if (!pagoActual.isPagado()){
			// Verificamos si hay algun intento de pago anterior que haya sido confirmado (verificando datos adicionales)
			pagoAnterior =  ControladorPasoPagarHelper.getInstance()
					.verificarPagosAnteriores(pagoExternoComponent, pDipa, pago.getId(),
							pDefinicionTramite, pVariablesFlujo);
		}

		// En funcion del resultado de la validacion actualizamos estado paso y persistencia
		// - Actualizamos detalle
		actualizarDetallePago(pDipa, idPago, pagoActual, pagoAnterior, pVariablesFlujo);
		// - Actualizamos persistencia
		sesionPago = actualizarPersistencia(pDipa, pDpp, idPago, pagoActual, pagoAnterior, pVariablesFlujo, pDefinicionTramite);

		// Si hay pago anterior confirmado, reemplazamos datos sesion pago con los datos del pago anterior confirmado
		if (pagoAnterior != null) {
			// Seteamos datos sesion pago con los datos del pago anterior confirmado
			pDipa.addSesionPago(idPago, sesionPago);
			// Establecemos en sesion el identificador pago actual en lista de intentos de pago
			pDipa.getIntentosPagosAnteriores(idPago).add(pagoActual.getIdentificador());
		}

		// Devolvemos respuesta
		final PagoVerificacion pv = new PagoVerificacion();
		pv.setVerificado(TypeSiNo.fromBoolean(pagoActual.isVerificado()));
		pv.setRealizado(TypeSiNo.fromBoolean(pagoActual.isPagado()));
		pv.setEstadoIncorrecto(pago.getEstadoIncorrecto());
		pv.setMetodoPago(pagoActual.getMetodoPago());
		pv.setLocalizador(pagoActual.getLocalizador());

		final RespuestaAccionPaso rp = new RespuestaAccionPaso();
		rp.addParametroRetorno("sesionPago", sesionPago);
		rp.addParametroRetorno("pagoActualVerificacion", pv);
		rp.addParametroRetorno("pagoAnteriorConfirmado", TypeSiNo.fromBoolean(pagoAnterior != null));
		final RespuestaEjecutarAccionPaso rep = new RespuestaEjecutarAccionPaso();
		rep.setRespuestaAccionPaso(rp);
		return rep;

	}

	/**
	 * Actualiza detalle de pago.
	 *
	 * @param pDipa           Datos internos paso
	 * @param idPago          idPago
	 * @param dvp
	 * @param pagoActual
	 * @param pVariablesFlujo Variables flujo
	 */
	private void actualizarDetallePago(final DatosInternosPasoPagar pDipa, final String idPago,
									   final PagoComponentVerificacion pagoActual,
									   final PagoComponentVerificacion pagoAnterior,
									   final VariablesFlujo pVariablesFlujo) {

		final Pago detallePago = ((DetallePasoPagar) pDipa.getDetallePaso()).getPago(idPago);

		// Si pago actual confirmado o hay pago anterior confirmado, establecemos como pagado
		if (pagoAnterior != null || (pagoActual.isVerificado() && pagoActual.isPagado())) {
			detallePago.setRellenado(TypeEstadoDocumento.RELLENADO_CORRECTAMENTE);
			detallePago.setEstadoIncorrecto(null);
		} else {
			// En caso contrario consideramos que el pago está iniciado y no se ha podido verificar
			final String msgError = ControladorPasoPagarHelper.getInstance().generarMensajeEstadoIncorrecto(literales,
					pVariablesFlujo.getIdioma(), TypeEstadoPagoIncorrecto.PAGO_INICIADO, pagoActual.getCodigoError(),
					pagoActual.getMensajeError());
			detallePago.setRellenado(TypeEstadoDocumento.RELLENADO_INCORRECTAMENTE);
			detallePago.setEstadoIncorrecto(new DetalleEstadoPagoIncorrecto(TypeEstadoPagoIncorrecto.PAGO_INICIADO,
					msgError, pagoActual.getCodigoError(), pagoActual.getMensajeError()));
		}

	}

	/**
	 * Actualiza persistencia paso pagar.
	 *
	 * @param pDipa                Datos internos paso pagar
	 * @param pDpp                 Datos persistencia paso pagar
	 * @param pIdPago              Id pago
	 * @param pagoAnterior         Pago anterior
	 * @param pagoActual         Resultado pasarela
	 * @param pVariablesFlujo Variables flujo
	 * @param pDefinicionTramite Definicion tramite
	 * @return                 Datos sesion pago (actual o de pago anterior confirmado)
	 */
	private DatosSesionPago actualizarPersistencia(final DatosInternosPasoPagar pDipa, final DatosPersistenciaPaso pDpp,
										final String pIdPago,
										final PagoComponentVerificacion pagoActual,
										final PagoComponentVerificacion pagoAnterior,
										final VariablesFlujo pVariablesFlujo, DefinicionTramiteSTG pDefinicionTramite) {

		byte[] justificantePDF = null;
		boolean pagado = false;

		final DocumentoPasoPersistencia docPagoPersistencia = pDpp.getDocumentoPasoPersistencia(pIdPago,
				ConstantesNumero.N1);

		// Recuperamos datos sesion pago actual
		DatosSesionPago datosSesionPago = pDipa.recuperarSesionPago(pIdPago);

		// Actualizamos sesion de pago según el caso
		// - Si hay pago anterior confirmado, establecemos datos sesion pago con los datos del pago anterior
		// - Si no hay pago anterior confirmado, pero el pago actual se ha verificado
		// - Si no se ha pagado, establecemos que se ha iniciado el pago y está pendiente verificar
		if (pagoAnterior != null) {
			// Existe pago anterior confirmado: creamos sesion pago con datos del pago anterior confirmado
			pagado = true;
			// - Crea sesion pago con datos del pago anterior confirmado
			datosSesionPago = ControladorPasoPagarHelper
					.getInstance()
					.crearSesionPagoPasarela(TypePresentacion.ELECTRONICA,
							pVariablesFlujo.getIdSesionTramitacion(), pDipa,
							pIdPago, pVariablesFlujo.getIdioma(),
							pDefinicionTramite);
			datosSesionPago.setIdentificadorPago(pagoAnterior.getIdentificador());
			datosSesionPago.setFechaPago(pagoAnterior.getFechaPago());
			datosSesionPago.setMetodoPagoSeleccionado(pagoAnterior.getMetodoPago());
			datosSesionPago.setLocalizador(pagoAnterior.getLocalizador());
			// - Justificante
			justificantePDF = pagoAnterior.getJustificantePDF();
			// - Añadimos intento de pago actual a la lista de intentos de pago
			if (docPagoPersistencia.getPagoIdentificadoresAnteriores() == null){
				docPagoPersistencia.setPagoIdentificadoresAnteriores(new ArrayList<>());
			}
			docPagoPersistencia.getPagoIdentificadoresAnteriores().add(pagoActual.getLocalizador());
		} else if (pagoActual.isVerificado() && pagoActual.isPagado()) {
			// Pago actual confirmado: establecemos datos sesion pago con los datos del pago actual
			pagado = true;
			// - Si se ha verificado y pagado, marcamos como pagado
			datosSesionPago = pDipa.recuperarSesionPago(pIdPago);
			datosSesionPago.setFechaPago(pagoActual.getFechaPago());
			datosSesionPago.setLocalizador(pagoActual.getLocalizador());
			datosSesionPago.setMetodoPagoSeleccionado(pagoActual.getMetodoPago());
			// - Justificante
			justificantePDF = pagoActual.getJustificantePDF();
		} else {
			// - Si no se ha pagado, establecemos que se ha iniciado el pago y está pendiente verificar
			docPagoPersistencia.setEstado(TypeEstadoDocumento.RELLENADO_INCORRECTAMENTE);
			docPagoPersistencia.setPagoEstadoIncorrecto(TypeEstadoPagoIncorrecto.PAGO_INICIADO);
			docPagoPersistencia.setPagoErrorPasarela(pagoActual.getCodigoError());
			docPagoPersistencia.setPagoMensajeErrorPasarela(pagoActual.getMensajeError());
		}

		// En caso pagado, actualizamos ficheros persistencias
		if (pagado) {
			// Documento pago persistencia
			docPagoPersistencia.setEstado(TypeEstadoDocumento.RELLENADO_CORRECTAMENTE);
			docPagoPersistencia.setPagoEstadoIncorrecto(null);
			docPagoPersistencia.setPagoErrorPasarela(null);
			docPagoPersistencia.setPagoMensajeErrorPasarela(null);
			docPagoPersistencia.setPagoIdentificador(datosSesionPago.getIdentificadorPago());
			// Ficheros asociados
			// - Datos pago
			final byte[] xmlPago = ControladorPasoPagarHelper.getInstance().toXML(datosSesionPago);
			dao.actualizarFicheroPersistencia(docPagoPersistencia.getFichero(), pIdPago + ".xml", xmlPago);
			// - Justificante de pago
			final ReferenciaFichero refJustificante = dao.insertarFicheroPersistencia(pIdPago + ".pdf",
					justificantePDF, pVariablesFlujo.getIdSesionTramitacion());
			docPagoPersistencia.setPagoJustificantePdf(refJustificante);
		}

		// Actualizamos persistencia
		dao.establecerDatosDocumento(pDipa.getIdSesionTramitacion(), pDipa.getIdPaso(), docPagoPersistencia);

		// Retornamos datos sesion pago (actual o de pago anterior confirmado)
		return datosSesionPago;
	}

	/**
	 * Realiza validaciones previas al pago.
	 *
	 * @param pDipa
	 *                          Datos interno paso pago
	 * @param pPago
	 *                          Datos pago
	 */
	private void validacionesPago(final DatosInternosPasoPagar pDipa, final Pago pPago) {
		// - El pago debe estar en estado iniciado
		if (pPago.getRellenado() != TypeEstadoDocumento.RELLENADO_INCORRECTAMENTE) {
			throw new AccionPasoNoPermitidaException("El pagament no està en estat iniciat");
		}
	}

}
