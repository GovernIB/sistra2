package es.caib.sistramit.rest.interna;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import es.caib.sistramit.core.api.model.system.rest.interno.*;
import es.caib.sistramit.core.api.model.system.types.TypeIniciadoPor;
import es.caib.sistramit.rest.api.externa.v1.RFuncionarioHabilitadoInfo;
import org.apache.commons.codec.binary.Base64;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.bind.annotation.RestController;

import es.caib.sistra2.commons.utils.JSONUtil;
import es.caib.sistra2.commons.utils.JSONUtilException;
import es.caib.sistramit.core.api.exception.ErrorJsonException;
import es.caib.sistramit.core.api.model.flujo.types.TypeSoporteEstado;
import es.caib.sistramit.core.api.model.security.types.TypeAutenticacion;
import es.caib.sistramit.core.api.model.system.types.TypeDatoFiltroEvento;
import es.caib.sistramit.core.api.model.system.types.TypeEvento;
import es.caib.sistramit.core.api.model.system.types.TypeInvalidacion;
import es.caib.sistramit.core.api.model.system.types.TypeTramitePersistencia;
import es.caib.sistramit.core.api.service.RestApiInternaService;
import es.caib.sistramit.core.api.service.SystemService;
import es.caib.sistramit.rest.api.interna.RDatosSesionPago;
import es.caib.sistramit.rest.api.interna.RDetallePagoAuditoria;
import es.caib.sistramit.rest.api.interna.RErroresPorTramiteCM;
import es.caib.sistramit.rest.api.interna.REventoAuditoria;
import es.caib.sistramit.rest.api.interna.REventoCM;
import es.caib.sistramit.rest.api.interna.RFichero;
import es.caib.sistramit.rest.api.interna.RFicheroPersistenciaAuditoria;
import es.caib.sistramit.rest.api.interna.RFiltroEventoAuditoria;
import es.caib.sistramit.rest.api.interna.RFiltroPaginacion;
import es.caib.sistramit.rest.api.interna.RFiltroPagoAuditoria;
import es.caib.sistramit.rest.api.interna.RFiltroPerdidaClave;
import es.caib.sistramit.rest.api.interna.RFiltroPersistenciaAuditoria;
import es.caib.sistramit.rest.api.interna.RINEventoAuditoria;
import es.caib.sistramit.rest.api.interna.RINPagoAuditoria;
import es.caib.sistramit.rest.api.interna.RINTramiteAuditoria;
import es.caib.sistramit.rest.api.interna.RInvalidacion;
import es.caib.sistramit.rest.api.interna.ROUTErroresPorTramiteCM;
import es.caib.sistramit.rest.api.interna.ROUTEventoAuditoria;
import es.caib.sistramit.rest.api.interna.ROUTEventoCM;
import es.caib.sistramit.rest.api.interna.ROUTPagoAuditoria;
import es.caib.sistramit.rest.api.interna.ROUTPerdidaClave;
import es.caib.sistramit.rest.api.interna.ROUTSoporte;
import es.caib.sistramit.rest.api.interna.ROUTTramiteAuditoria;
import es.caib.sistramit.rest.api.interna.RPagoAuditoria;
import es.caib.sistramit.rest.api.interna.RPerdidaClave;
import es.caib.sistramit.rest.api.interna.RPersistenciaAuditoria;
import es.caib.sistramit.rest.api.interna.RSoporte;
import es.caib.sistramit.rest.api.interna.RVerificacionPago;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;

import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;

/**
 * Operaciones requeridas desde el resto de módulos de Sistra2. No requieren
 * versionado.
 *
 * @author Indra
 *
 */
@RestController
@RequestMapping("/interna")
@Api(value = "interna", produces = "application/json")
public class ApiInternaRestController {

	/** Service system. */
	@Autowired
	private SystemService systemService;

	@Autowired
	private RestApiInternaService restApiInternaService;

	/**
	 * Invalidación.
	 *
	 */
	@ApiOperation(value = "Invalidación caché", notes = "Invalidación caché")
	@RequestMapping(value = "/invalidacion", method = RequestMethod.POST)
	public boolean invalidacion(@RequestBody final RInvalidacion invalidacionJSON) {

		// Añade invalidación
		final Invalidacion invalidacion = new Invalidacion();
		if (invalidacionJSON != null) {
			invalidacion.setTipo(TypeInvalidacion.fromString(invalidacionJSON.getTipo()));
			invalidacion.setIdentificador(invalidacionJSON.getIdentificador());
		}
		systemService.invalidar(invalidacion);

		return true;

	}

	@ApiOperation(value = "count evento", notes = "count evento", response = ROUTEventoCM.class)
	@RequestMapping(value = "/auditoria/countEventoCM", method = RequestMethod.POST)
	public ROUTEventoCM obtenerCountEventoCM(@RequestBody final RINEventoAuditoria pFiltros) {
		final ROUTEventoCM resEvento = new ROUTEventoCM();
		final FiltroEventoAuditoria filtroBusqueda = convierteFiltroEventoAuditoria(pFiltros.getFiltro());

		final List<EventoCM> listaEventos = restApiInternaService.recuperarEventosCM(filtroBusqueda);

		if (listaEventos != null && !listaEventos.isEmpty()) {
			resEvento.setListaEventos(new ArrayList<>());

			for (final EventoCM eventoCM : listaEventos) {
				resEvento.getListaEventos().add(convierteEventoCM(eventoCM));
			}

		}
		return resEvento;

	}

	@ApiOperation(value = "obtener url logo", notes = "obtener url logo", response = String.class)
	@RequestMapping(value = "/auditoria/urlLogoEntidad", method = RequestMethod.POST)
	public String obtenerUrlLogoEntidad(@RequestBody final String codDir3) {

		return systemService.obtenerUrlLogoEntidad(codDir3, "ca");

	}

	@ApiOperation(value = "errores por tramite", notes = "errores por tramite", response = ROUTErroresPorTramiteCM.class)
	@RequestMapping(value = "/auditoria/erroresTramiteCM", method = RequestMethod.POST)
	public ROUTErroresPorTramiteCM obtenerErroresPorTramiteCM(@RequestBody final RINEventoAuditoria pFiltros) {
		final ROUTErroresPorTramiteCM resEvento = new ROUTErroresPorTramiteCM();
		final FiltroPaginacion filtroPaginacion = convierteFiltroPaginacion(pFiltros.getPaginacion());
		final FiltroEventoAuditoria filtroBusqueda = convierteFiltroEventoAuditoria(pFiltros.getFiltro());

		if (filtroBusqueda != null && filtroBusqueda.isSoloContar()) {
			resEvento.setNumElementos(restApiInternaService.contarErroresPorTramiteCM(filtroBusqueda));
		} else {
			final List<ErroresPorTramiteCM> listaEventos = restApiInternaService
					.recuperarErroresPorTramiteCM(filtroBusqueda, filtroPaginacion);

			if (listaEventos != null && !listaEventos.isEmpty()) {
				resEvento.setListaErrores(new ArrayList<>());

				for (final ErroresPorTramiteCM errCM : listaEventos) {
					resEvento.getListaErrores().add(convierteErroresPorTramiteCM(errCM));
				}

			}

		}

		return resEvento;

	}

