package es.caib.sistrahelp.frontend.controller;

import es.caib.sistrahelp.core.api.model.Area;
import es.caib.sistrahelp.core.api.model.Entidad;
import es.caib.sistrahelp.core.api.model.EventoAuditoriaTramitacion;
import es.caib.sistrahelp.core.api.model.FiltroAuditoriaTramitacion;
import es.caib.sistrahelp.core.api.model.comun.Constantes;
import es.caib.sistrahelp.core.api.model.FiltroEventoAvanzado;
import es.caib.sistrahelp.core.api.model.types.TypeEvento;
import es.caib.sistrahelp.core.api.model.types.TypeIniciadoPor;
import es.caib.sistrahelp.core.api.model.types.TypePropiedadConfiguracion;
import es.caib.sistrahelp.core.api.service.ConfiguracionService;
import es.caib.sistrahelp.core.api.service.EventoService;
import es.caib.sistrahelp.core.api.service.HelpDeskService;
import es.caib.sistrahelp.frontend.model.DialogResult;
import es.caib.sistrahelp.frontend.model.EventoAuditoriaTramitacionLazyDataModel;
import es.caib.sistrahelp.frontend.model.NavegacionEventos;
import es.caib.sistrahelp.frontend.model.types.TypeModoAcceso;
import es.caib.sistrahelp.frontend.model.types.TypeNivelGravedad;
import es.caib.sistrahelp.frontend.util.UtilJSF;
import org.apache.commons.lang3.StringUtils;
import org.primefaces.PrimeFaces;
import org.primefaces.component.datatable.DataTable;
import org.primefaces.component.datatable.export.DataTableCSVExporter;
import org.primefaces.component.export.DataExporter;
import org.primefaces.event.SelectEvent;
import org.primefaces.model.FilterMeta;
import org.primefaces.model.SortMeta;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import javax.el.ExpressionFactory;
import javax.faces.bean.ManagedBean;
import javax.faces.bean.ViewScoped;
import javax.faces.context.FacesContext;
import javax.faces.event.ActionEvent;
import javax.faces.event.AjaxBehaviorEvent;
import javax.inject.Inject;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * La clase ViewAuditoriaTramites.
 */
@ManagedBean
@ViewScoped
public class ViewAuditoriaTramites extends ViewControllerBase {

	private static final Logger LOGGER = LoggerFactory.getLogger(ViewAuditoriaTramites.class);
	private static final int LIMITE_EXPORTACION_CSV_DEFECTO = 100000;

	@Inject
	private ConfiguracionService configuracionService;

	/**
	 * helpdesk service.
	 */
	@Inject
	private HelpDeskService helpDeskService;


	@Inject
	private EventoService eventoService;

	/** Paginacion */
	private Integer paginacion;

	/**
	 * lista datos.
	 */
	private EventoAuditoriaTramitacionLazyDataModel listaDatos;

	/**
	 * dato seleccionado.
	 */
	private EventoAuditoriaTramitacion datoSeleccionado;

	private Entidad entidad;

	/**
	 * filtros.
	 */
	private FiltroAuditoriaTramitacion filtros;

	private List<TypeEvento> tiposEventos;

	private List<TypeIniciadoPor> tiposIniciadoPor = Arrays.asList(TypeIniciadoPor.values());

	private String filtroArea;

	private String portapapeles;

	private String errorCopiar;

	private String idSesionParam;

	private String nifParam;

	private String idTramiteECM;

	private String versionTramiteECM;

	private String fechaDesdeECM;

	private String fechaHastaECM;

	private String horaDesdeECM;

	private String layout;

	private String excepcionECM;

	private String eventoHA;

	private String fechaDesdeHA;

	private String fechaHastaHA;

	private Boolean esDialogHA;

	private Boolean esDialog;

	private Boolean esDialogParams;

	private String idSesionCorreoIncidencia;

	private boolean comboIniciado;

