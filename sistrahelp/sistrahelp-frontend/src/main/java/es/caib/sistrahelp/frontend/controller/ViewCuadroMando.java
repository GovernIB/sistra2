package es.caib.sistrahelp.frontend.controller;

import java.io.FileInputStream;
import java.io.IOException;
import java.text.DateFormat;
import java.text.DecimalFormat;
import java.text.SimpleDateFormat;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Properties;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import javax.faces.bean.ManagedBean;
import javax.faces.bean.ViewScoped;
import javax.inject.Inject;
import org.apache.commons.lang3.StringUtils;
import org.apache.commons.lang3.time.DateUtils;
import org.apache.commons.lang3.SerializationUtils;
import org.primefaces.PrimeFaces;
import org.primefaces.event.SelectEvent;
import org.primefaces.model.LazyDataModel;

import es.caib.sistrahelp.core.api.exception.CargaConfiguracionException;
import es.caib.sistrahelp.core.api.model.Area;
import es.caib.sistrahelp.core.api.model.ErroresPorTramiteCM;
import es.caib.sistrahelp.core.api.model.EventoAuditoriaTramitacion;
import es.caib.sistrahelp.core.api.model.EventoCM;
import es.caib.sistrahelp.core.api.model.FiltroAlerta;
import es.caib.sistrahelp.core.api.model.FiltroAuditoriaTramitacion;
import es.caib.sistrahelp.core.api.model.HistorialAlerta;
import es.caib.sistrahelp.core.api.model.ResultadoErroresPorTramiteCM;
import es.caib.sistrahelp.core.api.model.ResultadoEventoCM;
import es.caib.sistrahelp.core.api.model.comun.Propiedad;
import es.caib.sistrahelp.core.api.model.types.TypeEvento;
import es.caib.sistrahelp.core.api.model.types.TypePropiedadConfiguracion;
import es.caib.sistrahelp.core.api.model.types.TypeRoleAcceso;
import es.caib.sistrahelp.core.api.service.ConfiguracionService;
import es.caib.sistrahelp.core.api.service.HelpDeskService;
import es.caib.sistrahelp.core.api.service.HistorialAlertaService;
import es.caib.sistrahelp.frontend.model.DialogResult;
import es.caib.sistrahelp.frontend.model.ErroresPorTramiteCMExpansionLazyDataModel;
import es.caib.sistrahelp.frontend.model.ErroresPorTramiteCMLazyDataModel;
import es.caib.sistrahelp.frontend.model.ErroresPorTramiteCMPlataformaLazyDataModel;
import es.caib.sistrahelp.frontend.model.TramitesPorErrorCMExpansionLazyDataModel;
import es.caib.sistrahelp.frontend.model.TramitesPorErrorCMLazyDataModel;
import es.caib.sistrahelp.frontend.model.types.TypeModoAcceso;
import es.caib.sistrahelp.frontend.model.types.TypeNivelGravedad;
import es.caib.sistrahelp.frontend.util.UtilJSF;

/**
 * La clase ViewAuditoriaTramites.
 */
@ManagedBean
@ViewScoped
public class ViewCuadroMando extends ViewControllerBase {

	/**
	 * helpdesk service.
	 */
	@Inject
	private HelpDeskService helpDeskService;

	/**
	 * configuracion service.
	 */
	@Inject
	private HistorialAlertaService historialAlertaService;

	/** Acceso configuración. */
	@Inject
	private ConfiguracionService config;

	/** Paginacion */
	private Integer paginacion;

	/** Paginacion */
	private Integer paginacionErrores;

	/** Paginacion */
	private Integer paginacionErroresPlat;

	/** Paginacion */
	private Integer paginacionAlertas;

	/**
	 * lista datos.
	 */
	private List<EventoAuditoriaTramitacion> listaDatos;

	/**
	 * lista datos plataforma.
	 */
	private List<EventoAuditoriaTramitacion> listaDatosPlataforma;

	/**
	 * lista datos.
	 */
	private List<EventoAuditoriaTramitacion> listaDatosEventosPlataforma;
	/**
	 * lista alertas.
	 */
	private List<HistorialAlerta> listaAlertas;

	/**
	 * dato seleccionado.
	 */
	private EventoAuditoriaTramitacion datoSeleccionado;

	/**
	 * filtros.
	 */
	private FiltroAuditoriaTramitacion filtros;

	private FiltroAuditoriaTramitacion filtrosInacabados;

	private List<TypeEvento> tiposEventos;

	private String filtroArea;

	private String portapapeles;

	private int tramIni;

	private int tramFin;

	private int errTot;

	private int errPlat;

	private int pagIni;

	private int pagFin;

	private int regIni;

	private int regFin;

	private int formIni;

	private int formFin;

	private int firmaIni;

	private int firmaFinOk;

	private LazyDataModel<ErroresPorTramiteCM> listaErrores;

	private LazyDataModel<ErroresPorTramiteCM> listaInacabados;

	private LazyDataModel<ErroresPorTramiteCM> listaTramErrEx;

	private LazyDataModel<EventoCM> listaErr;

	private LazyDataModel<EventoCM> listaErrPlat;

	private LazyDataModel<EventoCM> listaTramErr;

	private Integer minutosRefresco;

	private String permitirPersonalizarUmbralesCM;
	private Integer umbralNormalAtencionProperties;
	private Integer umbralAtencionRevisarProperties;
	private Integer umbralNormalAtencionUsuario;
	private Integer umbralAtencionRevisarUsuario;
	private Integer umbralNormalAtencion;
	private Integer umbralAtencionRevisar;
	private TypeRoleAcceso rolUsuario;

	private String hoursMinutes;

	private Integer hours;

	private Integer minutes;

	private Date horaDesde;

	private LocalDateTime localDate;

	private Date ultimoRefresco;

	private Date fechaHasta;

	private Date fechaDesde;

	private String tipoFecha;

	private ErroresPorTramiteCM seleccionado;

	private EventoCM seleccionadoErr;

	private HistorialAlerta seleccionadoHistAlerta;

	private Date fechaMin;

