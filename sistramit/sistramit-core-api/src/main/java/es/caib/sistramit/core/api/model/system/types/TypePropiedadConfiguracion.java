package es.caib.sistramit.core.api.model.system.types;

/**
 * Propiedades configuración.
 *
 * @author Indra
 *
 */
public enum TypePropiedadConfiguracion {

	// TODO REVISAR NOMBRES PROPIEDADES

	/** Entorno. */
	ENTORNO("entorno"),
	/** Versión. */
	VERSION("sistra2.version"),
	/** Ficheros externos. */
	PATH_FICHEROS_EXTERNOS("ficherosExternos.path"),

	/** STG Url. */
	SISTRAGES_URL("sistrages.url"),
	/** STG Url. */
	SISTRAGES_USR("sistrages.usr"),
	/** STG Url. */
	SISTRAGES_PWD("sistrages.pwd"),
	/** STG Timeout habilitado. */
	SISTRAGES_TIMEOUT_HABILITAR("sistrages.timeoutHabilitar"),
	/** STG Timeout. */
	SISTRAGES_TIMEOUT("sistrages.timeout"),

	/** Url asistente. */
	SISTRAMIT_URL("sistramit.url"),
	/** Idiomas soportados. */
	IDIOMAS_SOPORTADOS("sistramit.idiomas"),

	/** Anexo formulario soporte: extensiones. */
	ANEXO_SOPORTE_EXTENSIONES("sistramit.anexoSoporte.extensiones"),
	/** Anexo formulario soporte: tamaño. */
	ANEXO_SOPORTE_TAMANYO("sistramit.anexoSoporte.tamanyo"),

	/** Tamaño total anexos en paso anexar. */
	ANEXOS_TAMANYO_TOTAL("sistramit.anexos.tamanyoMaximo"),

	/** Anexo trámite: indica extensiones permitidas (separadas por ","). */
	ANEXOS_EXTENSIONES_PERMITIDAS("sistramit.anexos.extensionesPermitidas"),

	/**
	 * Anexo trámite: indica si cuando se anexa firmado debe ser LTV (sello tiempo):
	 * boolean.
	 */
	ANEXOS_ANEXOFIRMADO_LTV("sistramit.anexos.anexoFirmado.PADES_LTV"),

	/**
	 * Realiza chequeo de si los datos de persistencia del paso se corresponden con
	 * los almacenados en BBDD (true/false). Una vez depurada la aplicacion se puede
	 * deshabilitar
	 */
	CHECK_PERSISTENCIA_POSTACCION("sistramit.checkPersistenciaPostAccion"),
	/** Timeout sesión web (minutos). */
	TIMEOUT_SESION_WEB("sesionweb.timeout"),
	/**
	 * Timeout autenticación tickets (segundos): tiempo permitido desde la
	 * generación del ticket hasta que se consume.
	 */
	TIMEOUT_TICKET("sistramit.ticket.timeout"),
	/** Prefijo plugin. */
	PLUGINS_PREFIJO("plugins.prefix"),

	/** Max. número a recuperar. */
	PERDIDA_CLAVE_NUMMAXTRAMITES("sistrahelp.perdidaClave.numMaxTramites"),
	/** Máximo número de valores a devolver en el filtro de eventos. */
	FILTRO_EVENTO_MAX_VALORES("sistrahelp.filtroEvento.maxValores"),
	/** Máximo número de registros (más recientes) a analizar por tipo de evento en el filtro de eventos. */
	FILTRO_EVENTO_MAX_REGISTROS("sistrahelp.filtroEvento.maxRegistros"),
	/**
	 * Propiedades en la purga.
	 */
	/** Tiempos de purgado. **/
	PURGA_ERRORES_INTERNOS("sistramit.purga.erroresInternos"),
	/** Tiempo (minutos) tras el cual seran borradas las sesiones de formularios */
	PURGA_SESION_FORMULARIOS_FINALIZADOS("sistramit.purga.formulario.fin"),
	/**
	 * Tiempo (minutos) tras el cual seran borradas las sesiones de formularios, si
	 * la sesion de formulario no esta finalizada
	 */
	PURGA_SESION_FORMULARIOS_NO_FINALIZADOS("sistramit.purga.formulario.nofin"),
	/** Tiempo (minutos) tras el cual seran borradas las sesiones de pagos tras su finalización */
	PURGA_PAGOS_FINALIZADOS("sistramit.purga.pago.fin"),
	/**
	 * Tiempo (minutos) tras el cual seran borradas las sesiones de pagos, si la sesion de
	 * pago no esta finalizada
	 */
	PURGA_PAGOS_NO_FINALIZADOS("sistramit.purga.pago.nofin"),
	/**
	 * Tiempo (horas) tras su fecha de finalizacion tras el cual un tramite
	 * finalizado sera purgado.
	 */
	PURGA_FINALIZADOS("sistramit.purga.finalizado"),
	/**
	 * Tiempo (horas) tras su fecha de ultimo acceso tras el cual seran purgados los
	 * tramites no persistentes no finalizados.
	 */
	PURGA_NO_PERSISTENTES("sistramit.purga.noPersistente"),

