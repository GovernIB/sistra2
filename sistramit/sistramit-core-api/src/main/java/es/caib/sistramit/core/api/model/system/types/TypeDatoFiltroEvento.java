package es.caib.sistramit.core.api.model.system.types;

/**
 * Tipos de dato que se pueden obtener para rellenar un filtro sobre los
 * eventos de auditoría.
 *
 * @author Indra
 *
 */
public enum TypeDatoFiltroEvento {

	/** Códigos de error (LOG_ERRCOD) del evento. */
	CODIGO_ERROR,
	/** Claves de las propiedades (LOG_EVEDET) del evento. */
	CLAVE_PROPIEDAD,
	/** Valores de una propiedad (LOG_EVEDET) del evento para una clave. */
	VALOR_PROPIEDAD;

}