	@ApiOperation(value = "tramites por error", notes = "tramites por error", response = ROUTEventoCM.class)
	@RequestMapping(value = "/auditoria/tramitesErrorCM", method = RequestMethod.POST)
	public ROUTEventoCM obtenerTramitesPorErrorCM(@RequestBody final RINEventoAuditoria pFiltros) {
		final ROUTEventoCM resEvento = new ROUTEventoCM();
		final FiltroPaginacion filtroPaginacion = convierteFiltroPaginacion(pFiltros.getPaginacion());
		final FiltroEventoAuditoria filtroBusqueda = convierteFiltroEventoAuditoria(pFiltros.getFiltro());

		if (filtroBusqueda != null && filtroBusqueda.isSoloContar()) {
			resEvento.setNumElementos(restApiInternaService.contarTramitesPorErrorCM(filtroBusqueda));
		} else {
			final List<EventoCM> listaEventos = restApiInternaService
					.recuperarTramitesPorErrorCM(filtroBusqueda, filtroPaginacion);

			if (listaEventos != null && !listaEventos.isEmpty()) {
				resEvento.setListaEventos(new ArrayList<>());

				for (final EventoCM evCM : listaEventos) {
					resEvento.getListaEventos().add(convierteEventoCM(evCM));
				}

			}

		}

		return resEvento;

	}

	@ApiOperation(value = "tramites por error row expansion", notes = "tramites por error row expansion", response = ROUTErroresPorTramiteCM.class)
	@RequestMapping(value = "/auditoria/tramitesErrorCMRe", method = RequestMethod.POST)
	public ROUTErroresPorTramiteCM obtenerTramitesPorErrorCMRe(@RequestBody final RINEventoAuditoria pFiltros) {
		final ROUTErroresPorTramiteCM resEvento = new ROUTErroresPorTramiteCM();
		final FiltroPaginacion filtroPaginacion = convierteFiltroPaginacion(pFiltros.getPaginacion());
		final FiltroEventoAuditoria filtroBusqueda = convierteFiltroEventoAuditoria(pFiltros.getFiltro());

		if (filtroBusqueda != null && filtroBusqueda.isSoloContar()) {
			resEvento.setNumElementos(restApiInternaService.contarTramitesPorErrorExpansionCM(filtroBusqueda));
		} else {
			final List<ErroresPorTramiteCM> listaEventos = restApiInternaService
					.recuperarTramitesPorErrorCMExpansion(filtroBusqueda, filtroPaginacion);

			if (listaEventos != null && !listaEventos.isEmpty()) {
				resEvento.setListaErrores(new ArrayList<>());

				for (final ErroresPorTramiteCM errCM : listaEventos) {
					resEvento.getListaErrores().add(convierteErroresPorTramiteCM(errCM));
				}

			}

		}

		return resEvento;

	}

	@ApiOperation(value = "formularios incidencia", notes = "formularios incidencia", response = ROUTEventoCM.class)
	@RequestMapping(value = "/auditoria/soporte", method = RequestMethod.POST)
	public ROUTSoporte obtenerFormulariosSoporte(@RequestBody final RINEventoAuditoria pFiltros) {
		final ROUTSoporte resForm = new ROUTSoporte();
		final FiltroPaginacion filtroPaginacion = convierteFiltroPaginacion(pFiltros.getPaginacion());
		final FiltroEventoAuditoria filtroBusqueda = convierteFiltroEventoAuditoria(pFiltros.getFiltro());

		if (filtroBusqueda != null && filtroBusqueda.isSoloContar()) {
			resForm.setNumElementos(restApiInternaService.contarFormularioSoporte(filtroBusqueda));
		} else {
			final List<FormularioSoporte> listaFormularios = restApiInternaService
					.recuperarFormularioSoporte(filtroBusqueda, filtroPaginacion);

			if (listaFormularios != null && !listaFormularios.isEmpty()) {
				resForm.setListaFormularios(new ArrayList<>());

				for (final FormularioSoporte form : listaFormularios) {
					resForm.getListaFormularios().add(convierteSoporte(form));
				}

			}

		}

		return resForm;

	}

	@ApiOperation(value = "listar tipos de problema", notes = "listar tipos de problema", response = String.class, responseContainer = "List")
	@RequestMapping(value = "/auditoria/soporte/listarTiposProblema", method = RequestMethod.GET)
	public List<String> obtenerTiposProblemaSoporte() {
		final List<String> res = restApiInternaService.listarTiposProblema();

		return res;
	}

	@ApiOperation(value = "formularios incidencia update", notes = "formularios incidencia", response = ROUTEventoCM.class)
	@RequestMapping(value = "/auditoria/soporte/update", method = RequestMethod.POST)
	public ROUTSoporte obtenerFormulariosSoporte(@RequestBody final Map<String, Object> params) {
		final ROUTSoporte resForm = new ROUTSoporte();

		if (params != null) {
			restApiInternaService.updateEstadoIncidencia(new Long((Integer) params.get("codigo")),
					TypeSoporteEstado.fromString((String) params.get("estado")), (String) params.get("comentarios"));
		}

		return resForm;

	}

	@ApiOperation(value = "errores por tramite row expansion", notes = "errores por tramite row expansion", response = ROUTEventoCM.class)
	@RequestMapping(value = "/auditoria/erroresTramiteCMRe", method = RequestMethod.POST)
	public ROUTEventoCM obtenerErroresPorTramiteCMRe(@RequestBody final RINEventoAuditoria pFiltros) {
		final ROUTEventoCM resEvento = new ROUTEventoCM();
		final FiltroPaginacion filtroPaginacion = convierteFiltroPaginacion(pFiltros.getPaginacion());
		final FiltroEventoAuditoria filtroBusqueda = convierteFiltroEventoAuditoria(pFiltros.getFiltro());

		if (filtroBusqueda != null && filtroBusqueda.isSoloContar()) {
			resEvento.setNumElementos(restApiInternaService.contarErroresPorTramiteExpansionCM(filtroBusqueda));
		} else {
			final List<EventoCM> listaEventos = restApiInternaService
					.recuperarErroresPorTramiteCMExpansion(filtroBusqueda, filtroPaginacion);

			if (listaEventos != null && !listaEventos.isEmpty()) {
				resEvento.setListaEventos(new ArrayList<>());

				for (final EventoCM evCM : listaEventos) {
					resEvento.getListaEventos().add(convierteEventoCM(evCM));
				}

			}

		}

		return resEvento;

	}