	public void exportarCsv(final ActionEvent event) {
		final FacesContext context = FacesContext.getCurrentInstance();
		final List<EventoAuditoriaTramitacion> listaAnterior = listaDatos.getLista();
		final int firstAnterior = listaDatos.getFirst();
		int limite = LIMITE_EXPORTACION_CSV_DEFECTO;
		try {
			limite = obtenerEntero(configuracionService, TypePropiedadConfiguracion.AUDITORIA_CSV_MAX_REGISTROS,
					LIMITE_EXPORTACION_CSV_DEFECTO);
			final DataTable tabla = (DataTable) event.getComponent().findComponent(":form:dataTable");
			if (tabla == null) {
				throw new IllegalStateException("No se ha encontrado la tabla de auditoria");
			}
			final List<EventoAuditoriaTramitacion> eventos = cargarEventosCsv(listaDatos,
					tabla.getActiveSortMeta(), tabla.getActiveFilterMeta(), limite);

			final ExpressionFactory factory = context.getApplication().getExpressionFactory();
			DataExporter.builder()
					.target(factory.createValueExpression(":form:dataTable", String.class))
					.type(factory.createValueExpression("csv", String.class))
					.fileName(factory.createValueExpression("auditoria_tramites", String.class))
					.encoding(factory.createValueExpression("UTF-8", String.class))
					.exporter(factory.createValueExpression(new CsvAuditoriaExporter(eventos), Object.class))
					.build().processAction(event);
		} catch (LimiteCsvException e) {
			UtilJSF.showMessageDialog(TypeNivelGravedad.WARNING, "",
					UtilJSF.getLiteral("viewAuditoriaTramites.csvLimite", new Object[] { limite }));
		} catch (RuntimeException e) {
			LOGGER.error("Error al exportar la auditoria a CSV", e);
			UtilJSF.showMessageDialog(TypeNivelGravedad.ERROR, "",
					UtilJSF.getLiteral("viewAuditoriaTramites.csvError"));
		} finally {
			listaDatos.setLista(listaAnterior);
			listaDatos.setFirst(firstAnterior);
		}
	}

	static int obtenerEntero(final ConfiguracionService configuracionService,
			final TypePropiedadConfiguracion propiedad, final int valorDefecto) {
		final String valor = configuracionService.obtenerPropiedadConfiguracionSistrages(propiedad);
		if (StringUtils.isBlank(valor)) {
			return valorDefecto;
		}
		try {
			return Integer.parseInt(valor.trim());
		} catch (NumberFormatException e) {
			LOGGER.warn("Valor entero no valido para {}. Se utiliza el valor por defecto {}",
					propiedad, valorDefecto);
			return valorDefecto;
		}
	}

	static List<EventoAuditoriaTramitacion> cargarEventosCsv(final EventoAuditoriaTramitacionLazyDataModel model,
			final Map<String, SortMeta> sortBy, final Map<String, FilterMeta> filterBy, final int limite) {
		if (limite <= 0 || limite == Integer.MAX_VALUE) {
			throw new IllegalArgumentException("El limite de exportacion CSV debe ser positivo y menor que Integer.MAX_VALUE");
		}
		if (model.getRowCount() > limite) {
			throw new LimiteCsvException();
		}
		final List<EventoAuditoriaTramitacion> eventos =
				model.load(0, limite + 1, sortBy, filterBy);
		if (eventos == null) {
			throw new IllegalStateException("La consulta de auditoria no ha devuelto resultados validos");
		}
		if (eventos.size() > limite) {
			throw new LimiteCsvException();
		}
		return eventos;
	}

	static final class LimiteCsvException extends RuntimeException {
		private static final long serialVersionUID = 1L;
	}

	private static final class CsvAuditoriaExporter extends DataTableCSVExporter {
		private final List<EventoAuditoriaTramitacion> eventos;

		private CsvAuditoriaExporter(final List<EventoAuditoriaTramitacion> eventos) {
			this.eventos = eventos;
		}

