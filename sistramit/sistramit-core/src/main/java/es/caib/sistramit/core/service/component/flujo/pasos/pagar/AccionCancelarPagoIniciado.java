package es.caib.sistramit.core.service.component.flujo.pasos.pagar;

import java.util.ArrayList;
import java.util.List;

import es.caib.sistramit.core.api.exception.PagoActualConfirmadoException;
import es.caib.sistramit.core.api.model.comun.types.TypeSiNo;
import es.caib.sistramit.core.api.model.flujo.*;
import es.caib.sistramit.core.api.model.flujo.types.TypePresentacion;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import es.caib.sistra2.commons.utils.ConstantesNumero;
import es.caib.sistramit.core.api.exception.AccionPasoNoPermitidaException;
import es.caib.sistramit.core.api.model.flujo.types.TypeAccionPaso;
import es.caib.sistramit.core.api.model.flujo.types.TypeEstadoDocumento;
import es.caib.sistramit.core.service.component.flujo.pasos.AccionPaso;
import es.caib.sistramit.core.service.component.integracion.PagoComponent;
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

/**
 * Acción que permite cancelar pago iniciado en el paso Pagar.
 *
 * @author Indra
 *
 */
@Component("accionPtCancelarPagoIniciado")
public final class AccionCancelarPagoIniciado implements AccionPaso {

	/** Atributo pago component. */
	@Autowired
	private PagoComponent pagoExternoComponent;
	/** Dao paso. */
	@Autowired
	private FlujoPasoDao dao;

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

		// Obtenemos identificador pago actual
		DatosSesionPago sesionPago = pDipa.recuperarSesionPago(idPago);
		String identificadorPagoActual = sesionPago.getIdentificadorPago();

		// Validaciones previas a iniciar pago (si se detecta que esta pagado se lanza excepcion)
		PagoVerificacion pagoActual = validacionesPago(pDipa, pago, pDefinicionTramite, pVariablesFlujo, pVariablesFlujo.isDebugEnabled());

		// Verificamos si hay algun intento de pago anterior que haya sido confirmado (verificando datos adicionales)
		// No hace falta comprobar si pago actual esta pagado, porque se habria generado excepcion en validacion anterior
		PagoComponentVerificacion pagoAnterior =  ControladorPasoPagarHelper.getInstance()
				.verificarPagosAnteriores(pagoExternoComponent, pDipa, pago.getId(),
						pDefinicionTramite, pVariablesFlujo);

		// Actualiza detalle
		actualizarDetallePago(pDipa, idPago, pagoAnterior);

		// Actualiza persistencia (devuelve sesion pago actual o con datos del pago anterior confirmado en caso de que exista)
		sesionPago = actualizarPersistencia(pDipa, pDpp, idPago, pagoAnterior, pVariablesFlujo, pDefinicionTramite);

		// Preparamos respuesta en funcion de si hay un pago anterior confirmado o no
		if (pagoAnterior != null) {
			// Reemplaza sesion pago con datos del pago anterior confirmado
			pDipa.addSesionPago(idPago, sesionPago);
			// Añade identificador pago actual a lista de intentos de pago anteriores
			pDipa.getIntentosPagosAnteriores(idPago).add(identificadorPagoActual);
		} else if (pagoActual.getRealizado() == TypeSiNo.NO) {
			// Si no se ha realizado pago: eliminamos sesion pago y añadimos a lista de intentos de pago anteriores
			// Eliminamos sesion pago
			pDipa.eliminarSesionPago(idPago);
			// Añade a lista de intentos de pago anteriores
			pDipa.addIntentoPagoAnterior(idPago, sesionPago.getIdentificadorPago());
		}