	@ApiOperation(value = "errores por tramite row expansion", notes = "errores por tramite row expansion", response = ROUTEventoCM.class)
	@RequestMapping(value = "/auditoria/erroresPlataformaCM", method = RequestMethod.POST)
	public ROUTEventoCM obtenerErroresPlataformaCM(@RequestBody final RINEventoAuditoria pFiltros) {
		final ROUTEventoCM resEvento = new ROUTEventoCM();
		final FiltroPaginacion filtroPaginacion = convierteFiltroPaginacion(pFiltros.getPaginacion());
		final FiltroEventoAuditoria filtroBusqueda = convierteFiltroEventoAuditoria(pFiltros.getFiltro());

		if (filtroBusqueda != null && filtroBusqueda.isSoloContar()) {
			resEvento.setNumElementos(restApiInternaService.contarErroresPlataformaCM(filtroBusqueda));
		} else {
			final List<EventoCM> listaEventos = restApiInternaService.recuperarErroresPlataformaCM(filtroBusqueda,
					filtroPaginacion);

			if (listaEventos != null && !listaEventos.isEmpty()) {
				resEvento.setListaEventos(new ArrayList<>());

				for (final EventoCM evCM : listaEventos) {
					resEvento.getListaEventos().add(convierteEventoCM(evCM));
				}

			}

		}

		return resEvento;

	}

	@ApiOperation(value = "Suma de errores de plataforma", notes = "Suma total de concurrencias de errores de plataforma")
	@RequestMapping(value = "/auditoria/sumarErroresPlataformaCM", method = RequestMethod.POST)
	public Long sumarErroresPlataformaCM(@RequestBody final RINEventoAuditoria pFiltros) {
		final FiltroEventoAuditoria filtroBusqueda = convierteFiltroEventoAuditoria(pFiltros.getFiltro());
		return restApiInternaService.sumarErroresPlataformaCM(filtroBusqueda);
	}

	@ApiOperation(value = "Auditoría de eventos", notes = "Auditoría de eventos", response = ROUTEventoAuditoria.class)
	@RequestMapping(value = "/auditoria/evento", method = RequestMethod.POST)
	public ROUTEventoAuditoria obtenerAuditoriaEvento(@RequestBody final RINEventoAuditoria pFiltros) {
		final ROUTEventoAuditoria resEvento = new ROUTEventoAuditoria();

		final FiltroPaginacion filtroPaginacion = convierteFiltroPaginacion(pFiltros.getPaginacion());
		final FiltroEventoAuditoria filtroBusqueda = convierteFiltroEventoAuditoria(pFiltros.getFiltro());

		if (filtroBusqueda != null && filtroBusqueda.isSoloContar()) {
			resEvento.setNumElementos(restApiInternaService.contarLogSesionTramitacionArea(filtroBusqueda));
		} else {
			final List<EventoAuditoriaTramitacion> listaEventos = restApiInternaService
					.recuperarLogSesionTramitacionArea(filtroBusqueda, filtroPaginacion);

			if (listaEventos != null && !listaEventos.isEmpty()) {
				resEvento.setListaEventos(new ArrayList<>());

				for (final EventoAuditoriaTramitacion eventoAuditoria : listaEventos) {
					resEvento.getListaEventos().add(convierteEventoAuditoria(eventoAuditoria));
				}

			}

		}

		return resEvento;
	}

	@ApiOperation(value = "Auditoría de perdida de clave", notes = "Auditoría de perdida de clave", response = ROUTPerdidaClave.class)
	@RequestMapping(value = "/auditoria/clave", method = RequestMethod.POST)
	public ROUTPerdidaClave obtenerClaveTramitacion(@RequestBody final RFiltroPerdidaClave pRFiltroBusqueda) {
		ROUTPerdidaClave resClavePerdida = null;

		final FiltroPerdidaClave filtro = convierteFiltroPerdidaClave(pRFiltroBusqueda);

		final OUTPerdidaClave resultadoClave = restApiInternaService.recuperarClaveTramitacionArea(filtro);

		if (resultadoClave != null) {
			resClavePerdida = new ROUTPerdidaClave();

			resClavePerdida.setResultado(resultadoClave.getResultado());

			if (resultadoClave.getResultado() == 1 && resultadoClave.getListaClaves() != null
					&& !resultadoClave.getListaClaves().isEmpty()) {
				resClavePerdida.setListaClaves(new ArrayList<>());
				for (final PerdidaClave clave : resultadoClave.getListaClaves()) {
					resClavePerdida.getListaClaves().add(conviertePerdidaClave(clave));
				}
			}

		}

		return resClavePerdida;
	}

	@ApiOperation(value = "Recuperar fichero", notes = "Solicita recuperación de un fichero de una sesión de tramitación", response = RFichero.class)
	@RequestMapping(value = "/auditoria/fichero/{idFichero}/{clave}", method = RequestMethod.GET)
	public RFichero obtenerAuditoriaFichero(@PathVariable("idFichero") final Long pIdFichero,
			@PathVariable("clave") final String pClave) {
		RFichero rFichero = null;
		final FicheroAuditoria fichero = restApiInternaService.recuperarFichero(pIdFichero, pClave);

		if (fichero != null) {
			rFichero = new RFichero();
			rFichero.setNombre(fichero.getNombre());
			rFichero.setContenido(Base64.encodeBase64String(fichero.getContenido()));
		}

		return rFichero;

	}