	/** Propiedades configuración especificadas en properties. */
	private Properties propiedadesLocales = recuperarConfiguracionProperties();
	/** Propiedades */
	private List<Propiedad> propiedades = new ArrayList<>();

	private String tipoFechaMail;
	private String fechaDesdeMail;

	/**
	 * Inicializa.
	 */
	public void init() {
		Integer dias = Integer
				.parseInt(config.obtenerPropiedadConfiguracionSistrages(TypePropiedadConfiguracion.PURGA_PURGADOS));
		try {
			Calendar calendar = Calendar.getInstance();
			calendar.setTime(new Date()); // Configuramos la fecha que se recibe
			calendar.add(Calendar.DAY_OF_YEAR, -dias); // numero de días a añadir, o restar en caso de días<0
			fechaMin = calendar.getTime(); // Devuelve el objeto Date con los nuevos días añadidos
		} catch (NumberFormatException e) {
			fechaMin = new Date();
		}

		minutosRefresco = Integer.valueOf(propiedadesLocales.getProperty(TypePropiedadConfiguracion.MINUTOS_REFRESCO.toString()));
		permitirPersonalizarUmbralesCM = propiedadesLocales.getProperty(TypePropiedadConfiguracion.PERMITIR_PERSONALIZAR_UMBRALES_CM.toString());
		umbralNormalAtencionProperties = Integer.valueOf(propiedadesLocales.getProperty(TypePropiedadConfiguracion.UMBRAL_NORMAL_ATENCION.toString()));
		umbralAtencionRevisarProperties = Integer.valueOf(propiedadesLocales.getProperty(TypePropiedadConfiguracion.UMBRAL_ATENCION_REVISAR.toString()));
		if (permitirPersonalizarUmbralesCM.equals("false")) {
			UtilJSF.getSessionBean().eliminarUmbrales();
		}
		propiedades = UtilJSF.getSessionBean().getPropiedades();
		UtilJSF.getSessionBean().obtenerUmbrales(propiedades);
		umbralNormalAtencion = umbralNormalAtencionProperties;
		umbralAtencionRevisar = umbralAtencionRevisarProperties;
		if (UtilJSF.getSessionBean().getUmbralNAUsuario() != null || UtilJSF.getSessionBean().getUmbralARUsuario() != null) {
			umbralNormalAtencionUsuario = Integer.parseInt(UtilJSF.getSessionBean().getUmbralNAUsuario());
			umbralAtencionRevisarUsuario = Integer.parseInt(UtilJSF.getSessionBean().getUmbralARUsuario());
			umbralNormalAtencion = umbralNormalAtencionUsuario;
			umbralAtencionRevisar = umbralAtencionRevisarUsuario;
		}
		setRolUsuario(UtilJSF.getSessionBean().getActiveRole());

		UtilJSF.verificarAcceso();

		paginacion = UtilJSF.getPaginacion("viewCuadroMando");
		paginacionErroresPlat = UtilJSF.getPaginacion("viewCuadroMando");
		paginacionErrores = UtilJSF.getPaginacion("viewCuadroMando");
		paginacionAlertas = UtilJSF.getPaginacion("viewCuadroMando");

		// Titulo pantalla
		setLiteralTituloPantalla(UtilJSF.getTitleViewNameFromClass(this.getClass()));

		filtros = new FiltroAuditoriaTramitacion(convierteListaAreas(), true, false);
		filtrosInacabados = new FiltroAuditoriaTramitacion(convierteListaAreas(), false, false);

		if(tipoFechaMail == null) {
			tipoFecha = "tr";
			horaDesde = filtros.getToday();
			actualizarHoraDesde();
			//localDate = LocalDateTime.now();
			ultimoRefresco = new Date();
		} else {
			tipoFecha = tipoFechaMail;
			DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd_HH:mm:ss");
			fechaDesde = Date.from(LocalDateTime.parse(fechaDesdeMail, formatter).atZone(ZoneId.systemDefault()).toInstant());
			fechaHasta = Date.from(LocalDateTime.parse(fechaDesdeMail, formatter)
							.plusDays(1)
							.atZone(ZoneId.systemDefault())
							.toInstant()
			);
		}
		filtros.setClasificacionSeleccionada("et");
		filtrar();
	}

	private void actualizarHoraDesde() {
		hoursMinutes = propiedadesLocales.getProperty(TypePropiedadConfiguracion.HORA_DESDE.toString());
		hours = Integer.valueOf(hoursMinutes.substring(0, 2));
		minutes = Integer.valueOf(hoursMinutes.substring(3, 5));
		horaDesde.setHours(hours);
		horaDesde.setMinutes(minutes);
	}

	/**
	 * Filtrar.
	 */
	public void filtrar() {

		// Normaliza filtro
		if (fechaDesde != null && fechaMin != null && fechaDesde.before(DateUtils.addSeconds(fechaMin, -1))) {
			UtilJSF.addMessageContext(TypeNivelGravedad.WARNING,
					UtilJSF.getLiteral("viewCuadroMando.fechaMin", new Object[] { convertirFecha(fechaMin) }));
			return;
		}

		normalizarFiltro();

		// Buscar
		this.buscar();
		if (tipoFecha.equals("tr")) {
			ultimoRefresco = new Date();
		} else {
			ultimoRefresco = null;
		}
	}

	public void loadExpansion(ErroresPorTramiteCM errTram) {
		seleccionado = errTram;

		// 1. Clonamos el filtro global para que el poller de refresco no lo machaque
		FiltroAuditoriaTramitacion filtroExpansion = SerializationUtils.clone(this.filtros);

		// 2. Le asignamos el ID al filtro independiente
		filtroExpansion.setIdTramite(errTram.getIdTramite());
		filtroExpansion.setVersionTramite(errTram.getVersion());

		Long rowCount = (long) 0;
		filtroExpansion.setSoloContar(true);
		ResultadoEventoCM result = helpDeskService.obtenerErroresPorTramiteCMExpansion(filtroExpansion, null);
		rowCount = result.getNumElementos();

		filtroExpansion.setSoloContar(false);
		// 3. Le pasamos a la tabla de PrimeFaces nuestro filtro clonado
		listaErr = new ErroresPorTramiteCMExpansionLazyDataModel(helpDeskService, rowCount, filtroExpansion);
	}