	/**
	 * Tiempo (días) tras su fecha de ultimo acceso tras el cual seran purgados los
	 * tramites persistentes que no tienen fecha de caducidad.
	 */
	PURGA_PERSISTENTES_SIN_CADUCIDAD("sistramit.purga.persistenteSinCaducidad"),
	/**
	 * Tiempo (horas) tras su fecha de caducidad tras el cual seran purgados los
	 * tramites persistentes caducados.
	 */
	PURGA_CADUCADOS("sistramit.purga.caducados"),
	/**
	 * Tiempo (horas) tras que las invalidaciones de tramites y dominios se purgan,
	 * debe ser mayor que el TimeToLive (o si existe el TimeToIdle) de las caches de
	 * tramites y dominios.
	 */
	PURGA_INVALIDACIONES("sistramit.purga.invalidaciones"),
	/**
	 * Dias despues de la ultima modificacion del tramite tras los cuales se borrara
	 * tramite pendiente de purgar por pago realizado.
	 */
	PURGA_PENDIENTE_PURGA_PAGO("sistramit.purga.pendientePurgaPago"),
	/**
	 * Tiempo (dias) tras su fecha de purgado tras el cual seran definitivamente
	 * borrados los purgados.
	 **/
	PURGA_PURGADOS("sistramit.purga.purgados"),
	/**
	 * Verifica si los datos pasados por la url coinciden con la información
	 * existente en el catalogo de procedimientos (ROLSAC)
	 */
	VERIFICAR_TRAMITE_CATALOGO("catalogoProcedimientos.verificarTramite"),
	/** Motor de scripting. */
	SCRIPT_ENGINE("scriptEngine"),
	/** Iframe firma width. */
	IFRAME_FIRMA_WIDTH("iframeFirmaWidth"),
	/** Iframe firma heigth. */
	IFRAME_FIRMA_HEIGHT("iframeFirmaHeight"),
	/** Formulario: carácteres búsqueda.. */
	FORM_NUMCHARS_BUSQUEDA("formularioNumCharsBusqueda"),


	/** Iframe digitalización height. */
	IFRAME_DIGITALIZACION_WIDTH("iframeDigitalizacionWidth"),
	/** Iframe digitalización height. */
	IFRAME_DIGITALIZACION_HEIGHT("iframeDigitalizacionHeight"),

	/** Sistrahelp view url. **/
	SISTRAHELP_VIEW_URL("sistrahelp.view.url"),

	/** Control concurrencia registrar (por instancia de STT). */
	REGISTRO_CONTROL_CONCURRENCIA("registro.controlConcurrencia");

	/**
	 * Valor como string.
	 */
	private final String stringValue;

	/**
	 * Constructor.
	 *
	 * @param valueStr
	 *                     Valor como string.
	 */
	private TypePropiedadConfiguracion(final String valueStr) {
		stringValue = valueStr;
	}

	@Override
	public String toString() {
		return stringValue;
	}

	/**
	 * Obtiene enum desde string.
	 *
	 * @param text
	 *                 string
	 * @return TypeSiNo
	 */
	public static TypePropiedadConfiguracion fromString(final String text) {
		TypePropiedadConfiguracion respuesta = null;
		if (text != null) {
			for (final TypePropiedadConfiguracion b : TypePropiedadConfiguracion.values()) {
				if (text.equalsIgnoreCase(b.toString())) {
					respuesta = b;
					break;
				}
			}
		}
		return respuesta;
	}

}