	@ApiOperation(value = "Auditoría de pago", notes = "Auditoría de pago", response = ROUTPagoAuditoria.class)
	@RequestMapping(value = "/auditoria/pago", method = RequestMethod.POST)
	public ROUTPagoAuditoria obtenerAuditoriaPago(@RequestBody final RINPagoAuditoria pFiltros) {
		final ROUTPagoAuditoria resPago = new ROUTPagoAuditoria();

		final FiltroPaginacion filtroPaginacion = convierteFiltroPaginacion(pFiltros.getPaginacion());
		final FiltroPagoAuditoria filtroBusqueda = convierteFiltroPagoAuditoriaBusqueda(pFiltros.getFiltro());

		if (filtroBusqueda != null && filtroBusqueda.isSoloContar()) {
			resPago.setNumElementos(restApiInternaService.contarPagosArea(filtroBusqueda));
		} else {
			final List<PagoAuditoria> listaPagos = restApiInternaService.recuperarPagosArea(filtroBusqueda,
					filtroPaginacion);

			if (listaPagos != null && !listaPagos.isEmpty()) {
				resPago.setListaPagos(new ArrayList<>());

				for (final PagoAuditoria pagoAuditoria : listaPagos) {
					resPago.getListaPagos().add(conviertePagoAuditoria(pagoAuditoria));
				}

			}

		}

		return resPago;
	}

	@ApiOperation(value = "Recuperar detalle pago", notes = "Solicita detalle de un pago.", response = RDetallePagoAuditoria.class)
	@RequestMapping(value = "/auditoria/pago/{id}", method = RequestMethod.GET)
	public RDetallePagoAuditoria obtenerAuditoriaDetallePago(@PathVariable("id") final Long pIdPago) {
		final DetallePagoAuditoria detallePago = restApiInternaService.recuperarDetallePago(pIdPago);
		return convierteDetallePago(detallePago);
	}

	@ApiOperation(value = "Auditoría de tramite", notes = "Auditoría de tramite", response = ROUTTramiteAuditoria.class)
	@RequestMapping(value = "/auditoria/tramite", method = RequestMethod.POST)
	public ROUTTramiteAuditoria obtenerAuditoriaTramite(@RequestBody final RINTramiteAuditoria pFiltros) {
		final ROUTTramiteAuditoria resTramite = new ROUTTramiteAuditoria();

		final FiltroPaginacion filtroPaginacion = convierteFiltroPaginacion(pFiltros.getPaginacion());
		final FiltroPersistenciaAuditoria filtroBusqueda = convierteFiltroPersistenciaAuditoria(pFiltros.getFiltro());

		if (filtroBusqueda != null && filtroBusqueda.isSoloContar()) {
			resTramite.setNumElementos(restApiInternaService.contarPersistenciaArea(filtroBusqueda));
		} else {
			final List<PersistenciaAuditoria> listaPersistencia = restApiInternaService
					.recuperarPersistenciaArea(filtroBusqueda, filtroPaginacion);

			if (listaPersistencia != null && !listaPersistencia.isEmpty()) {
				resTramite.setListaPersistencia(new ArrayList<>());
				for (final PersistenciaAuditoria persistenciaAuditoria : listaPersistencia) {
					resTramite.getListaPersistencia().add(conviertePersistenciaAuditoria(persistenciaAuditoria));
				}

			}

		}

		return resTramite;
	}

	@ApiOperation(value = "Recuperar ficheros de tramite", notes = "Recuperar ficheros de tramite.", response = RFicheroPersistenciaAuditoria.class, responseContainer = "List")
	@RequestMapping(value = "/auditoria/tramite/{id}", method = RequestMethod.GET)
	public List<RFicheroPersistenciaAuditoria> obtenerAuditoriaTramiteFicheros(
			@PathVariable("id") final Long pIdTramite) {
		List<RFicheroPersistenciaAuditoria> resultado = null;
		final List<FicheroPersistenciaAuditoria> listaFicheros = restApiInternaService
				.recuperarPersistenciaFicheros(pIdTramite);

		if (listaFicheros != null && !listaFicheros.isEmpty()) {
			resultado = new ArrayList<>();

			for (final FicheroPersistenciaAuditoria fichero : listaFicheros) {
				resultado.add(convierteFicheroPersistenciaAuditoria(fichero));
			}
		}

		return resultado;
	}

	@ApiOperation(value = "listar tipos errores auditoria", notes = "listar tipos errores auditoria", response = String.class, responseContainer = "List")
	@RequestMapping(value = "/auditoria/listarTiposError", method = RequestMethod.POST)
	public List<String> obtenerTiposError(@RequestBody Map<String, Object> params) {
	    boolean eventoPlataforma = params.get("eventoPlataforma") != null && (boolean) params.get("eventoPlataforma");

	    FiltroEventoAuditoria filtro = mapearFiltro(params);

	    return restApiInternaService.listarTiposErrorAuditoria(eventoPlataforma, filtro);
	}

	@ApiOperation(value = "listar valores de filtro de evento", notes = "devuelve códigos de error, claves o valores de propiedades de un tipo de evento", response = String.class, responseContainer = "List")
	@RequestMapping(value = "/auditoria/listarValoresFiltro", method = RequestMethod.POST)
	public List<String> listarValoresFiltro(@RequestBody Map<String, Object> params) {
	    String tipoEvento = (String) params.get("tipoEvento");
	    TypeDatoFiltroEvento tipoDato = TypeDatoFiltroEvento.valueOf((String) params.get("tipoDato"));
	    String clavePropiedad = (String) params.get("clavePropiedad");

	    FiltroEventoAuditoria filtro = mapearFiltro(params);

	    return restApiInternaService.listarValoresFiltroEvento(tipoEvento, tipoDato, clavePropiedad, filtro);
	}

	/**
	 * Reconstruye el filtro de forma manual y segura.
	 */
	private FiltroEventoAuditoria mapearFiltro(Map<String, Object> params) {
	    FiltroEventoAuditoria f = new FiltroEventoAuditoria();
	    if (params == null) return f;

	    f.setNif((String) params.get("f_nif"));
	    f.setIdSesionTramitacion((String) params.get("f_sesion"));
	    f.setNombre((String) params.get("f_nombre"));
	    f.setIdTramite((String) params.get("f_idTra"));
	    f.setCodSia((String) params.get("f_sia"));
	    f.setIdProcedimientoCP((String) params.get("f_proc"));
	    f.setErrorPlataforma(Boolean.TRUE.equals(params.get("f_errorPlataforma")));
	    if (params.get("f_iniciadoPor") instanceof String) {
	    	try {
	    		f.setIniciadoPor(TypeIniciadoPor.valueOf((String) params.get("f_iniciadoPor")));
	    	} catch (IllegalArgumentException e) {
	    		// Ignoramos valores no reconocidos
	    	}
	    }

	    // Control de nulidad para evitar Error 500
	    if (params.get("f_ver") != null) {
	        try {
	            f.setVersionTramite(((Number) params.get("f_ver")).intValue());
	        } catch (Exception e) { /* Ignorar si no es un número */ }
	    }

	    // Control de nulidad para las áreas
	    if (params.get("f_areas") instanceof List) {
	        f.setListaAreas((List<String>) params.get("f_areas"));
	    }

	    // Fechas
	    if (params.get("f_fDesde") != null) f.setFechaDesde(new Date(((Number) params.get("f_fDesde")).longValue()));
	    if (params.get("f_fHasta") != null) f.setFechaHasta(new Date(((Number) params.get("f_fHasta")).longValue()));

	    // Filtro de evento avanzado
	    if (params.get("f_eventoAvanzado") instanceof Map) {
	        f.setFiltroEventoAvanzado(mapearFiltroEventoAvanzado((Map<String, Object>) params.get("f_eventoAvanzado")));
	    }

	    return f;
	}

