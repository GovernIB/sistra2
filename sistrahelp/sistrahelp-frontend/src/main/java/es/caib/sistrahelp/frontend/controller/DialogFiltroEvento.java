package es.caib.sistrahelp.frontend.controller;

import es.caib.sistrahelp.core.api.model.Area;
import es.caib.sistrahelp.core.api.model.FiltroAuditoriaTramitacion;
import es.caib.sistrahelp.core.api.model.FiltroEventoAvanzado;
import es.caib.sistrahelp.core.api.model.comun.Constantes;
import es.caib.sistrahelp.core.api.model.types.TypeEvento;
import es.caib.sistrahelp.core.api.service.HelpDeskService;
import es.caib.sistrahelp.frontend.model.DialogResult;
import es.caib.sistrahelp.frontend.model.types.TypeModoAcceso;
import es.caib.sistrahelp.frontend.model.types.TypeNivelGravedad;
import es.caib.sistrahelp.frontend.util.UtilJSF;

import javax.faces.bean.ManagedBean;
import javax.faces.bean.ViewScoped;
import javax.inject.Inject;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.stream.Collectors;

import org.apache.commons.lang3.SerializationUtils;

/**
 * Dialogo de filtro avanzado de eventos de auditoria.
 *
 * Al abrir, si el padre dejo un FiltroEventoAvanzado en la mochila de sesion
 * (clave {@link Constantes#CLAVE_MOCHILA_FILTRO_EVENTO_AVANZADO}), se carga para
 * reeditarlo. Al aceptar devuelve el filtro en DialogResult.result.
 */
@ManagedBean
@ViewScoped
public class DialogFiltroEvento extends DialogControllerBase {

	private static final String TIPO_ERROR = TypeEvento.ERROR.name();
	private static final String TIPO_DATO_CLAVE = "CLAVE_PROPIEDAD";
	private static final String TIPO_DATO_VALOR = "VALOR_PROPIEDAD";

	@Inject
	private HelpDeskService helpDeskService;

	/** Nombre del TypeEvento seleccionado. */
	private String tipoEvento;

	private List<String> codigosErrorDisponibles = new ArrayList<>();
	private List<String> codigosErrorSeleccionados = new ArrayList<>();
	/** Seleccion provisional del subdialogo "Añadir error" hasta confirmar. */
	private Map<String, Boolean> codigosErrorMarcados = new HashMap<>();
	private String filtroError;

	private List<String> clavesPropiedad = new ArrayList<>();
	/** Cache de valores sugeridos por clave de propiedad para el tipo actual. */
	private Map<String, List<String>> valoresPorClave = new HashMap<>();

	private boolean checkCodigos;
	private boolean checkPropiedades;
	private boolean checkTraza;
	private String traza;

	private boolean checkDescripcion;
	private String descripcion;

	private List<FilaPropiedad> propiedades = new ArrayList<>();

	/** Filtro de auditoria del padre (fechas, areas...), el mismo que usa la pantalla. */
	private FiltroAuditoriaTramitacion filtroAuditoria;

	/**
	 * Inicializacion. Recupera el filtro de la mochila (si existe) y lo quita de
	 * ella; se trabaja sobre una copia para que cancelar no lo altere.
	 */
	public void init() {
		final SessionBean sessionBean = UtilJSF.getSessionBean();
		final Object guardado = sessionBean.getMochilaDatos().get(Constantes.CLAVE_MOCHILA_FILTRO_EVENTO_AVANZADO);
		sessionBean.limpiaMochilaDatos(Constantes.CLAVE_MOCHILA_FILTRO_EVENTO_AVANZADO);

		final Object filtroPadre = sessionBean.getMochilaDatos().get(Constantes.CLAVE_MOCHILA_FILTRO_AUDITORIA);
		sessionBean.limpiaMochilaDatos(Constantes.CLAVE_MOCHILA_FILTRO_AUDITORIA);
		this.filtroAuditoria = filtroPadre instanceof FiltroAuditoriaTramitacion
				? new FiltroAuditoriaTramitacion((FiltroAuditoriaTramitacion) filtroPadre)
				: new FiltroAuditoriaTramitacion(convierteListaAreas(), false);

		if (guardado instanceof FiltroEventoAvanzado) {
			final FiltroEventoAvanzado previo = SerializationUtils.clone((FiltroEventoAvanzado) guardado);
			this.tipoEvento = previo.getTipoEvento() != null ? previo.getTipoEvento().name() : null;
			this.codigosErrorSeleccionados = previo.getCodigosError() != null
					? new ArrayList<>(previo.getCodigosError()) : new ArrayList<>();
			this.checkTraza = previo.getTraza() != null && !previo.getTraza().isEmpty();
			this.traza = previo.getTraza();
			this.checkDescripcion = previo.getDescripcion() != null && !previo.getDescripcion().isEmpty();
			this.descripcion = previo.getDescripcion();
			this.propiedades = new ArrayList<>();
			if (previo.getPropiedades() != null) {
				for (Map.Entry<String, String> e : previo.getPropiedades().entrySet()) {
					this.propiedades.add(new FilaPropiedad(e.getKey(), e.getValue()));
				}
			}
		}

		this.checkCodigos = !codigosErrorSeleccionados.isEmpty();
		this.checkPropiedades = !propiedades.isEmpty();

		if (tipoEvento == null) {
			return;
		}
		cargarDatosTipo();
	}