	public void loadExpansionTe(EventoCM errTram) {
		seleccionadoErr = errTram;

		// 1. Clonamos el filtro global
		FiltroAuditoriaTramitacion filtroExpansion = SerializationUtils.clone(this.filtros);

		// 2. Asignamos el tipo de error
		filtroExpansion.setErrorTipo(errTram.getTipoEvento());

		Long rowCount = (long) 0;
		filtroExpansion.setSoloContar(true);
		ResultadoErroresPorTramiteCM result = helpDeskService.obtenerTramitesPorErrorCMExpansion(filtroExpansion, null);
		rowCount = result.getNumElementos();

		filtroExpansion.setSoloContar(false);
		// 3. Instanciamos con el filtro clonado
		listaTramErrEx = new TramitesPorErrorCMExpansionLazyDataModel(helpDeskService, rowCount, filtroExpansion);
	}

	private void normalizarFiltro() {
		filtros.setIdSesionTramitacion(StringUtils.trim(filtros.getIdSesionTramitacion()));
		filtros.setNif(StringUtils.trim(filtros.getNif()));
		filtros.setNombre(StringUtils.trim(filtros.getNombre()));
		filtros.setIdTramite(StringUtils.trim(filtros.getIdTramite()));
		filtros.setIdProcedimientoCP(StringUtils.trim(filtros.getIdProcedimientoCP()));
		filtros.setCodSia(filtros.getCodSia());
		filtrosInacabados.setIdSesionTramitacion(StringUtils.trim(filtros.getIdSesionTramitacion()));
		filtrosInacabados.setNif(StringUtils.trim(filtros.getNif()));
		filtrosInacabados.setNombre(StringUtils.trim(filtros.getNombre()));
		filtrosInacabados.setIdTramite(StringUtils.trim(filtros.getIdTramite()));
		filtrosInacabados.setIdProcedimientoCP(StringUtils.trim(filtros.getIdProcedimientoCP()));
		filtrosInacabados.setCodSia(filtros.getCodSia());
	}

	public void erroresAuditoriaTramites() {
		final Map<String, String> params = new HashMap<>();
		DateFormat dateFormat = new SimpleDateFormat("dd/MM/yyyy HH:mm:ss");

		String idTramite = seleccionado.getIdTramite().split("\\.", 3)[2];
		String versionTramite = seleccionado.getVersion().toString();

		String idTramiteString = idTramite;
		String versionTramiteString = versionTramite;
		params.put("idTramite", idTramiteString);
		params.put("versionTramite", versionTramiteString);

		if (horaDesde != null) {
			String horaDesdeString = dateFormat.format(horaDesde);
			params.put("horaDesde", horaDesdeString);
		} else {
			if (fechaDesde != null) {
				String fechaDesdeString = dateFormat.format(fechaDesde);
				params.put("fechaDesde", fechaDesdeString);
			}
			if (fechaHasta != null) {
				String fechaHastaString = dateFormat.format(fechaHasta);
				params.put("fechaHasta", fechaHastaString);
			}
		}

		params.put("excepcion", seleccionadoErr.getTipoEvento());

		params.put("esDialog", "true");

		UtilJSF.openDialog(ViewAuditoriaTramites.class, TypeModoAcceso.CONSULTA, params, true, 1350, 750);

	}

	public void abrirDialogoHistorialAlerta() {
		if(seleccionadoHistAlerta.getListaAreas() == null) {
			UtilJSF.addMessageContext(TypeNivelGravedad.WARNING,
					UtilJSF.getLiteral("viewCuadroMando.error.histAlertaIncompleto"));
			return;
		}

		final Map<String, String> params = new HashMap<>();

		String idHistorialAlerta = seleccionadoHistAlerta.getCodigo().toString();
		params.put("ID", idHistorialAlerta);

		UtilJSF.openDialog(DialogHistorialAlertas.class, TypeModoAcceso.CONSULTA, params, true, 1350, 900);
	}

	/**
	 * Rc doble click.
	 */
	public void rcDobleClick() {
		erroresAuditoriaTramites();
	}

	/** Genera texto a copiar **/
	public void generarTxt() {
		UtilJSF.addMessageContext(TypeNivelGravedad.INFO, UtilJSF.getLiteral("info.copiado.ok"));
	}

	/**
	 * Copiado correctamente
	 */
	public void copiadoCorr() {
		UtilJSF.addMessageContext(TypeNivelGravedad.INFO, UtilJSF.getLiteral("info.copiado.ok"));
	}

	/**
	 * Copiado error
	 */
	public void copiadoErr() {
		UtilJSF.addMessageContext(TypeNivelGravedad.ERROR,
				UtilJSF.getLiteral("viewAuditoriaTramites.headError") + ' ' + UtilJSF.getLiteral("botones.copiar"));
	}

	public void cambiar() {
		if (tipoFecha.equals("tr")) {
			fechaDesde = null;
			fechaHasta = null;
			minutosRefresco = Integer.valueOf(propiedadesLocales.getProperty(TypePropiedadConfiguracion.MINUTOS_REFRESCO.toString()));
			horaDesde = filtros.getToday();
			actualizarHoraDesde();
			PrimeFaces.current()
					.executeScript("var currentTimePoller = PF('currentTimePoller'); currentTimePoller.start();");
			filtrar();
		} else {
			fechaDesde = filtros.calcularFecha();
			fechaHasta = null;
			minutosRefresco = null;
			horaDesde = null;
			ultimoRefresco = null;
			PrimeFaces.current()
					.executeScript("var currentTimePoller = PF('currentTimePoller'); currentTimePoller.stop();");
			filtrar();
		}
	}