		@Override
		protected void exportAll(final FacesContext context, final DataTable tabla) {
			final EventoAuditoriaTramitacionLazyDataModel model =
					(EventoAuditoriaTramitacionLazyDataModel) tabla.getValue();
			final List<EventoAuditoriaTramitacion> datosAnteriores = model.getWrappedData();
			final int pageSizeAnterior = model.getPageSize();
			try {
				model.setPageSize(Math.max(1, eventos.size()));
				model.setWrappedData(eventos);
				for (int i = 0; i < eventos.size(); i++) {
					exportRow(context, tabla, i);
				}
			} finally {
				tabla.setRowIndex(-1);
				model.setWrappedData(datosAnteriores);
				model.setPageSize(pageSizeAnterior);
				model.setRowIndex(-1);
			}
		}
	}

	/**
	 * Inicializa.
	 */
	public void init() {
		UtilJSF.verificarAcceso();

		paginacion = UtilJSF.getPaginacion("viewAuditoriaTramites");

		// Titulo pantalla

		esDialog = esDialog == null ? false : esDialog;
		esDialogParams = esDialogParams == null ? false : esDialogParams;
		esDialogHA = esDialogHA != null && esDialogHA;

		if (this.filtros == null) {

	        filtros = new FiltroAuditoriaTramitacion(convierteListaAreas(), false);

	        // cargamos los eventos quitando el de purga
	        tiposEventos = eventoService.getTiposEvento(entidad);
	        tiposEventos.removeAll(Arrays.asList(TypeEvento.PROCESO_PURGA, TypeEvento.INV_EJE, TypeEvento.INV_REQ));

	        filtros.setTiposEventos(new ArrayList<>(tiposEventos));


	        if (idSesionParam != null && !idSesionParam.isEmpty()) {
	            filtros.setIdSesionTramitacion(idSesionParam);
	            filtros.setFechaDesde(null);
	            filtros.setSortField("fecha");
	            filtros.setSortOrder("ASCENDING");
	        }

	        if (nifParam != null && !nifParam.isEmpty()) {
	            filtros.setNif(nifParam);
	            filtros.setFechaDesde(null);
	            filtros.setSortField("fecha");
	            filtros.setSortOrder("ASCENDING");
	        }

	        if (idTramiteECM != null && !idTramiteECM.isEmpty() && versionTramiteECM != null
	                && !versionTramiteECM.isEmpty()) {
	            filtros.setIdTramite(idTramiteECM);
	            filtros.setVersionTramite(Integer.parseInt(versionTramiteECM));
	            filtros.setEvento(TypeEvento.ERROR);

	            if (horaDesdeECM != null && !horaDesdeECM.isEmpty()) {
	                try {
	                    SimpleDateFormat dateFormat = new SimpleDateFormat("dd/MM/yyyy HH:mm:ss");
	                    Date fecha = dateFormat.parse(horaDesdeECM);
	                    filtros.setFechaDesde(fecha);
	                } catch (java.text.ParseException e) {

	                }
	            } else {

	                if (fechaDesdeECM != null && !fechaDesdeECM.isEmpty()) {
	                    try {
	                        SimpleDateFormat dateFormat = new SimpleDateFormat("dd/MM/yyyy HH:mm:ss");
	                        Date fecha = dateFormat.parse(fechaDesdeECM);
	                        filtros.setFechaDesde(fecha);
	                    } catch (java.text.ParseException e) {

	                    }
	                }

	                if (fechaHastaECM != null && !fechaHastaECM.isEmpty()) {
	                    try {
	                        SimpleDateFormat dateFormat = new SimpleDateFormat("dd/MM/yyyy HH:mm:ss");
	                        Date fecha = dateFormat.parse(fechaHastaECM);
	                        filtros.setFechaHasta(fecha);
	                    } catch (java.text.ParseException e) {

	                    }
	                }
	            }
	        }
	    }

	    if (esDialog || esDialogParams) {
	        layout = "../layout/dialogViewLayout.xhtml";
	        if (esDialog) {
	            setLiteralTituloPantalla(idTramiteECM + " / " + versionTramiteECM + " - " + excepcionECM);
	        } else if (idSesionParam != null) {
	            setLiteralTituloPantalla(idSesionParam);
	        } else if (nifParam != null) {
	            setLiteralTituloPantalla(nifParam);
	        }
	        filtros.setExcepcion(excepcionECM);
	    } else if (esDialogHA) {
	        layout = "../layout/dialogViewLayout.xhtml";
	        setLiteralTituloPantalla(UtilJSF.getTitleViewNameFromClass(this.getClass()));

	        // Solo reasignamos si acabamos de crear los filtros
	        if (fechaDesdeHA != null && !fechaDesdeHA.isEmpty()) {
	            try {
	                SimpleDateFormat dateFormat = new SimpleDateFormat("dd/MM/yyyy HH:mm:ss");
	                Date fecha = dateFormat.parse(fechaDesdeHA);
	                filtros.setFechaDesde(fecha);
	            } catch (java.text.ParseException e) { }
	        }

	        if (fechaHastaHA != null && !fechaHastaHA.isEmpty()) {
	            try {
	                SimpleDateFormat dateFormat = new SimpleDateFormat("dd/MM/yyyy HH:mm:ss");
	                Date fecha = dateFormat.parse(fechaHastaHA);
	                filtros.setFechaHasta(fecha);
	            } catch (java.text.ParseException e) { }
	        }

	        if (eventoHA != null && !eventoHA.isEmpty()) {
	            try {
	                TypeEvento evento = TypeEvento.valueOf(eventoHA);
	                filtros.setEvento(evento);
	            } catch (IllegalArgumentException e) { }
	        }
	    } else {
	        layout = "../layout/mainLayout.xhtml";
	        setLiteralTituloPantalla(UtilJSF.getTitleViewNameFromClass(this.getClass()));
	    }

	    if(idSesionCorreoIncidencia != null && !idSesionCorreoIncidencia.isEmpty()) {
	        filtros.setIdSesionTramitacion(idSesionCorreoIncidencia);
	        filtros.setSortField("fecha");
	        filtros.setSortOrder("DESCENDING");
	    }

		comboIniciado = entidad != null && entidad.isModoFuncionarioHabilitado();
	}