	/**
	 * Cambio de tipo de evento: limpia criterios y carga los datos del tipo.
	 */
	public void cambiarTipo() {
		this.codigosErrorSeleccionados = new ArrayList<>();
		this.checkCodigos = false;
		this.checkPropiedades = false;
		this.checkTraza = false;
		this.traza = null;
		this.checkDescripcion = false;
		this.descripcion = null;
		this.propiedades = new ArrayList<>();
		this.codigosErrorDisponibles = new ArrayList<>();
		this.clavesPropiedad = new ArrayList<>();
		cargarDatosTipo();
	}

	/**
	 * Abre el subdialogo "Añadir error" partiendo de la seleccion actual.
	 */
	public void abrirAnadirError() {
		this.codigosErrorMarcados = new HashMap<>();
		for (String codigo : codigosErrorSeleccionados) {
			codigosErrorMarcados.put(codigo, Boolean.TRUE);
		}
		this.filtroError = null;
	}

	/**
	 * Codigos de error disponibles que cumplen el texto de busqueda.
	 */
	public List<String> getCodigosErrorFiltrados() {
		if (filtroError == null || filtroError.trim().isEmpty()) {
			return codigosErrorDisponibles;
		}
		final String filtro = filtroError.trim().toLowerCase(Locale.ROOT);
		return codigosErrorDisponibles.stream()
				.filter(c -> c != null && c.toLowerCase(Locale.ROOT).contains(filtro))
				.collect(Collectors.toList());
	}

	/**
	 * Marca o desmarca los codigos de error visibles en el subdialogo.
	 */
	public void marcarErroresFiltrados(final boolean marcar) {
		for (String codigo : getCodigosErrorFiltrados()) {
			codigosErrorMarcados.put(codigo, marcar);
		}
	}

	/**
	 * Confirma la seleccion del subdialogo y la aplica al filtro, en el orden de la lista.
	 */
	public void confirmarAnadirError() {
		final List<String> nuevos = new ArrayList<>();
		for (String codigo : codigosErrorDisponibles) {
			if (Boolean.TRUE.equals(codigosErrorMarcados.get(codigo))) {
				nuevos.add(codigo);
			}
		}
		this.codigosErrorSeleccionados = nuevos;
		this.checkCodigos = !nuevos.isEmpty();
	}

	public void addPropiedad() {
		propiedades.add(new FilaPropiedad("", ""));
	}

	public void quitarPropiedad(final FilaPropiedad fila) {
		propiedades.remove(fila);
	}

	public void quitarCodigoError(final String codigo) {
		codigosErrorSeleccionados.remove(codigo);
	}

	public List<String> getClavesPropiedad() {
		return clavesPropiedad;
	}

	/**
	 * Sugerencias de clave de propiedad a partir del texto escrito (contiene, sin distinguir mayusculas).
	 */
	public List<String> completarClaves(final String query) {
		return filtrarPorTexto(clavesPropiedad, query);
	}

	/**
	 * Carga los valores sugeridos de la fila segun su clave (VALOR_PROPIEDAD), con cache por clave.
	 */
	public void cargarValoresFila(final FilaPropiedad fila) {
		final String clave = limpiar(fila.getClave());
		if (tipoEvento == null || clave == null) {
			fila.setValoresSugeridos(new ArrayList<>());
			return;
		}
		List<String> valores = valoresPorClave.get(clave);
		if (valores == null) {
			valores = helpDeskService.listarValoresFiltroEvento(tipoEvento, TIPO_DATO_VALOR, clave,
					new FiltroAuditoriaTramitacion(filtroAuditoria));
			valores = valores != null ? valores : new ArrayList<>();
			valoresPorClave.put(clave, valores);
		}
		fila.setValoresSugeridos(valores);
	}