	/**
	 * Buscar.
	 */
	private void buscar() {
		tramIni = 0;
		tramFin = 0;
		pagIni = 0;
		pagFin = 0;
		regIni = 0;
		regFin = 0;
		errTot = 0;
		errPlat = 0;
		formIni = 0;
		formFin = 0;
		firmaIni = 0;
		firmaFinOk = 0;
		if(filtros.getClasificacionSeleccionada().equals("et")) {
			PrimeFaces.current().executeScript(
					"var selecc = document.getElementById('form:dataTableTramites').getElementsByClassName('ui-state-highlight');"
							+ "		      	for(let i = 0; i < selecc.length; i++){"
							+ "					selecc[i].classList.remove('ui-state-highlight');"
							+ "					console.log(selecc[i]);" + "				}");
		}
		List<String> listaAux = new ArrayList<String>();
		if (tipoFecha.equals("tr")) {
			filtros.setFechaDesde(filtros.getToday());
			filtros.getFechaDesde().setHours(horaDesde.getHours());
			filtros.getFechaDesde().setMinutes(horaDesde.getMinutes());
			filtrosInacabados.setFechaDesde(filtros.getToday());
			filtrosInacabados.getFechaDesde().setHours(horaDesde.getHours());
			filtrosInacabados.getFechaDesde().setMinutes(horaDesde.getMinutes());
			ultimoRefresco = new Date();
		} else if (tipoFecha.equals("iv")) {
			filtros.setFechaDesde(fechaDesde);
			filtros.setFechaHasta(fechaHasta);
			filtrosInacabados.setFechaDesde(fechaDesde);
			filtrosInacabados.setFechaHasta(fechaHasta);
		}
		filtros.setIdTramite(null);
		filtros.setVersionTramite(null);
		filtros.setErrorPlataforma(true);
		filtros.setRolAcceso(rolUsuario.toString());
		filtrosInacabados.setIdTramite(null);
		filtrosInacabados.setVersionTramite(null);
		filtrosInacabados.setErrorPlataforma(false);
		ResultadoEventoCM resEventoCM = helpDeskService.obtenerCountEventoCM(filtros);

		if (resEventoCM != null && resEventoCM.getListaEventosCM() != null
				&& !resEventoCM.getListaEventosCM().isEmpty()) {
			ponerEventos(resEventoCM.getListaEventosCM());
		}
		// Filtra
		Long rowCount = (long) 0;
		Long rowCountTe = (long) 0;
		filtros.setSoloContar(true);
		ResultadoErroresPorTramiteCM result = helpDeskService.obtenerErroresPorTramiteCM(filtros, null);
		rowCount = result.getNumElementos();
		ResultadoEventoCM resultTe = helpDeskService.obtenerTramitesPorErrorCM(filtros, null);
		rowCountTe = resultTe.getNumElementos();

		filtros.setSoloContar(false);
		listaErrores = new ErroresPorTramiteCMLazyDataModel(helpDeskService, rowCount, filtros);
		listaTramErr = new TramitesPorErrorCMLazyDataModel(helpDeskService, rowCountTe, filtros);

		// Filtra
		Long rowCountI = (long) 0;
		FiltroAuditoriaTramitacion filAux = new FiltroAuditoriaTramitacion();
		filtrosInacabados.setErrorPlataforma(false);
		filtrosInacabados.setSoloContar(true);
		ResultadoErroresPorTramiteCM resultI = helpDeskService.obtenerErroresPorTramiteCM(filtrosInacabados, null);
		rowCountI = resultI.getNumElementos();

		filtrosInacabados.setSoloContar(false);
		listaInacabados = new ErroresPorTramiteCMLazyDataModel(helpDeskService, rowCountI, filtrosInacabados);

		Long rowCountPlat = (long) 0;
		filtros.setSoloContar(true);
		ResultadoEventoCM resultPlat = helpDeskService.obtenerErroresPlataformaCM(filtros, null);
		rowCountPlat = resultPlat.getNumElementos();

		filtros.setSoloContar(false);
		listaErrPlat = new ErroresPorTramiteCMPlataformaLazyDataModel(helpDeskService, rowCountPlat, filtros);

		errPlat = helpDeskService.sumarErroresPlataformaCM(filtros).intValue();

		datoSeleccionado = null;

		final FiltroAlerta filtroHistorial = new FiltroAlerta(
			null,
			UtilJSF.getSessionBean().getEntidad() != null ? UtilJSF.getSessionBean().getEntidad().getCodigoDIR3() : null,
			convierteListaAreas()
		);
		listaAlertas = historialAlertaService.listHistorialAlerta(filtros.getFechaDesde(), filtros.getFechaHasta(), filtroHistorial);
	}

	public void mail() {
		final Map<String, String> params = new HashMap<>();
		DateFormat dateFormat = new SimpleDateFormat("dd/MM/yyyy HH:mm:ss");

		if (horaDesde != null) {
			String horaDesdeString = dateFormat.format(horaDesde);
			params.put("horaDesde", horaDesdeString);
		} else {
			if (fechaDesde != null) {
				String fechaDesdeString = dateFormat.format(fechaDesde);
				params.put("fechaDesde", fechaDesdeString);
			}
			if (fechaHasta != null) {
				String fechaHastaString = dateFormat.format(fechaHasta);
				params.put("fechaHasta", fechaHastaString);
			}
		}

		propiedades = UtilJSF.getSessionBean().getPropiedades();
		UtilJSF.getSessionBean().obtenerUmbrales(propiedades);

		if (UtilJSF.getSessionBean().getUmbralNAUsuario() != null && UtilJSF.getSessionBean().getUmbralARUsuario() != null) {
			params.put("umbralNormalAtencionString", umbralNormalAtencionUsuario.toString());
			params.put("umbralAtencionRevisarString", umbralAtencionRevisarUsuario.toString());
		}
		params.put("umbralNormalAtencionPropertiesString", umbralNormalAtencionProperties.toString());
		params.put("umbralAtencionRevisarPropertiesString", umbralAtencionRevisarProperties.toString());

		UtilJSF.openDialog(DialogEnviarMail.class, TypeModoAcceso.EDICION, params, true, 500, 135);

	}

	public void abrirResumenDiario() {
		UtilJSF.openDialog("dialogResumenDiario", TypeModoAcceso.EDICION, null, true, 1025, 605);
	}