	/**
	 * Filtrar.
	 */
	public void filtrar() {
		// Normaliza filtro
		normalizarFiltro();

		// Reinicia la fila del dataTable
		final DataTable dataTable = (DataTable) FacesContext.getCurrentInstance().getViewRoot()
				.findComponent("form:dataTable");
		dataTable.setFirst(0);

		// Buscar
		this.buscar();
	}

	private void normalizarFiltro() {
		filtros.setIdSesionTramitacion(StringUtils.trim(filtros.getIdSesionTramitacion()));
		filtros.setNif(StringUtils.trim(filtros.getNif()));
		filtros.setNombre(StringUtils.trim(filtros.getNombre()));
		filtros.setIdTramite(StringUtils.trim(filtros.getIdTramite()));
		filtros.setIdProcedimientoCP(StringUtils.trim(filtros.getIdProcedimientoCP()));
		filtros.setCodSia(filtros.getCodSia());
	}

	/** Genera texto a copiar **/
	public void generarTxt() {
		/*
		 * if (this.datoSeleccionado != null) { EventoAuditoriaTramitacion eat =
		 * this.datoSeleccionado; String txt = ""; txt += "Event: " +
		 * eat.getTipoEvento().toString() + " - " + UtilJSF.getLiteral("typeEvento." +
		 * eat.getTipoEvento()); SimpleDateFormat sdf = new
		 * SimpleDateFormat("dd/MM/yyyy HH:mm"); txt += "\nData Inici: " +
		 * sdf.format(eat.getFecha()); txt += "\nId Sessió: " +
		 * eat.getIdSesionTramitacion(); txt += "\nNIF: " + eat.getNif(); if
		 * (eat.getNombre() == null) { eat.setNombre(""); } if (eat.getApellido1() ==
		 * null) { eat.setApellido1(""); } if (eat.getApellido2() == null) {
		 * eat.setApellido2(""); } txt += "\nNom: " +
		 * eat.getNombre().concat(" ").concat(eat.getApellido1()).concat(" ").concat(eat
		 * .getApellido2()); txt += "\nTràmit: " + split(eat.getIdTramite()); txt +=
		 * "\nÁrea: " + eat.getArea(); txt += "\nVersió: " + eat.getVersionTramite();
		 * txt += "\nCod Proc Cat: " + eat.getIdProcedimientoCP(); txt += "\nCod SIA: "
		 * + eat.getIdProcedimientoSIA(); txt += "\nDescripció: " +
		 * eat.getDescripcion(); txt += "\nError: " + eat.getCodigoError();
		 *
		 * txt = txt.replaceAll("null", "");
		 *
		 * UtilJSF.addMessageContext(TypeNivelGravedad.INFO,
		 * UtilJSF.getLiteral("info.copiado.ok"));
		 *
		 * PrimeFaces.current().
		 * executeScript("document.focus; navigator.clipboard.writeText(`" + txt +
		 * "`);"); } else { UtilJSF.addMessageContext(TypeNivelGravedad.WARNING,
		 * UtilJSF.getLiteral("warning.copiar")); }
		 */
		UtilJSF.addMessageContext(TypeNivelGravedad.INFO, UtilJSF.getLiteral("info.copiado.ok"));
	}