	/**
	 * Reconstruye el filtro de evento avanzado a partir del mapa recibido.
	 */
	private FiltroEventoAvanzado mapearFiltroEventoAvanzado(Map<String, Object> params) {
	    FiltroEventoAvanzado ea = new FiltroEventoAvanzado();

	    if (params.get("tipoEvento") instanceof String) {
	        ea.setTipoEvento(TypeEvento.valueOf((String) params.get("tipoEvento")));
	    }

	    if (params.get("codigosError") instanceof List) {
	        ea.setCodigosError((List<String>) params.get("codigosError"));
	    }

	    if (params.get("propiedades") instanceof Map) {
	        Map<String, String> propiedades = new LinkedHashMap<String, String>();
	        for (Map.Entry<?, ?> entrada : ((Map<?, ?>) params.get("propiedades")).entrySet()) {
	            if (entrada.getKey() != null && entrada.getValue() != null) {
	                propiedades.put(String.valueOf(entrada.getKey()), String.valueOf(entrada.getValue()));
	            }
	        }
	        ea.setPropiedades(propiedades);
	    }

	    ea.setTraza(textoNoVacio((String) params.get("traza")));
	    ea.setDescripcion(textoNoVacio((String) params.get("descripcion")));

	    return ea;
	}

	private String textoNoVacio(String texto) {
	    return texto == null || texto.trim().isEmpty() ? null : texto.trim();
	}

	/**
	 * Convierte detalle pago.
	 *
	 * @param pDetallePago detalle pago
	 * @return detalle pago auditoria
	 */
	private RDetallePagoAuditoria convierteDetallePago(final DetallePagoAuditoria pDetallePago) {
		RDetallePagoAuditoria rDetalle = null;

		if (pDetallePago != null) {

			rDetalle = new RDetallePagoAuditoria();

			if (pDetallePago.getDatos() != null) {
				final RDatosSesionPago rDatos = new RDatosSesionPago();
				rDatos.setPasarelaId(pDetallePago.getDatos().getPasarelaId());
				rDatos.setEntidadId(pDetallePago.getDatos().getEntidadId());
				rDatos.setOrganismoId(pDetallePago.getDatos().getOrganismoId());
				rDatos.setSimulado(pDetallePago.getDatos().isSimulado());
				rDatos.setIdentificadorPago(pDetallePago.getDatos().getIdentificadorPago());
				rDatos.setPresentacion(pDetallePago.getDatos().getPresentacion().toString());
				rDatos.setFechaPago(pDetallePago.getDatos().getFechaPago());
				rDatos.setLocalizador(pDetallePago.getDatos().getLocalizador());
				rDatos.setIdioma(pDetallePago.getDatos().getIdioma());
				rDatos.setSujetoPasivoNif(pDetallePago.getDatos().getSujetoPasivo().getNif());
				rDatos.setSujetoPasivoNombre(pDetallePago.getDatos().getSujetoPasivo().getNombre());
				rDatos.setModelo(pDetallePago.getDatos().getModelo());
				rDatos.setConcepto(pDetallePago.getDatos().getConcepto());
				rDatos.setTasaId(pDetallePago.getDatos().getTasaId());
				rDatos.setImporte(pDetallePago.getDatos().getImporte());
				rDatos.setMultiplicador(pDetallePago.getDatos().getMultiplicador());
				rDatos.setDetallePago(pDetallePago.getDatos().getDetallePago());
				rDetalle.setDatos(rDatos);
			}

			if (pDetallePago.getVerificacion() != null) {
				final RVerificacionPago rVerificacion = new RVerificacionPago();

				rVerificacion.setVerificado(pDetallePago.getVerificacion().isVerificado());
				rVerificacion.setPagado(pDetallePago.getVerificacion().isPagado());
				rVerificacion.setCodigoError(pDetallePago.getVerificacion().getCodigoError());
				rVerificacion.setMensajeError(pDetallePago.getVerificacion().getMensajeError());
				rVerificacion.setFechaPago(pDetallePago.getVerificacion().getFechaPago());
				rVerificacion.setLocalizador(pDetallePago.getVerificacion().getLocalizador());
				rVerificacion.setJustificantePDF(
						Base64.encodeBase64String(pDetallePago.getVerificacion().getJustificantePDF()));

				rDetalle.setVerificacion(rVerificacion);
			}

		}

		return rDetalle;
	}