	private static List<String> filtrarPorTexto(final List<String> origen, final String query) {
		final String texto = query == null ? "" : query.trim().toLowerCase(Locale.ROOT);
		return origen.stream()
				.filter(v -> v != null && v.toLowerCase(Locale.ROOT).contains(texto))
				.collect(Collectors.toList());
	}

	/**
	 * Aceptar: valida y devuelve el filtro construido.
	 */
	public void aceptar() {
		final FiltroEventoAvanzado filtro = construirFiltro();
		if (filtro == null) {
			UtilJSF.addMessageContext(TypeNivelGravedad.ERROR, UtilJSF.getLiteral("dialogFiltroEvento.error.sinCriterio"));
			return;
		}

		final DialogResult result = new DialogResult();
		result.setModoAcceso(TypeModoAcceso.valueOf(modoAcceso));
		result.setCanceled(false);
		result.setResult(filtro);
		UtilJSF.closeDialog(result);
	}

	/**
	 * Cancelar.
	 */
	public void cerrar() {
		final DialogResult result = new DialogResult();
		result.setModoAcceso(TypeModoAcceso.valueOf(modoAcceso));
		result.setCanceled(true);
		UtilJSF.closeDialog(result);
	}

	public void ayuda() {
		UtilJSF.openHelp("dialogFiltroEvento");
	}

	private FiltroEventoAvanzado construirFiltro() {
		if (getTipoEvento() == null) {
			return null;
		}
		final FiltroEventoAvanzado filtro = new FiltroEventoAvanzado();
		filtro.setTipoEvento(TypeEvento.valueOf(tipoEvento));

		final String trazaValor = checkTraza ? limpiar(traza) : null;
		final String descripcionValor = checkDescripcion ? limpiar(descripcion) : null;
		filtro.setTraza(trazaValor);
		filtro.setDescripcion(descripcionValor);

		if (esError()) {
			final List<String> codigos = checkCodigos && codigosErrorSeleccionados != null
					? new ArrayList<>(codigosErrorSeleccionados) : new ArrayList<>();
			filtro.setCodigosError(codigos);
			filtro.setPropiedades(new LinkedHashMap<>());
		} else {
			final Map<String, String> props = new LinkedHashMap<>();
			for (FilaPropiedad fila : checkPropiedades ? propiedades : Collections.<FilaPropiedad>emptyList()) {
				final String clave = limpiar(fila.getClave());
				if (clave != null) {
					props.put(clave, fila.getValor() != null ? fila.getValor() : "");
				}
			}
			filtro.setCodigosError(new ArrayList<>());
			filtro.setPropiedades(props);
		}
		return filtro;
	}

	/**
	 * Carga los datos que dependen del tipo: codigos de error o claves de propiedad.
	 */
	private void cargarDatosTipo() {
		this.valoresPorClave = new HashMap<>();
		if (tipoEvento == null || tipoEvento.trim().isEmpty()) {
			this.codigosErrorDisponibles = new ArrayList<>();
			this.clavesPropiedad = new ArrayList<>();
			return;
		}
		if (esError()) {
			final List<String> codigos = helpDeskService.obtenerListaErroresAuditoria(filtroAuditoria.isErrorPlataforma(),
					new FiltroAuditoriaTramitacion(filtroAuditoria));
			this.codigosErrorDisponibles = codigos != null ? codigos : new ArrayList<>();
		} else {
			final List<String> claves = helpDeskService.listarValoresFiltroEvento(tipoEvento, TIPO_DATO_CLAVE, null,
					new FiltroAuditoriaTramitacion(filtroAuditoria));
			this.clavesPropiedad = claves != null ? claves : new ArrayList<>();
		}
	}

	/**
	 * Areas de la entidad en sesion, con el mismo criterio que la pantalla de auditoria.
	 */
	private List<String> convierteListaAreas() {
		final List<Area> lista = UtilJSF.getSessionBean().getListaAreasEntidad();
		if (lista == null || lista.isEmpty()) {
			return null;
		}
		return lista.stream().map(Area::getIdentificador).collect(Collectors.toList());
	}

	public String getFiltroError() {
		return filtroError;
	}