	public void returnDialogoResumenDiario(final SelectEvent event) {
		final DialogResult respuesta = (DialogResult) event.getObject();
		if (!respuesta.isCanceled()) {
			UtilJSF.addMessageContext(TypeNivelGravedad.INFO, UtilJSF.getLiteral("dialogResumenDiario.guardado"));
		}
	}

	/**
	 * Retorno dialogo del retorno dialogo area.
	 *
	 * @param event respuesta dialogo
	 */
	public void returnDialogoEmail(final SelectEvent event) {
		final DialogResult respuesta = (DialogResult) event.getObject();
		if (!respuesta.isCanceled()) {
			UtilJSF.addMessageContext(TypeNivelGravedad.INFO, UtilJSF.getLiteral("info.enviado.ok"));
		}
	}

	public void umbralesAviso() {
		final Map<String, String> params = new HashMap<>();

		propiedades = UtilJSF.getSessionBean().getPropiedades();
		UtilJSF.getSessionBean().obtenerUmbrales(propiedades);

		//params.put("permitirPersonalizarUmbralesCM", permitirPersonalizarUmbralesCM);
		if (permitirPersonalizarUmbralesCM.equals("true") && rolUsuario == TypeRoleAcceso.HELPDESK && (UtilJSF.getSessionBean().getUmbralNAUsuario() != null && UtilJSF.getSessionBean().getUmbralARUsuario() != null)) {
			params.put("umbralNormalAtencionString", UtilJSF.getSessionBean().getUmbralNAUsuario());
			params.put("umbralAtencionRevisarString", UtilJSF.getSessionBean().getUmbralARUsuario());
		}
		params.put("umbralNormalAtencionPropertiesString", umbralNormalAtencionProperties.toString());
		params.put("umbralAtencionRevisarPropertiesString", umbralAtencionRevisarProperties.toString());
		//params.put("rolUsuarioString", UtilJSF.getSessionBean().getActiveRole().toString());

		if (permitirPersonalizarUmbralesCM.equals("true")) {
			UtilJSF.openDialog(DialogUmbralesAviso.class, TypeModoAcceso.EDICION, params, true, 600, 160);
		} else {
			UtilJSF.openDialog(DialogUmbralesAviso.class, TypeModoAcceso.CONSULTA, params, true, 600, 160);
		}
	}

	/**
	 * Retorno dialogo del retorno dialogo umbrales aviso.
	 *
	 * @param event respuesta dialogo
	 */
	public void returnDialogoUmbralesAviso(final SelectEvent event) {
		propiedades = UtilJSF.getSessionBean().getPropiedades();
		UtilJSF.getSessionBean().obtenerUmbrales(propiedades);
		String umbralNAUsuario = UtilJSF.getSessionBean().getUmbralNAUsuario();
		String umbralARUsuario = UtilJSF.getSessionBean().getUmbralARUsuario();
		if (umbralNAUsuario != null || umbralARUsuario != null) {
			umbralNormalAtencion = Integer.parseInt(umbralNAUsuario);
			umbralAtencionRevisar = Integer.parseInt(umbralARUsuario);
		} else {
			umbralNormalAtencion = Integer.parseInt(umbralNormalAtencionProperties.toString());
			umbralAtencionRevisar = Integer.parseInt(umbralAtencionRevisarProperties.toString());
		}
		this.filtrar();
	}

	public String calcularEtiquetaTram(Double porcentage, String id) {
		String texto = "";
		if (porcentage > 0) {
			if (100 - porcentage >= this.umbralAtencionRevisar) {
				texto = UtilJSF.getLiteral("viewCuadroMando.revisar");
				PrimeFaces.current()
						.executeScript("document.getElementById('form:" + id
								+ "').style.backgroundColor='red'; document.getElementById('form:" + id
								+ "').parentNode.style.backgroundColor='red'; document.getElementById('form:" + id
								+ "').style.color='white';");
			} else if (100 - porcentage < this.umbralAtencionRevisar && 100 - porcentage >= this.umbralNormalAtencion) {
				texto = UtilJSF.getLiteral("viewCuadroMando.atencion");
				PrimeFaces.current()
						.executeScript("document.getElementById('form:" + id
								+ "').style.backgroundColor='yellow'; document.getElementById('form:" + id
								+ "').parentNode.style.backgroundColor='yellow';");

			} else if (100 - porcentage < this.umbralNormalAtencion) {
				texto = UtilJSF.getLiteral("viewCuadroMando.normal");
				PrimeFaces.current()
						.executeScript("document.getElementById('form:" + id
								+ "').style.backgroundColor='#40D95E';  document.getElementById('form:" + id
								+ "').parentNode.style.backgroundColor='#40D95E'; document.getElementById('form:" + id
								+ "').style.color='white';");
			}
		} else {
			texto = UtilJSF.getLiteral("viewCuadroMando.revisar");
			PrimeFaces.current()
					.executeScript("document.getElementById('form:" + id
							+ "').style.backgroundColor='red'; document.getElementById('form:" + id
							+ "').parentNode.style.backgroundColor='red'; document.getElementById('form:" + id
							+ "').style.color='white';");
		}
		return texto;
	}

	private void ponerEventos(List<EventoCM> listaEventos) {
		for (EventoCM ev : listaEventos) {
			switch (TypeEvento.fromString(ev.getTipoEvento())) {
			case REGISTRAR_TRAMITE_INICIO:
				regIni = ev.getConcurrencias().intValue();
				break;
			case REGISTRAR_TRAMITE:
				regFin = ev.getConcurrencias().intValue();
				break;
			case FORMULARIO_INICIO:
				formIni = ev.getConcurrencias().intValue();
				break;
			case FORMULARIO_FIN:
				formFin = ev.getConcurrencias().intValue();
				break;
			case FIRMA_INICIO:
				firmaIni = ev.getConcurrencias().intValue();
				break;
			case FIRMA_FIN_OK:
				firmaFinOk = ev.getConcurrencias().intValue();
				break;
			case PAGO_ELECTRONICO_INICIO:
				pagIni = ev.getConcurrencias().intValue();
				break;
			case PAGO_ELECTRONICO_VERIFICADO:
				pagFin += ev.getConcurrencias();
				break;
			/*case PAGO_PRESENCIAL:
				pagFin += ev.getConcurrencias();
				break;*/
			case INICIAR_TRAMITE:
				tramIni = ev.getConcurrencias().intValue();
				break;
			case FIN_TRAMITE:
				tramFin = ev.getConcurrencias().intValue();
				break;
			case ERROR:
				errTot = ev.getConcurrencias().intValue();
				break;
			default:
				break;
			}
		}
	}