	/**
	 * Copiado correctamente
	 */
	public void copiadoCorr(AjaxBehaviorEvent event) {

		if (StringUtils.isEmpty(portapapeles)) {
			copiadoErr(event);
		} else {
			UtilJSF.addMessageContext(TypeNivelGravedad.INFO, UtilJSF.getLiteral("info.copiado.ok"));
		}
	}

	/**
	 * @return the errorCopiar
	 */
	public final String getErrorCopiar() {
		return errorCopiar;
	}

	/**
	 * Abre dialogo sesión
	 */
	public void pantallaSesion() {
	    final Map<String, String> params = new HashMap<>();
	    String idSesion = datoSeleccionado.getIdSesionTramitacion();

	    params.put("idSesionParam", idSesion);
	    params.put("esDialogParams", "true");
	    params.put("dialogTitle", "Sesión: " + idSesion);

	    UtilJSF.openDialog(ViewAuditoriaTramites.class, TypeModoAcceso.CONSULTA, params, true, 1500, 703);
	}

	/**
	 * Abre dialogo nif
	 */
	public void pantallaNif() {
	    final Map<String, String> params = new HashMap<>();
	    String nif = datoSeleccionado.getNif();

	    params.put("nifParam", nif);
	    params.put("esDialogParams", "true");
	    params.put("dialogTitle", "NIF: " + nif);

	    UtilJSF.openDialog(ViewAuditoriaTramites.class, TypeModoAcceso.CONSULTA, params, true, 1500, 703);
	}

	/**
	 * Abre dialogo errores
	 */
	public void abrirDialogFiltroEvento() {
		final Map<String, Object> mochila = UtilJSF.getSessionBean().getMochilaDatos();
		if (filtros.getFiltroEventoAvanzado() != null) {
			mochila.put(Constantes.CLAVE_MOCHILA_FILTRO_EVENTO_AVANZADO, filtros.getFiltroEventoAvanzado());
		}
		mochila.put(Constantes.CLAVE_MOCHILA_FILTRO_AUDITORIA, new FiltroAuditoriaTramitacion(filtros));

		final Map<String, String> params = new HashMap<>();
		params.put("tipoEvento", filtros.getEvento() != null ? filtros.getEvento().name() : "");

		UtilJSF.openDialog(DialogFiltroEvento.class, TypeModoAcceso.CONSULTA, params, true, 1100, 620);
	}

    public void onDialogFiltroEventoReturn(final SelectEvent event) {
        if (event == null || event.getObject() == null) {
            return;
        }
        DialogResult result = (DialogResult) event.getObject();
        if (result.isCanceled()) {
            return;
        }
        filtros.setFiltroEventoAvanzado((FiltroEventoAvanzado) result.getResult());
		PrimeFaces.current().executeScript("document.getElementById('form:btnBuscar').click()");
    }

    /**
     * Determina si el evento es uno de los tipos de PAGO permitidos para mostrar detalle.
     */
    public boolean esEventoPagoDetalle(TypeEvento evento) {
        return evento == TypeEvento.PAGO_ELECTRONICO_VERIFICADO
            || evento == TypeEvento.PAGO_ELECTRONICO_NO_VERIFICADO
            || evento == TypeEvento.PAGO_CANCELADO;
    }