	/**
	 * Convierte filtro auditoria busqueda.
	 *
	 * @param pRFiltro filtro
	 * @return FiltroAuditoriaTramitacion
	 */
	private FiltroEventoAuditoria convierteFiltroEventoAuditoria(final RFiltroEventoAuditoria pRFiltro) {
		FiltroEventoAuditoria filtro = null;

		if (pRFiltro != null) {

			filtro = new FiltroEventoAuditoria();

			filtro.setListaAreas(pRFiltro.getListaAreas());
			filtro.setIdSesionTramitacion(pRFiltro.getIdSesionTramitacion());
			filtro.setNif(pRFiltro.getNif());
			filtro.setNombre(pRFiltro.getNombre());
			filtro.setTlf(pRFiltro.getTlf());
			filtro.setEmail(pRFiltro.getEmail());
			filtro.setFechaDesde(pRFiltro.getFechaDesde());
			filtro.setFechaHasta(pRFiltro.getFechaHasta());
			filtro.setCodSia(pRFiltro.getCodSia());
			filtro.setExcepcion(pRFiltro.getExcepcion());
			filtro.setEstado(pRFiltro.getEstado());
			filtro.setComent(pRFiltro.getComent());
			if (pRFiltro.getEvento() != null) {
				filtro.setEvento(TypeEvento.valueOf(pRFiltro.getEvento()));
			}

			if (pRFiltro.getTiposEventos() != null && !pRFiltro.getTiposEventos().isEmpty()) {
				filtro.setTiposEventos(new ArrayList<>());

				for(final String tipoEvento : pRFiltro.getTiposEventos()){

					TypeEvento typeEvento = TypeEvento.fromString(tipoEvento);
					if(typeEvento != null) {
						filtro.getTiposEventos().add(typeEvento);
					}
				}
			}

			if(pRFiltro.getIniciadoPor() != null) {
				filtro.setIniciadoPor(TypeIniciadoPor.valueOf(pRFiltro.getIniciadoPor()));
			}

			filtro.setIdTramite(pRFiltro.getIdTramite());
			filtro.setVersionTramite(pRFiltro.getVersionTramite());
			filtro.setIdProcedimientoCP(pRFiltro.getIdProcedimientoCP());
			filtro.setIdProcedimientoSIA(pRFiltro.getIdProcedimientoSIA());

			filtro.setErrorPlataforma(pRFiltro.isErrorPlataforma());
			filtro.setSoloContar(pRFiltro.isSoloContar());

			filtro.setSortField(pRFiltro.getSortField());
			filtro.setSortOrder(pRFiltro.getSortOrder());

			filtro.setClasificacionSeleccionada(pRFiltro.getClasificacionSeleccionada());
			filtro.setErrorTipo(pRFiltro.getErrorTipo());

			if (pRFiltro.getRolAcceso() != null) {
				filtro.setRolAcceso(pRFiltro.getRolAcceso());
			}

			filtro.setNumRegistro(pRFiltro.getNumRegistro());

			if (pRFiltro.getFiltroEventoAvanzado() != null) {
				filtro.setFiltroEventoAvanzado(mapearFiltroEventoAvanzado(pRFiltro.getFiltroEventoAvanzado()));
			}
		}

		return filtro;

	}

	/**
	 * Convierte filtro paginacion.
	 *
	 * @param pRFiltro filtro
	 * @return FiltroPaginacion
	 */
	private FiltroPaginacion convierteFiltroPaginacion(final RFiltroPaginacion pRFiltro) {
		FiltroPaginacion filtro = null;

		if (pRFiltro != null) {

			filtro = new FiltroPaginacion();

			filtro.setFirst(pRFiltro.getFirst());
			filtro.setPageSize(pRFiltro.getPageSize());
		}

		return filtro;

	}

	/**
	 * Convierte evento auditoria.
	 *
	 * @param pEventoAuditoria evento auditoria
	 * @return REventoAuditoria
	 */
	private REventoAuditoria convierteEventoAuditoria(final EventoAuditoriaTramitacion pEventoAuditoria) {
		REventoAuditoria rEvento = null;

		if (pEventoAuditoria != null) {
			rEvento = new REventoAuditoria();

			rEvento.setId(pEventoAuditoria.getId());
			rEvento.setIdSesionTramitacion(pEventoAuditoria.getIdSesionTramitacion());

			if (pEventoAuditoria.getTipoEvento() != null) {
				rEvento.setTipoEvento(pEventoAuditoria.getTipoEvento().toString());
			}

			rEvento.setFecha(pEventoAuditoria.getFecha());
			rEvento.setNif(pEventoAuditoria.getNif());
			rEvento.setNombre(pEventoAuditoria.getNombre());
			rEvento.setApellido1(pEventoAuditoria.getApellido1());
			rEvento.setApellido2(pEventoAuditoria.getApellido2());
			rEvento.setIdTramite(pEventoAuditoria.getIdTramite());
			rEvento.setVersionTramite(pEventoAuditoria.getVersionTramite());
			rEvento.setIdProcedimientoCP(pEventoAuditoria.getIdProcedimientoCP());
			rEvento.setIdProcedimientoSIA(pEventoAuditoria.getIdProcedimientoSIA());
			rEvento.setCodigoError(pEventoAuditoria.getCodigoError());
			rEvento.setDescripcion(pEventoAuditoria.getDescripcion());
			rEvento.setResultado(pEventoAuditoria.getResultado());
			rEvento.setTrazaError(pEventoAuditoria.getTrazaError());
			rEvento.setDescripcionTramite(pEventoAuditoria.getDescripcionTramite());
			if (pEventoAuditoria.getPropiedadesEvento() != null) {
				try {
					rEvento.setDetalle(JSONUtil.toJSON(pEventoAuditoria.getPropiedadesEvento()));
				} catch (final JSONUtilException e) {
					throw new ErrorJsonException(e);
				}
			}

			if(pEventoAuditoria.getFuncionarioHabilitado() != null){

				RFuncionarioHabilitadoInfo funcionarioHabilitado = new RFuncionarioHabilitadoInfo();

				FuncionarioHabilitado fh = pEventoAuditoria.getFuncionarioHabilitado();
				funcionarioHabilitado.setNif(fh.getNif());
				funcionarioHabilitado.setNombre(fh.getNombre());
				funcionarioHabilitado.setApellido1(fh.getApellido1());
				funcionarioHabilitado.setApellido2(fh.getApellido2());

				rEvento.setFuncionarioHabilitado(funcionarioHabilitado);
			}
		}

		return rEvento;
	}

	/**
	 * Convierte evento cuadro mando.
	 *
	 * @param pEventoAuditoria EventoCM
	 * @return REventoCM
	 */
	private REventoCM convierteEventoCM(final EventoCM pEventoCM) {
		REventoCM rEvento = null;

		if (pEventoCM != null) {

			rEvento = new REventoCM();

			rEvento.setTipoEvento(pEventoCM.getTipoEvento());
			rEvento.setConcurrencias(pEventoCM.getConcurrencias());
			rEvento.setPorc(pEventoCM.getPorc());

		}

		return rEvento;

	}

	/**
	 * Convierte error por tramite cuadro mando.
	 *
	 * @param pEventoAuditoria EventoCM
	 * @return REventoCM
	 */
	private RErroresPorTramiteCM convierteErroresPorTramiteCM(final ErroresPorTramiteCM pEventoCM) {
		RErroresPorTramiteCM rEvento = null;

		if (pEventoCM != null) {

			rEvento = new RErroresPorTramiteCM();

			rEvento.setIdTramite(pEventoCM.getIdTramite());
			rEvento.setVersion(pEventoCM.getVersion());
			rEvento.setNumeroErrores(pEventoCM.getNumeroErrores());
			rEvento.setSesionesIniciadas(pEventoCM.getSesionesIniciadas());
			rEvento.setSesionesFinalizadas(pEventoCM.getSesionesFinalizadas());
			rEvento.setSesionesInacabadas(pEventoCM.getSesionesInacabadas());
			rEvento.setPorcentage(pEventoCM.getPorcentage());

		}

		return rEvento;

	}

