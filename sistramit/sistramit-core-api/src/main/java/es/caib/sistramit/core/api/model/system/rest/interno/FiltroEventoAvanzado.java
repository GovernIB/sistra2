package es.caib.sistramit.core.api.model.system.rest.interno;

import java.io.Serializable;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import es.caib.sistramit.core.api.model.system.types.TypeEvento;

/**
 * Criterios avanzados de filtrado de eventos de auditoria. Se rellena desde el
 * dialogo de filtro de evento y se aplica al buscar a traves de
 * FiltroEventoAuditoria.filtroEventoAvanzado.
 *
 * Los eventos de tipo ERROR no tienen en cuenta sus propiedades.
 *
 * @author Indra
 *
 */
@SuppressWarnings("serial")
public class FiltroEventoAvanzado implements Serializable {

	/** Tipo de evento seleccionado. */
	private TypeEvento tipoEvento;

	/** Codigos de error (solo para tipoEvento ERROR). */
	private List<String> codigosError;

	/** Pares clave/valor de las propiedades del evento (no aplica a ERROR). */
	private Map<String, String> propiedades = new LinkedHashMap<String, String>();

	/** Texto a buscar en la traza de error (LOG_ERRDET). */
	private String traza;

	/** Texto a buscar en la descripcion del evento (LOG_EVEDES). */
	private String descripcion;

	public FiltroEventoAvanzado() {
		super();
	}

	public TypeEvento getTipoEvento() {
		return tipoEvento;
	}

	public void setTipoEvento(final TypeEvento tipoEvento) {
		this.tipoEvento = tipoEvento;
	}

	public List<String> getCodigosError() {
		return codigosError;
	}

	public void setCodigosError(final List<String> codigosError) {
		this.codigosError = codigosError;
	}

	public Map<String, String> getPropiedades() {
		return propiedades;
	}

	public void setPropiedades(final Map<String, String> propiedades) {
		this.propiedades = propiedades;
	}

	public String getTraza() {
		return traza;
	}

	public void setTraza(final String traza) {
		this.traza = traza;
	}

	public String getDescripcion() {
		return descripcion;
	}

	public void setDescripcion(final String descripcion) {
		this.descripcion = descripcion;
	}
}