    /**
     * Determina si el evento es uno de los tipos de FIRMA permitidos para mostrar detalle.
     */
    public boolean esEventoFirmaDetalle(TypeEvento evento) {
        return evento == TypeEvento.FIRMA_FIN_OK
            || evento == TypeEvento.FIRMA_FIN_KO;
    }

    /**
     * Traduce siglas de pago y normaliza firmas para la tabla de resultados.
     */
    public String obtenerEtiquetaPropiedad(String key, String valor) {
        if (valor == null || key == null) return "";

        // Lógica para PAGO
        if ("PAGMET".equals(key) || "METODO_PAGO".equals(key)) {
            String msgKey = "";
            switch (valor) {
                case "TJ":  msgKey = "entidadPago.TJ.titulo"; break;
                case "BZ":  msgKey = "entidadPago.BZ.titulo"; break;
                case "EXT": msgKey = "entidadPago.EXT.titulo"; break;
                case "BM":  msgKey = "entidadPago.BM.titulo"; break;
                case "LC":  msgKey = "entidadPago.LC.titulo"; break;
                case "BB":  msgKey = "entidadPago.BB.titulo"; break;
                case "MKP": msgKey = "entidadPago.MKP.titulo"; break;
                case "MKX": msgKey = "entidadPago.MKX.titulo"; break;
				case "MKN": msgKey = "entidadPago.MKN.titulo"; break;
                default: return valor; // Si no es una sigla conocida, muestra el valor original
            }
            try {
                return UtilJSF.getLiteral(msgKey);
            } catch (Exception e) {
                return valor;
            }
        }

        // Lógica para FIRMA
        if ("FIRMETODO".equals(key) || "METODO_FIRMA".equals(key)) {
            String v = valor.toUpperCase();
            if (v.contains("AUTOFIRM")) return "Autofirm@";
            if (v.contains("CLAVE") || v.contains("CL@VE")) return "Cl@veFirm@";
            if (v.contains("AGIL") || v.contains("ÀGIL") || v.contains("ÁGIL")) return "Firma Àgil";
        }

        return valor;
    }

	/**
	 * @param errorCopiar the errorCopiar to set
	 */
	public final void setErrorCopiar(String errorCopiar) {
		this.errorCopiar = errorCopiar;
	}

	/**
	 * Copiado error
	 */
	public void copiadoErr(AjaxBehaviorEvent event) {
		UtilJSF.addMessageContext(TypeNivelGravedad.ERROR, UtilJSF.getLiteral("viewAuditoriaTramites.copiar"));
	}

	/**
	 * Buscar.
	 */
	private void buscar() {
		sanitarFiltros();
		// Filtra
		Long rowCount = (long) 0;
		try {
			rowCount = helpDeskService.countAuditoriaEvento(filtros);
		} catch (Exception e) {

		}

		listaDatos = new EventoAuditoriaTramitacionLazyDataModel(helpDeskService, rowCount, filtros);
		// Quitamos seleccion de dato
		datoSeleccionado = null;

	}

	private void sanitarFiltros() {
		filtros.setIdTramite(filtrarString(filtros.getIdTramite(), "[a-zA-Z0-9_-]"));
		filtros.setIdProcedimientoCP(filtrarString(filtros.getIdProcedimientoCP(), "[a-zA-Z0-9_-]"));
	}

	private String filtrarString(String var, String regex) {
		String varB = "";
		if (!var.trim().isEmpty() && var != null) {
			for (int i = 0; i < var.length(); i++) {
				if (Character.toString(var.charAt(i)).matches(regex)) {
					varB += var.charAt(i);
				}
			}
		}
		return varB;
	}

	/**
	 *
	 */
	public String split(String idComp) {
		return idComp.split("\\.")[2];
	}