	/**
	 * Convierte formulario soporte
	 *
	 * @param pEventoAuditoria EventoCM
	 * @return REventoCM
	 */
	private RSoporte convierteSoporte(final FormularioSoporte pForm) {
		RSoporte rForm = null;

		if (pForm != null) {

			rForm = new RSoporte();

			rForm.setCodigo(pForm.getCodigo());
			rForm.setIdTramite(pForm.getIdTramite());
			rForm.setVersion(pForm.getVersion());
			rForm.setFechaCreacion(pForm.getFechaCreacion());
			rForm.setSesionTramitacion(pForm.getSesionTramitacion());
			rForm.setNif(pForm.getNif());
			rForm.setNombre(pForm.getNombre());
			rForm.setTelefono(pForm.getTelefono());
			rForm.setEmail(pForm.getEmail());
			rForm.setHorario(pForm.getHorario());
			rForm.setTipoProblema(pForm.getTipoProblemaDesc());
			rForm.setDescripcionProblema(pForm.getDescripcionProblema());
			rForm.setNombreFichero(pForm.getNombreFichero());
			rForm.setDatosFichero(pForm.getDatosFichero());
			rForm.setEstado(pForm.getEstado());
			rForm.setComentario(pForm.getComentario());
		}

		return rForm;

	}

	/**
	 * Convierte formulario soporte
	 *
	 * @param pEventoAuditoria EventoCM
	 * @return REventoCM
	 */
	private FormularioSoporte convierteRSoporte(final RSoporte rsoporte) {
		FormularioSoporte form = null;

		if (rsoporte != null) {

			form = new FormularioSoporte();

			form.setCodigo(rsoporte.getCodigo());
			form.setIdTramite(rsoporte.getIdTramite());
			form.setVersion(rsoporte.getVersion());
			form.setFechaCreacion(rsoporte.getFechaCreacion());
			form.setSesionTramitacion(rsoporte.getSesionTramitacion());
			form.setNif(rsoporte.getNif());
			form.setNombre(rsoporte.getNombre());
			form.setTelefono(rsoporte.getTelefono());
			form.setEmail(rsoporte.getEmail());
			form.setHorario(rsoporte.getHorario());
			form.setTipoProblema(rsoporte.getTipoProblema());
			form.setDescripcionProblema(rsoporte.getDescripcionProblema());
			form.setNombreFichero(rsoporte.getNombreFichero());
			form.setDatosFichero(rsoporte.getDatosFichero());
			form.setEstado(rsoporte.getEstado());
			form.setComentario(rsoporte.getComentario());
		}

		return form;

	}

	/**
	 * Convierte filtro tramite busqueda.
	 *
	 * @param pRFiltro filtro
	 * @return FiltroPerdidaClave
	 */
	private FiltroPerdidaClave convierteFiltroPerdidaClave(final RFiltroPerdidaClave pRFiltro) {

		FiltroPerdidaClave filtro = null;
		if (pRFiltro != null) {

			filtro = new FiltroPerdidaClave();

			filtro.setListaAreas(pRFiltro.getListaAreas());
			filtro.setDatoFormulario(pRFiltro.getDatoFormulario());
			filtro.setFechaDesde(pRFiltro.getFechaDesde());
			filtro.setFechaHasta(pRFiltro.getFechaHasta());
			filtro.setIdTramite(pRFiltro.getIdTramite());
			filtro.setVersionTramite(pRFiltro.getVersionTramite());
			filtro.setIdProcedimientoCP(pRFiltro.getIdProcedimientoCP());
		}
		return filtro;
	}

	/**
	 * Convierte perdida clave.
	 *
	 * @param pPerdidaClave perdida clave
	 * @return RPerdidaClave
	 */
	private RPerdidaClave conviertePerdidaClave(final PerdidaClave pPerdidaClave) {
		RPerdidaClave rClave = null;

		if (pPerdidaClave != null) {

			rClave = new RPerdidaClave();

			rClave.setIdSesionTramitacion(pPerdidaClave.getIdSesionTramitacion());
			rClave.setFecha(pPerdidaClave.getFecha());
			rClave.setIdTramite(pPerdidaClave.getIdTramite());
			rClave.setVersionTramite(pPerdidaClave.getVersionTramite());
			rClave.setIdProcedimientoCP(pPerdidaClave.getIdProcedimientoCP());
		}
		return rClave;
	}

	/**
	 * Calcula url recurso publico.
	 *
	 * @param urlResources    url recurso
	 * @param resourcePublico recurso publico (empezando con / )
	 * @return url
	 */
	private static String obtenerUrlPublica(final String urlResources, String resourcePublico) {
		String url = "";
		if (resourcePublico != null && !resourcePublico.isEmpty()) {
			// Eliminamos de la ruta el directorio publico
			final String directorioPublico = "/publico/";
			if (resourcePublico.startsWith(directorioPublico)) {
				resourcePublico = resourcePublico.substring(directorioPublico.length() - 1);
			}
			// Concatenamos
			url = urlResources + resourcePublico;
		}
		return url;
	}

	/**
	 * Convierte filtro auditoria busqueda.
	 *
	 * @param pRFiltro filtro
	 * @return FiltroAuditoriaTramitacion
	 */
	private FiltroPagoAuditoria convierteFiltroPagoAuditoriaBusqueda(final RFiltroPagoAuditoria pRFiltro) {
		FiltroPagoAuditoria filtro = null;

		if (pRFiltro != null) {

			filtro = new FiltroPagoAuditoria();

			filtro.setListaAreas(pRFiltro.getListaAreas());
			filtro.setIdSesionTramitacion(pRFiltro.getIdSesionTramitacion());
			filtro.setNif(pRFiltro.getNif());
			filtro.setMostrarErrores(pRFiltro.isMostrarErrores());
			filtro.setFechaDesde(pRFiltro.getFechaDesde());
			filtro.setFechaHasta(pRFiltro.getFechaHasta());

			if (pRFiltro.getAcceso() != null) {
				filtro.setAcceso(TypeAutenticacion.valueOf(pRFiltro.getAcceso()));
			}

			filtro.setSoloContar(pRFiltro.isSoloContar());

			filtro.setSortField(pRFiltro.getSortField());
			filtro.setSortOrder(pRFiltro.getSortOrder());
		}

		return filtro;

	}