	public void setFiltroError(final String filtroError) {
		this.filtroError = filtroError;
	}

	/** Estado marcado/desmarcado por codigo en el subdialogo, enlazado a cada checkbox. */
	public Map<String, Boolean> getCodigosErrorMarcados() {
		return codigosErrorMarcados;
	}

	private static String limpiar(final String texto) {
		return texto == null || texto.trim().isEmpty() ? null : texto.trim();
	}

	public boolean isEsError() {
		return esError();
	}

	private boolean esError() {
		return TIPO_ERROR.equals(tipoEvento);
	}

	/**
	 * En plataforma solo se muestran los tipos de evento de plataforma del padre.
	 */
	public List<String> getTiposEvento() {
		if (filtroAuditoria != null && filtroAuditoria.isErrorPlataforma()
				&& filtroAuditoria.getTiposEventos() != null && !filtroAuditoria.getTiposEventos().isEmpty()) {
			return filtroAuditoria.getTiposEventos().stream().map(Enum::name).collect(Collectors.toList());
		}
		return Arrays.stream(TypeEvento.values()).map(Enum::name).collect(Collectors.toList());
	}

	/**
	 * Etiqueta visible de un tipo de evento con el formato "CODIGO - Descripcion".
	 */
	public String getEtiquetaTipoEvento(final String nombreTipo) {
		final TypeEvento tipo = TypeEvento.valueOf(nombreTipo);
		return tipo + " - " + UtilJSF.getLiteral("typeEvento." + tipo);
	}

	public String getTipoEvento() {
		return tipoEvento == null || tipoEvento.trim().isEmpty() ? null : tipoEvento;
	}

	public void setTipoEvento(final String tipoEvento) {
		this.tipoEvento = tipoEvento == null || tipoEvento.trim().isEmpty() ? null : tipoEvento;
	}

	public List<String> getCodigosErrorDisponibles() {
		return codigosErrorDisponibles;
	}

	public List<String> getCodigosErrorSeleccionados() {
		return codigosErrorSeleccionados;
	}

	public void setCodigosErrorSeleccionados(final List<String> codigosErrorSeleccionados) {
		this.codigosErrorSeleccionados = codigosErrorSeleccionados;
	}

	public boolean isCheckCodigos() {
		return checkCodigos;
	}

	public void setCheckCodigos(final boolean checkCodigos) {
		this.checkCodigos = checkCodigos;
	}

	public boolean isCheckPropiedades() {
		return checkPropiedades;
	}

	public void setCheckPropiedades(final boolean checkPropiedades) {
		this.checkPropiedades = checkPropiedades;
	}

	public boolean isCheckTraza() {
		return checkTraza;
	}

	public void setCheckTraza(final boolean checkTraza) {
		this.checkTraza = checkTraza;
	}

	public String getTraza() {
		return traza;
	}

	public void setTraza(final String traza) {
		this.traza = traza;
	}

	public boolean isCheckDescripcion() {
		return checkDescripcion;
	}

	public void setCheckDescripcion(final boolean checkDescripcion) {
		this.checkDescripcion = checkDescripcion;
	}

	public String getDescripcion() {
		return descripcion;
	}

	public void setDescripcion(final String descripcion) {
		this.descripcion = descripcion;
	}

	public List<FilaPropiedad> getPropiedades() {
		return propiedades;
	}

	/**
	 * Fila editable clave/valor de una propiedad de evento.
	 */
	public static class FilaPropiedad {

		private String clave;
		private String valor;
		private List<String> valoresSugeridos = new ArrayList<>();

		public FilaPropiedad() {
		}

		public FilaPropiedad(final String clave, final String valor) {
			this.clave = clave;
			this.valor = valor;
		}

		/**
		 * Sugerencias de valor a partir del texto escrito, filtradas en memoria sobre los valores ya cargados.
		 */
		public List<String> completarValores(final String query) {
			return filtrarPorTexto(valoresSugeridos, query);
		}

		public List<String> getValoresSugeridos() {
			return valoresSugeridos;
		}

		public void setValoresSugeridos(final List<String> valoresSugeridos) {
			this.valoresSugeridos = valoresSugeridos;
		}

		public String getClave() {
			return clave;
		}

		public void setClave(final String clave) {
			this.clave = clave;
		}

		public String getValor() {
			return valor;
		}

		public void setValor(final String valor) {
			this.valor = valor;
		}
	}
}