	/**
	 * Consultar.
	 */
	public void consultar() {
		// Verifica si no hay fila seleccionada
		if (!verificarFilaSeleccionada())
			return;

		UtilJSF.getSessionBean().limpiaMochilaDatos();
		final Map<String, Object> mochila = UtilJSF.getSessionBean().getMochilaDatos();
		mochila.put(Constantes.CLAVE_MOCHILA_EVENTO, datoSeleccionado);

		// Añadimos objeto navegación de eventos: listado página, index, pageSize
		NavegacionEventos navegacionEventos = new NavegacionEventos();

		navegacionEventos.setEventos(listaDatos.getWrappedData());
		navegacionEventos.setPageSize(listaDatos.getPageSize());
		navegacionEventos.setFirst(listaDatos.getFirst());
		navegacionEventos.setTotal(listaDatos.getRowCount());

		mochila.put(Constantes.CLAVE_MOCHILA_EVENTO_NAVEGACION, navegacionEventos);

		// Muestra dialogo
		
		UtilJSF.openDialog(DialogAuditoriaTramites.class, TypeModoAcceso.CONSULTA, null, true, 950, 820);
	}

	/**
	 * Rc doble click.
	 */
	public void rcDobleClick() {
		consultar();
	}

	public void cambioTipoEvento(){
		comboIniciado = entidad != null && entidad.isModoFuncionarioHabilitado();
		filtros.setFiltroEventoAvanzado(null);

	}

	/**
	 * Ayuda.
	 */
	public void ayuda() {
		UtilJSF.openHelp("auditoriaTramites");
	}

	/**
	 * Ayuda.
	 */
	public void ayudaDialog() {
		if (esDialogParams) {
			UtilJSF.openHelp("auditoriaTramitesIncidencias");
		} else {
			UtilJSF.openHelp("auditoriaTramitesDialog");
		}
	}

	/**
	 * Cancelar.
	 */
	public void cerrar() {
		final DialogResult result = new DialogResult();
		result.setCanceled(true);
		UtilJSF.closeDialog(result);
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

		entidad = UtilJSF.getSessionBean().getEntidad();

		if (lista != null && !lista.isEmpty()) {
			resultado = new ArrayList<>();
			for (final Area area : lista) {
				resultado.add(area.getIdentificador());
			}
		}

		return resultado;

	}

	/**
	 * Obtiene el valor de listaDatos.
	 *
	 * @return el valor de listaDatos
	 */
	public EventoAuditoriaTramitacionLazyDataModel getListaDatos() {
		return listaDatos;
	}