	public String convertirFecha(Date fecha) {
		return new SimpleDateFormat("dd-MM-YYYY HH:mm:ss").format(fecha);
	}

	public String formatDouble(Double dbl) {
		return new DecimalFormat("0.00").format(dbl);
	}

	/**
	 *
	 */
	public String split(String idComp) {
		return idComp.split("\\.")[2];
	}

	/**
	 * Ayuda.
	 */
	public void ayuda() {
		UtilJSF.openHelp("cuadroMando");
	}

	private Properties recuperarConfiguracionProperties() {
		final String pathProperties = System.getProperty(TypePropiedadConfiguracion.PATH_PROPERTIES.toString());
		try (FileInputStream fis = new FileInputStream(pathProperties);) {
			final Properties props = new Properties();
			props.load(fis);
			return props;
		} catch (final IOException e) {
			throw new CargaConfiguracionException(
					"Error al cargar la configuracion del properties '" + pathProperties + "' : " + e.getMessage(), e);
		}

	}

	/**
	 * Obtiene el valor de filaSeleccionada.
	 *
	 * @return el valor de filaSeleccionada
	 */
	public boolean getFilaSeleccionada() {
		return verificarFilaSeleccionada();
	}

	/**
	 * Verificar fila seleccionada.
	 *
	 * @return true, if successful
	 */
	private boolean verificarFilaSeleccionada() {
		boolean filaSeleccionada = true;
		if (this.datoSeleccionado == null) {
			UtilJSF.showMessageDialog(TypeNivelGravedad.WARNING, "", UtilJSF.getLiteral("error.noseleccionadofila"));
			filaSeleccionada = false;
		}
		return filaSeleccionada;
	}

	/**
	 * Convierte lista areas.
	 *
	 * @return the lista de
	 */
	private List<String> convierteListaAreas() {
		List<String> resultado = null;

		final List<Area> lista = UtilJSF.getSessionBean().getListaAreasEntidad();

		if (lista != null && !lista.isEmpty()) {
			resultado = new ArrayList<>();
			for (final Area area : lista) {
				resultado.add(area.getIdentificador());
			}
		}

		return resultado;

	}

	public boolean isSupervisor() {
		return rolUsuario.equals(TypeRoleAcceso.SUPERVISOR_ENTIDAD) ? true : false;
	}

	/**
	 * Obtiene el valor de listaDatos.
	 *
	 * @return el valor de listaDatos
	 */
	public List<EventoAuditoriaTramitacion> getListaDatos() {
		return listaDatos;
	}

	/**
	 * Establece el valor de listaDatos.
	 *
	 * @param listaDatos el nuevo valor de listaDatos
	 */
	public void setListaDatos(final List<EventoAuditoriaTramitacion> listaDatos) {
		this.listaDatos = listaDatos;
	}

	/**
	 * @return the listaDatosEventosPlataforma
	 */
	public final List<EventoAuditoriaTramitacion> getListaDatosEventosPlataforma() {
		return listaDatosEventosPlataforma;
	}

	/**
	 * @param listaDatosEventosPlataforma the listaDatosEventosPlataforma to set
	 */
	public final void setListaDatosEventosPlataforma(List<EventoAuditoriaTramitacion> listaDatosEventosPlataforma) {
		this.listaDatosEventosPlataforma = listaDatosEventosPlataforma;
	}

	/**
	 * Obtiene el valor de datoSeleccionado.
	 *
	 * @return el valor de datoSeleccionado
	 */
	public EventoAuditoriaTramitacion getDatoSeleccionado() {
		return datoSeleccionado;
	}

	/**
	 * Establece el valor de datoSeleccionado.
	 *
	 * @param datoSeleccionado el nuevo valor de datoSeleccionado
	 */
	public void setDatoSeleccionado(final EventoAuditoriaTramitacion datoSeleccionado) {
		this.datoSeleccionado = datoSeleccionado;
	}

	/**
	 * Obtiene el valor de filtros.
	 *
	 * @return el valor de filtros
	 */
	public FiltroAuditoriaTramitacion getFiltros() {
		return filtros;
	}

	/**
	 * Establece el valor de filtros.
	 *
	 * @param filtros el nuevo valor de filtros
	 */
	public void setFiltros(final FiltroAuditoriaTramitacion filtros) {
		this.filtros = filtros;
	}

	public List<TypeEvento> getTiposEventos() {
		return tiposEventos;
	}

	public void setTiposEventos(final List<TypeEvento> tiposEventos) {
		this.tiposEventos = tiposEventos;
	}

	/**
	 * @return the paginacion
	 */
	public final Integer getPaginacion() {
		return paginacion;
	}

	/**
	 * @param paginacion the paginacion to set
	 */
	public final void setPaginacion(Integer paginacion) {
		this.paginacion = paginacion;
		UtilJSF.setPaginacion(paginacion, "viewAuditoriaTramites");
	}

	/**
	 * @return the filtroArea
	 */
	public final String getFiltroArea() {
		return filtroArea;
	}

	/**
	 * @return the pagIni
	 */
	public final int getPagIni() {
		return pagIni;
	}

	/**
	 * @param pagIni the pagIni to set
	 */
	public final void setPagIni(int pagIni) {
		this.pagIni = pagIni;
	}

	/**
	 * @return the pagFin
	 */
	public final int getPagFin() {
		return pagFin;
	}

	/**
	 * @param pagFin the pagFin to set
	 */
	public final void setPagFin(int pagFin) {
		this.pagFin = pagFin;
	}

	/**
	 * @return the regIni
	 */
	public final int getRegIni() {
		return regIni;
	}

	public final void setRegIni(int regIni) {
		this.regIni = regIni;
	}

	public final int getRegFin() {
		return regFin;
	}