		// Devolvemos respuesta
		final RespuestaAccionPaso rp = new RespuestaAccionPaso();
		rp.addParametroRetorno("sesionPago", sesionPago);
		rp.addParametroRetorno("pagoActualVerificacion", pagoActual);
		rp.addParametroRetorno("pagoAnteriorConfirmado", TypeSiNo.fromBoolean(pagoAnterior != null));
		final RespuestaEjecutarAccionPaso rep = new RespuestaEjecutarAccionPaso();
		rep.setRespuestaAccionPaso(rp);
		return rep;

	}

	/**
	 * Realiza validaciones previas al pago.
	 *
	 * @param pDipa        Datos interno paso pago
	 * @param pPago        Datos pago
	 * @param debugEnabled Debug enabled
	 * @return
	 */
	private PagoVerificacion validacionesPago(final DatosInternosPasoPagar pDipa, final Pago pPago,
											  final DefinicionTramiteSTG pDefinicionTramite, final VariablesFlujo pVariablesFlujo,
											  final boolean debugEnabled) {

		PagoVerificacion pv = null;

		final DatosSesionPago sesionPago = pDipa.recuperarSesionPago(pPago.getId());

		// Verificamos que se haya iniciado el pago
		if (sesionPago.getPresentacion() == null || pPago.getRellenado() == TypeEstadoDocumento.SIN_RELLENAR) {
			throw new AccionPasoNoPermitidaException("No s'ha iniciat el pagament");
		}

		switch (sesionPago.getPresentacion()) {
		case PRESENCIAL:
			// En caso de que sea un pago presencial verificamos que este correcto
			if (pPago.getRellenado() != TypeEstadoDocumento.RELLENADO_CORRECTAMENTE) {
				throw new AccionPasoNoPermitidaException("El pagament és presencial pero no està en estat correcte");
			}
			break;
		case ELECTRONICA:
			// En caso de que sea un pago electronico verificamos que este iniciado y que no se haya pagado
			if (pPago.getRellenado() != TypeEstadoDocumento.RELLENADO_INCORRECTAMENTE) {
				throw new AccionPasoNoPermitidaException("El pagament no està en estat iniciat");
			}
			// Verificamos el pago electronico por si está pagado (sin verificar datos adicionales)
			final PagoComponentVerificacion dvp = pagoExternoComponent.verificarPagoElectronico(
					sesionPago.getIdentificadorPago(),
					sesionPago.getEntidadId(),
					null,
					sesionPago.isSimulado(), debugEnabled);
			if (dvp.isVerificado() && dvp.isPagado()) {
				// Si se detecta que se ha pagado no se deja cancelar
				throw new PagoActualConfirmadoException(sesionPago.getIdentificadorPago(), dvp.getLocalizador());
			}
			// Indicamos que verificación se ha realizado
			pv = new PagoVerificacion();
			pv.setVerificado(TypeSiNo.fromBoolean(dvp.isVerificado()));
			pv.setRealizado(TypeSiNo.fromBoolean(dvp.isPagado()));
			pv.setEstadoIncorrecto(pPago.getEstadoIncorrecto());
			pv.setMetodoPago(dvp.getMetodoPago());
			pv.setLocalizador(dvp.getLocalizador());
			break;
		default:
			throw new AccionPasoNoPermitidaException("Tipus presentació no reconeguda");
		}

		return pv;
	}

	/**
	 * Actualiza detalle de pago.
	 *
	 * @param pDipa        Datos internos paso
	 * @param idPago       idPago
	 * @param pagoAnterior
	 */
	private void actualizarDetallePago(final DatosInternosPasoPagar pDipa, final String idPago,
									   PagoComponentVerificacion pagoAnterior) {
		final Pago detallePago = ((DetallePasoPagar) pDipa.getDetallePaso()).getPago(idPago);
		if (pagoAnterior != null) {
			// Si hay un pago anterior confirmado, establecemos como pagado
			detallePago.setRellenado(TypeEstadoDocumento.RELLENADO_CORRECTAMENTE);
			detallePago.setEstadoIncorrecto(null);
			detallePago.setPresentacion(TypePresentacion.ELECTRONICA);
		} else {
			// En caso contrario consideramos que el pago está iniciado y no se ha podido verificar
			detallePago.setRellenado(TypeEstadoDocumento.SIN_RELLENAR);
			detallePago.setEstadoIncorrecto(null);
			detallePago.setPresentacion(null);
		}
	}

	/**
	 * Actualiza persistencia.
	 *
	 * @param pDipa              Datos internos paso
	 * @param pDpp               Datos persistencia
	 * @param idPago             Id pago
	 * @param pagoAnterior
	 * @param pVariablesFlujo
	 * @param pDefinicionTramite
	 * @return
	 */
	private DatosSesionPago actualizarPersistencia(final DatosInternosPasoPagar pDipa, final DatosPersistenciaPaso pDpp,
												   final String idPago, final PagoComponentVerificacion pagoAnterior,
												   final VariablesFlujo pVariablesFlujo, DefinicionTramiteSTG pDefinicionTramite) {
		final DocumentoPasoPersistencia documentoPersistencia = pDpp.getDocumentoPasoPersistencia(idPago,
				ConstantesNumero.N1);
		// Recupera sesion pago actual
		DatosSesionPago sesionPago = pDipa.recuperarSesionPago(idPago);
		String identificadorPagoActual = sesionPago.getIdentificadorPago();

		// - Marcamos para borrar los ficheros anteriores
		final List<ReferenciaFichero> ficsPersistenciaBorrar = new ArrayList<>();
		ficsPersistenciaBorrar.addAll(documentoPersistencia.obtenerReferenciasFicherosPago());
		// - Actualizamos datos persistencia según si hay pago anterior confirmado
		if (pagoAnterior != null) {
			// - Crea sesion pago con datos del pago anterior confirmado
			sesionPago = ControladorPasoPagarHelper
					.getInstance()
					.crearSesionPagoPasarela(TypePresentacion.ELECTRONICA,
							pVariablesFlujo.getIdSesionTramitacion(), pDipa,
							idPago, pVariablesFlujo.getIdioma(),
							pDefinicionTramite);
			sesionPago.setIdentificadorPago(pagoAnterior.getIdentificador());
			sesionPago.setFechaPago(pagoAnterior.getFechaPago());
			sesionPago.setMetodoPagoSeleccionado(pagoAnterior.getMetodoPago());
			sesionPago.setLocalizador(pagoAnterior.getLocalizador());
			// - Marcamos este documento como rellenado correctamente para indicar que hay un pago anterior confirmado
			documentoPersistencia.setEstado(TypeEstadoDocumento.RELLENADO_CORRECTAMENTE);
			documentoPersistencia.setPagoEstadoIncorrecto(null);
			documentoPersistencia.setPagoErrorPasarela(null);
			documentoPersistencia.setPagoMensajeErrorPasarela(null);
			documentoPersistencia.setPagoIdentificador(sesionPago.getIdentificadorPago());
			documentoPersistencia.setPagoNifSujetoPasivo(sesionPago.getSujetoPasivo().getNif());
			documentoPersistencia.setPagoIdentificador(pagoAnterior.getIdentificador());
			// Ficheros asociados
			final byte[] xmlPago = ControladorPasoPagarHelper.getInstance().toXML(sesionPago);
			final ReferenciaFichero referenciaDocumentoXML = dao
					.insertarFicheroPersistencia(idPago + ".xml", xmlPago,
							pVariablesFlujo.getIdSesionTramitacion());
			documentoPersistencia.setFichero(referenciaDocumentoXML);
			final ReferenciaFichero refJustificante = dao
						.insertarFicheroPersistencia(idPago + ".pdf",
								pagoAnterior.getJustificantePDF(),
								pVariablesFlujo.getIdSesionTramitacion());
			documentoPersistencia.setPagoJustificantePdf(refJustificante);
			// - Añadimos intento de pago actual a la lista de intentos de pago
			if (documentoPersistencia.getPagoIdentificadoresAnteriores() == null){
				documentoPersistencia.setPagoIdentificadoresAnteriores(new ArrayList<>());
			}
			documentoPersistencia.getPagoIdentificadoresAnteriores().add(identificadorPagoActual);
		} else {
			// - Marcamos este documento como rellenado incorrectamente para indicar que voy a intentar pagar
			documentoPersistencia.setEstado(TypeEstadoDocumento.SIN_RELLENAR);
			documentoPersistencia.setPagoEstadoIncorrecto(null);
			documentoPersistencia.setPagoErrorPasarela(null);
			documentoPersistencia.setPagoMensajeErrorPasarela(null);
			documentoPersistencia.setPagoNifSujetoPasivo(null);
			documentoPersistencia.setPagoIdentificador(null);
			documentoPersistencia.setFichero(null);
			documentoPersistencia.setPagoJustificantePdf(null);
			// - Añadimos intento de pago a la lista de intentos de pago
			if (documentoPersistencia.getPagoIdentificadoresAnteriores() == null){
				documentoPersistencia.setPagoIdentificadoresAnteriores(new ArrayList<>());
			}
			documentoPersistencia.getPagoIdentificadoresAnteriores().add(sesionPago.getIdentificadorPago());
		}

		// Actualizamos persistencia
		dao.establecerDatosDocumento(pDipa.getIdSesionTramitacion(), pDipa.getIdPaso(), documentoPersistencia);

		// - Eliminamos ficheros anteriores
		for (final ReferenciaFichero refFic : ficsPersistenciaBorrar) {
			dao.eliminarFicheroPersistencia(refFic);
		}

		// Devuelve sesion pago (actual o con datos del pago anterior confirmado)
		return sesionPago;
	}

}