	/**
	 * Establece el valor de listaDatos.
	 *
	 * @param listaDatos el nuevo valor de listaDatos
	 */
	public void setListaDatos(final EventoAuditoriaTramitacionLazyDataModel listaDatos) {
		this.listaDatos = listaDatos;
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

	public List<TypeIniciadoPor> getTiposIniciadoPor() {
		return tiposIniciadoPor;
	}

	public void setTiposIniciadoPor(List<TypeIniciadoPor> tiposIniciadoPor) {
		this.tiposIniciadoPor = tiposIniciadoPor;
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
	 * @param filtroArea the filtroArea to set
	 */
	public final void setFiltroArea(String filtroArea) {
		List<String> areasEnt = convierteListaAreas();
		if (filtroArea != null && !filtroArea.isEmpty() && areasEnt != null) {
			filtros.getListaAreas().clear();
			for (String ar : areasEnt) {
				Pattern pattern = Pattern.compile(filtroArea, Pattern.CASE_INSENSITIVE);
				Matcher matcher = pattern.matcher(ar.split("\\.")[1]);
				boolean matchFound = matcher.find();
				if (matchFound) {
					filtros.getListaAreas().add(ar);
				}
			}
		} else {
			filtros.setListaAreas(areasEnt);
		}
	}

	public final String getPortapapeles() {
		return portapapeles;
	}

	public final void setPortapapeles(String portapapeles) {
		this.portapapeles = portapapeles;
	}

	/**
	 * @return the idTramiteECM
	 */
	public String getIdTramiteECM() {
		return idTramiteECM;
	}

	/**
	 * @param idTramiteECM the idTramiteECM to set
	 */
	public void setIdTramiteECM(String idTramiteECM) {
		this.idTramiteECM = idTramiteECM;
	}

	/**
	 * @return the versionTramiteECM
	 */
	public String getVersionTramiteECM() {
		return versionTramiteECM;
	}

	/**
	 * @param versionTramiteECM the versionTramiteECM to set
	 */
	public void setVersionTramiteECM(String versionTramiteECM) {
		this.versionTramiteECM = versionTramiteECM;
	}

	/**
	 * @return the fechaDesdeECM
	 */
	public String getFechaDesdeECM() {
		return fechaDesdeECM;
	}

	/**
	 * @param fechaDesdeECM the fechaDesdeECM to set
	 */
	public void setFechaDesdeECM(String fechaDesdeECM) {
		this.fechaDesdeECM = fechaDesdeECM;
	}

	/**
	 * @return the fechaHastaECM
	 */
	public String getFechaHastaECM() {
		return fechaHastaECM;
	}

	/**
	 * @param fechaHastaECM the fechaHastaECM to set
	 */
	public void setFechaHastaECM(String fechaHastaECM) {
		this.fechaHastaECM = fechaHastaECM;
	}

	/**
	 * @return the horaDesdeECM
	 */
	public String getHoraDesdeECM() {
		return horaDesdeECM;
	}

	/**
	 * @param horaDesdeECM the horaDesdeECM to set
	 */
	public void setHoraDesdeECM(String horaDesdeECM) {
		this.horaDesdeECM = horaDesdeECM;
	}

	/**
	 * @return the layout
	 */
	public final String getLayout() {
		return layout;
	}

	/**
	 * @param layout the layout to set
	 */
	public final void setLayout(String layout) {
		this.layout = layout;
	}

	/**
	 * @return the esDialog
	 */
	public final Boolean getEsDialog() {
		return esDialog;
	}

	/**
	 * @param esDialog the esDialog to set
	 */
	public final void setEsDialog(Boolean esDialog) {
		this.esDialog = esDialog;
	}

	public Boolean getEsDialogParams() {
		return esDialogParams;
	}

	public void setEsDialogParams(Boolean esDialogParams) {
		this.esDialogParams = esDialogParams;
	}

	/**
	 * @return the excepcion
	 */
	public final String getExcepcionECM() {
		return excepcionECM;
	}

	/**
	 * @param excepcion the excepcion to set
	 */
	public final void setExcepcionECM(String excepcionECM) {
		this.excepcionECM = excepcionECM;
	}

	public String getEventoHA() {
		return eventoHA;
	}

	public void setEventoHA(String eventoHA) {
		this.eventoHA = eventoHA;
	}

	public String getFechaDesdeHA() {
		return fechaDesdeHA;
	}

	public void setFechaDesdeHA(String fechaDesdeHA) {
		this.fechaDesdeHA = fechaDesdeHA;
	}

	public String getFechaHastaHA() {
		return fechaHastaHA;
	}

	public void setFechaHastaHA(String fechaHastaHA) {
		this.fechaHastaHA = fechaHastaHA;
	}

	public Boolean getEsDialogHA() {
		return esDialogHA;
	}

	public void setEsDialogHA(Boolean esDialogHA) {
		this.esDialogHA = esDialogHA;
	}

	public String getIdSesionParam() {
		return idSesionParam;
	}

	public void setIdSesionParam(String idSesionParam) {
		this.idSesionParam = idSesionParam;
	}

	public String getNifParam() {
		return nifParam;
	}

	public void setNifParam(String nifParam) {
		this.nifParam = nifParam;
	}
	/**
	 * @return the idSesionCorreoIncidencia
	 */
	public String getIdSesionCorreoIncidencia() {
		return idSesionCorreoIncidencia;
	}

	/**
	 * @param idSesionCorreoIncidencia the idSesionCorreoIncidencia to set
	 */
	public void setIdSesionCorreoIncidencia(String idSesionCorreoIncidencia) {
		this.idSesionCorreoIncidencia = idSesionCorreoIncidencia;
	}

	public boolean isComboIniciado() {
		return comboIniciado;
	}

	public void setComboIniciado(boolean comboIniciado) {
		this.comboIniciado = comboIniciado;
	}
}