	public final void setRegFin(int regFin) {
		this.regFin = regFin;
	}

	public final void setFiltroArea(String filtroArea) {
		List<String> areasEnt = convierteListaAreas();
		if (filtroArea != null && !filtroArea.isEmpty() && areasEnt != null) {
			filtros.getListaAreas().clear();
			filtrosInacabados.getListaAreas().clear();
			for (String ar : areasEnt) {
				Pattern pattern = Pattern.compile(filtroArea, Pattern.CASE_INSENSITIVE);
				Matcher matcher = pattern.matcher(ar.split("\\.")[1]);
				boolean matchFound = matcher.find();
				if (matchFound) {
					filtros.getListaAreas().add(ar);
					filtrosInacabados.getListaAreas().add(ar);
				}
			}
		} else {
			filtros.setListaAreas(areasEnt);
			filtrosInacabados.setListaAreas(areasEnt);
		}
	}

	public final String getPortapapeles() {
		return portapapeles;
	}

	public final void setPortapapeles(String portapapeles) {
		this.portapapeles = portapapeles;
	}

	public final int getTramIni() {
		return tramIni;
	}

	public final void setTramIni(int tramIni) {
		this.tramIni = tramIni;
	}

	public final int getTramFin() {
		return tramFin;
	}

	public final void setTramFin(int tramFin) {
		this.tramFin = tramFin;
	}

	public final int getErrTot() {
		return errTot;
	}

	public final void setErrTot(int errTot) {
		this.errTot = errTot;
	}

	public final int getErrPlat() {
		return errPlat;
	}

	public final void setErrPlat(int errPlat) {
		this.errPlat = errPlat;
	}

	public final Integer getMinutosRefresco() {
		return minutosRefresco;
	}

	public final void setMinutosRefresco(Integer minutosRefresco) {
		if (minutosRefresco > 0) {
			this.minutosRefresco = minutosRefresco;
		} else if (minutosRefresco == 0) {
			this.minutosRefresco = minutosRefresco;
			PrimeFaces.current()
					.executeScript("var currentTimePoller = PF('currentTimePoller'); currentTimePoller.stop();");
		}
	}

	public final Date getHoraDesde() {
		return horaDesde;
	}

	public final void setHoraDesde(Date horaDesde) {
		this.horaDesde = horaDesde;
	}

	public final List<HistorialAlerta> getListaAlertas() {
		return listaAlertas;
	}

	public final void setListaAlertas(List<HistorialAlerta> listaAlertas) {
		this.listaAlertas = listaAlertas;
	}

	public final int getFormIni() {
		return formIni;
	}

	public final void setFormIni(int formIni) {
		this.formIni = formIni;
	}

	public final int getFormFin() {
		return formFin;
	}

	public final void setFormFin(int formFin) {
		this.formFin = formFin;
	}

	public final int getFirmaIni() {
		return firmaIni;
	}

	public final void setFirmaIni(int firmaIni) {
		this.firmaIni = firmaIni;
	}

	public int getFirmaFinOk() {
		return firmaFinOk;
	}

	public void setFirmaFinOk(int firmaFinOk) {
		this.firmaFinOk = firmaFinOk;
	}

	public Date getFechaDesde() {
		return fechaDesde;
	}

	public void setFechaDesde(final Date fechaDesde) {
		this.fechaDesde = fechaDesde;
	}

	public Date getFechaHasta() {
		return fechaHasta;
	}

	public void setFechaHasta(final Date fechaHasta) {
		this.fechaHasta = fechaHasta;
	}

	public final String getTipoFecha() {
		return tipoFecha;
	}

	public final void setTipoFecha(String tipoFecha) {
		this.tipoFecha = tipoFecha;
	}

	public final ErroresPorTramiteCM getSeleccionado() {
		return seleccionado;
	}

	public final void setSeleccionado(ErroresPorTramiteCM seleccionado) {
		this.seleccionado = seleccionado;
	}

	public final Date getFechaMin() {
		return fechaMin;
	}

	public final void setFechaMin(Date fechaMin) {
		this.fechaMin = fechaMin;
	}

	public final List<EventoAuditoriaTramitacion> getListaDatosPlataforma() {
		return listaDatosPlataforma;
	}

	public final void setListaDatosPlataforma(List<EventoAuditoriaTramitacion> listaDatosPlataforma) {
		this.listaDatosPlataforma = listaDatosPlataforma;
	}

	public final LazyDataModel<ErroresPorTramiteCM> getListaErrores() {
		return listaErrores;
	}

	public final void setListaErrores(LazyDataModel<ErroresPorTramiteCM> listaErrores) {
		this.listaErrores = listaErrores;
	}

	public final Integer getPaginacionErrores() {
		return paginacionErrores;
	}

	public final void setPaginacionErrores(Integer paginacionErrores) {
		this.paginacionErrores = paginacionErrores;
	}

	public final Integer getPaginacionAlertas() {
		return paginacionAlertas;
	}

	public final void setPaginacionAlertas(Integer paginacionAlertas) {
		this.paginacionAlertas = paginacionAlertas;
	}

	public final LazyDataModel<EventoCM> getListaErr() {
		return listaErr;
	}

	public final void setListaErr(LazyDataModel<EventoCM> listaErr) {
		this.listaErr = listaErr;
	}

	public final Integer getPaginacionErroresPlat() {
		return paginacionErroresPlat;
	}

	public final void setPaginacionErroresPlat(Integer paginacionErroresPlat) {
		this.paginacionErroresPlat = paginacionErroresPlat;
	}

	public final LazyDataModel<EventoCM> getListaErrPlat() {
		return listaErrPlat;
	}

	public final void setListaErrPlat(LazyDataModel<EventoCM> listaErrPlat) {
		this.listaErrPlat = listaErrPlat;
	}

	public final EventoCM getSeleccionadoErr() {
		return seleccionadoErr;
	}

	public final void setSeleccionadoErr(EventoCM seleccionadoErr) {
		this.seleccionadoErr = seleccionadoErr;
	}

	public final LazyDataModel<ErroresPorTramiteCM> getListaInacabados() {
		return listaInacabados;
	}