	/**
	 * Convierte pago auditoria.
	 *
	 * @param pPagoAuditoria pago auditoria
	 * @return RPagoAuditoria
	 */
	private RPagoAuditoria conviertePagoAuditoria(final PagoAuditoria pPagoAuditoria) {
		RPagoAuditoria rPago = null;

		if (pPagoAuditoria != null) {

			rPago = new RPagoAuditoria();

			rPago.setIdSesionTramitacion(pPagoAuditoria.getIdSesionTramitacion());
			rPago.setFecha(pPagoAuditoria.getFecha());
			rPago.setIdTramite(pPagoAuditoria.getIdTramite());
			rPago.setVersionTramite(pPagoAuditoria.getVersionTramite());
			rPago.setFichero(pPagoAuditoria.getFichero());
			rPago.setFicheroClave(pPagoAuditoria.getFicheroClave());
			rPago.setCodigoPago(pPagoAuditoria.getCodigoPago());
			rPago.setEstado(pPagoAuditoria.getEstado());
			rPago.setIdentificador(pPagoAuditoria.getIdentificador());
			rPago.setPresentacion(pPagoAuditoria.getPresentacion());
			rPago.setPasarelaId(pPagoAuditoria.getPasarelaId());
			rPago.setImporte(pPagoAuditoria.getImporte());
			rPago.setTasaId(pPagoAuditoria.getTasaId());
			rPago.setLocalizador(pPagoAuditoria.getLocalizador());
			rPago.setFechaPago(pPagoAuditoria.getFechaPago());
			rPago.setPagoEstadoIncorrecto(pPagoAuditoria.getPagoEstadoIncorrecto());
			rPago.setMensajeError(pPagoAuditoria.getMensajeError());
		}

		return rPago;
	}

	/**
	 * Convierte filtro auditoria busqueda.
	 *
	 * @param pRFiltro filtro
	 * @return FiltroAuditoriaTramitacion
	 */
	private FiltroPersistenciaAuditoria convierteFiltroPersistenciaAuditoria(
			final RFiltroPersistenciaAuditoria pRFiltro) {
		FiltroPersistenciaAuditoria filtro = null;

		if (pRFiltro != null) {

			filtro = new FiltroPersistenciaAuditoria();

			filtro.setListaAreas(pRFiltro.getListaAreas());
			filtro.setIdSesionTramitacion(pRFiltro.getIdSesionTramitacion());
			filtro.setNif(pRFiltro.getNif());
			filtro.setFechaDesde(pRFiltro.getFechaDesde());
			filtro.setFechaHasta(pRFiltro.getFechaHasta());

			if (pRFiltro.getTipoTramitePersistencia() != null) {
				filtro.setTipoTramitePersistencia(
						TypeTramitePersistencia.fromString(pRFiltro.getTipoTramitePersistencia()));
			}

			filtro.setIdTramite(pRFiltro.getIdTramite());
			filtro.setVersionTramite(pRFiltro.getVersionTramite());
			filtro.setIdProcedimientoCP(pRFiltro.getIdProcedimientoCP());
			filtro.setIdProcedimientoSIA(pRFiltro.getIdProcedimientoSIA());

			filtro.setSoloContar(pRFiltro.isSoloContar());
			filtro.setMostrarCaducados(pRFiltro.isMostrarCaducados());

			filtro.setSortField(pRFiltro.getSortField());
			filtro.setSortOrder(pRFiltro.getSortOrder());
		}

		return filtro;

	}

	/**
	 * Convierte persistencia auditoria.
	 *
	 * @param pPersistenciaAuditoria persistencia auditoria
	 * @return RPersistenciaAuditoria
	 */
	private RPersistenciaAuditoria conviertePersistenciaAuditoria(final PersistenciaAuditoria pPersistenciaAuditoria) {
		RPersistenciaAuditoria rPersistencia = null;

		if (pPersistenciaAuditoria != null) {

			rPersistencia = new RPersistenciaAuditoria();

			rPersistencia.setId(pPersistenciaAuditoria.getId());
			rPersistencia.setIdSesionTramitacion(pPersistenciaAuditoria.getIdSesionTramitacion());
			rPersistencia.setIdTramite(pPersistenciaAuditoria.getIdTramite());
			rPersistencia.setVersionTramite(pPersistenciaAuditoria.getVersionTramite());
			rPersistencia.setIdProcedimientoCP(pPersistenciaAuditoria.getIdProcedimientoCP());
			rPersistencia.setNif(pPersistenciaAuditoria.getNif());
			rPersistencia.setNombre(pPersistenciaAuditoria.getNombre());
			rPersistencia.setApellido1(pPersistenciaAuditoria.getApellido1());
			rPersistencia.setApellido2(pPersistenciaAuditoria.getApellido2());
			rPersistencia.setFechaInicio(pPersistenciaAuditoria.getFechaInicio());
			rPersistencia.setEstado(pPersistenciaAuditoria.getEstado().toString());
			rPersistencia.setCancelado(pPersistenciaAuditoria.isCancelado());
			rPersistencia.setFechaCaducidad(pPersistenciaAuditoria.getFechaCaducidad());
			rPersistencia.setPurgar(pPersistenciaAuditoria.isPurgar());
			rPersistencia.setFechaPurgado(pPersistenciaAuditoria.getFechaPurgado());
			rPersistencia.setPurgado(pPersistenciaAuditoria.isPurgado());
			rPersistencia.setDescripcionTramite(pPersistenciaAuditoria.getDescripcionTramite());
			rPersistencia.setFechaUltimoAcceso(pPersistenciaAuditoria.getFechaUltimoAcceso());
			rPersistencia.setFechaFin(pPersistenciaAuditoria.getFechaFin());
			rPersistencia.setPersistente(pPersistenciaAuditoria.isPersistente());
			rPersistencia.setUrlInicio(pPersistenciaAuditoria.getUrlInicio());
		}

		return rPersistencia;
	}

	/**
	 * Convierte fichero persistencia auditoria.
	 *
	 * @param pFichero fichero
	 * @return RFicheroPersistenciaAuditoria
	 */
	private RFicheroPersistenciaAuditoria convierteFicheroPersistenciaAuditoria(
			final FicheroPersistenciaAuditoria pFichero) {
		RFicheroPersistenciaAuditoria rFichero = null;

		if (pFichero != null) {

			rFichero = new RFicheroPersistenciaAuditoria();
			rFichero.setIdentificadorPaso(pFichero.getIdentificadorPaso());
			rFichero.setTipoPaso(pFichero.getTipoPaso());
			rFichero.setNombre(pFichero.getNombre());
			rFichero.setCodigo(pFichero.getCodigo());
			rFichero.setClave(pFichero.getClave());
			rFichero.setTipo(pFichero.getTipo());

		}

		return rFichero;
	}

}