	public final void setListaInacabados(LazyDataModel<ErroresPorTramiteCM> listaInacabados) {
		this.listaInacabados = listaInacabados;
	}

	public FiltroAuditoriaTramitacion getFiltrosInacabados() {
		return filtrosInacabados;
	}

	public void setFiltrosInacabados(FiltroAuditoriaTramitacion filtrosInacabados) {
		this.filtrosInacabados = filtrosInacabados;
	}

	public LazyDataModel<EventoCM> getListaTramErr() {
		return listaTramErr;
	}

	public void setListaTramErr(LazyDataModel<EventoCM> listaTramErr) {
		this.listaTramErr = listaTramErr;
	}

	public LazyDataModel<ErroresPorTramiteCM> getListaTramErrEx() {
		return listaTramErrEx;
	}

	public void setListaTramErrEx(LazyDataModel<ErroresPorTramiteCM> listaTramErrEx) {
		this.listaTramErrEx = listaTramErrEx;
	}

	/**
	 * @return the ultimoRefresco
	 */
	public Date getUltimoRefresco() {
		return ultimoRefresco;
	}

	/**
	 * @param ultimoRefresco the ultimoRefresco to set
	 */
	public void setUltimoRefresco(Date ultimoRefresco) {
		this.ultimoRefresco = ultimoRefresco;
	}

	/**
	 * @return the localDate
	 */
	public LocalDateTime getLocalDate() {
		return localDate;
	}

	/**
	 * @param localDate the localDate to set
	 */
	public void setLocalDate(LocalDateTime localDate) {
		this.localDate = localDate;
	}

	/**
	 * @return the permitirPersonalizarUmbralesCM
	 */
	public String getPermitirPersonalizarUmbralesCM() {
		return permitirPersonalizarUmbralesCM;
	}

	/**
	 * @param permitirPersonalizarUmbralesCM the permitirPersonalizarUmbralesCM to set
	 */
	public void setPermitirPersonalizarUmbralesCM(String permitirPersonalizarUmbralesCM) {
		this.permitirPersonalizarUmbralesCM = permitirPersonalizarUmbralesCM;
	}

	/**
	 * @return the umbralNormalAtencion
	 */
	public Integer getUmbralNormalAtencion() {
		return umbralNormalAtencion;
	}

	/**
	 * @param umbralNormalAtencion the umbralNormalAtencion to set
	 */
	public void setUmbralNormalAtencion(Integer umbralNormalAtencion) {
		this.umbralNormalAtencion = umbralNormalAtencion;
	}

	/**
	 * @return the umbralAtencionRevisar
	 */
	public Integer getUmbralAtencionRevisar() {
		return umbralAtencionRevisar;
	}

	/**
	 * @param umbralAtencionRevisar the umbralAtencionRevisar to set
	 */
	public void setUmbralAtencionRevisar(Integer umbralAtencionRevisar) {
		this.umbralAtencionRevisar = umbralAtencionRevisar;
	}

	/**
	 * @return the umbralNormalAtencionProperties
	 */
	public Integer getUmbralNormalAtencionProperties() {
		return umbralNormalAtencionProperties;
	}

	/**
	 * @param umbralNormalAtencionProperties the umbralNormalAtencionProperties to set
	 */
	public void setUmbralNormalAtencionProperties(Integer umbralNormalAtencionProperties) {
		this.umbralNormalAtencionProperties = umbralNormalAtencionProperties;
	}

	/**
	 * @return the umbralAtencionRevisarProperties
	 */
	public Integer getUmbralAtencionRevisarProperties() {
		return umbralAtencionRevisarProperties;
	}

	/**
	 * @param umbralAtencionRevisarProperties the umbralAtencionRevisarProperties to set
	 */
	public void setUmbralAtencionRevisarProperties(Integer umbralAtencionRevisarProperties) {
		this.umbralAtencionRevisarProperties = umbralAtencionRevisarProperties;
	}

	/**
	 * @return the umbralNormalAtencionUsuario
	 */
	public Integer getUmbralNormalAtencionUsuario() {
		return umbralNormalAtencionUsuario;
	}

	/**
	 * @param umbralNormalAtencionUsuario the umbralNormalAtencionUsuario to set
	 */
	public void setUmbralNormalAtencionUsuario(Integer umbralNormalAtencionUsuario) {
		this.umbralNormalAtencionUsuario = umbralNormalAtencionUsuario;
	}

	/**
	 * @return the umbralAtencionRevisarUsuario
	 */
	public Integer getUmbralAtencionRevisarUsuario() {
		return umbralAtencionRevisarUsuario;
	}

	/**
	 * @param umbralAtencionRevisarUsuario the umbralAtencionRevisarUsuario to set
	 */
	public void setUmbralAtencionRevisarUsuario(Integer umbralAtencionRevisarUsuario) {
		this.umbralAtencionRevisarUsuario = umbralAtencionRevisarUsuario;
	}

	/**
	 * @return the rolUsuario
	 */
	public TypeRoleAcceso getRolUsuario() {
		return rolUsuario;
	}

	/**
	 * @param rolUsuario the rolUsuario to set
	 */
	public void setRolUsuario(TypeRoleAcceso rolUsuario) {
		this.rolUsuario = rolUsuario;
	}

	public HistorialAlerta getSeleccionadoHistAlerta() {
		return seleccionadoHistAlerta;
	}

	public void setSeleccionadoHistAlerta(HistorialAlerta seleccionadoHistAlerta) {
		this.seleccionadoHistAlerta = seleccionadoHistAlerta;
	}

	public HelpDeskService getHelpDeskService() {
		return helpDeskService;
	}

	public void setHelpDeskService(HelpDeskService helpDeskService) {
		this.helpDeskService = helpDeskService;
	}

	public String getTipoFechaMail() {
		return tipoFechaMail;
	}

	public void setTipoFechaMail(String tipoFechaMail) {
		this.tipoFechaMail = tipoFechaMail;
	}

	public String getFechaDesdeMail() {
		return fechaDesdeMail;
	}

	public void setFechaDesdeMail(String fechaDesdeMail) {
		this.fechaDesdeMail = fechaDesdeMail;
	}
}
