package es.caib.sistramit.core.service.test;

import java.io.IOException;
import java.io.InputStream;
import java.io.UnsupportedEncodingException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import es.caib.sistramit.core.api.model.comun.ResultadoProcesoProgramado;
import es.caib.sistramit.core.api.model.flujo.*;
import es.caib.sistramit.core.api.model.formulario.*;
import es.caib.sistramit.core.api.model.security.types.TypeQAA;
import es.caib.sistramit.core.api.model.system.rest.externo.InfoAccesoFH;
import es.caib.sistramit.core.api.model.system.rest.externo.InfoTicketAcceso;
import es.caib.sistramit.core.api.model.system.rest.externo.InfoTramiteFH;
import es.caib.sistramit.core.api.model.system.types.TypeTicketAcceso;
import es.caib.sistramit.core.api.service.*;
import org.apache.commons.io.IOUtils;
import org.apache.commons.lang3.StringUtils;
import org.junit.BeforeClass;
import org.junit.FixMethodOrder;
import org.junit.Test;
import org.junit.runners.MethodSorters;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.annotation.Rollback;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.Assert;

import es.caib.sistramit.core.api.model.comun.types.TypeSiNo;
import es.caib.sistramit.core.api.model.flujo.types.TypeAccionPasoAnexar;
import es.caib.sistramit.core.api.model.flujo.types.TypeAccionPasoGuardar;
import es.caib.sistramit.core.api.model.flujo.types.TypeAccionPasoPagar;
import es.caib.sistramit.core.api.model.flujo.types.TypeAccionPasoRegistrar;
import es.caib.sistramit.core.api.model.flujo.types.TypeAccionPasoRellenar;
import es.caib.sistramit.core.api.model.flujo.types.TypeFormulario;
import es.caib.sistramit.core.api.model.flujo.types.TypePaso;
import es.caib.sistramit.core.api.model.flujo.types.TypePresentacion;
import es.caib.sistramit.core.api.model.flujo.types.TypeResultadoRegistro;
import es.caib.sistramit.core.api.model.security.InfoLoginTramite;
import es.caib.sistramit.core.api.model.security.SesionInfo;
import es.caib.sistramit.core.api.model.security.UsuarioAutenticadoInfo;
import es.caib.sistramit.core.api.model.security.types.TypeAutenticacion;
import es.caib.sistramit.core.api.model.security.types.TypeMetodoAutenticacion;
import es.caib.sistramit.core.service.component.formulario.interno.utils.UtilsFormularioInterno;
import es.caib.sistramit.core.service.model.formulario.XmlFormulario;
import es.caib.sistramit.core.service.test.mock.SistragesMock;
import es.caib.sistramit.core.service.util.UtilsFormulario;

//TODO Meter en test la funcionalidad que se pueda: convertir pdf,
//anexar firmado, script validacion, anexos dinamicos, opcionales,...

/**
 * Testing capa de negocio de tramitación (flujo trámite normalizado tipo
 * trámite con toda la casuística).
 *
 * FORZAMOS A NO HACER ROLLBACK DESPUES DE CADA TESTS, PORQUE H2 TIENE PROBLEMAS CON DIFERENTES TX (NO SE VEN CAMBIOS ENTRE ELLAS)
 * Y NO SE PUEDE PROBAR EN EL MISMO TEST REGISTRAR UN TRAMITE Y LANZAR UN PROCESO.
 *
 * @author Indra
 */
@FixMethodOrder(MethodSorters.NAME_ASCENDING)
@Transactional(isolation = Isolation.READ_COMMITTED)
@Rollback(false)
public class FlujoTramiteServiceTest extends BaseDbUnit {

	/** Flujo tramitación. */
	@Autowired
	private FlujoTramitacionService flujoTramitacionService;

	/** Flujo formulario. */
	@Autowired
	private FlujoFormularioInternoService flujoFormularioInternoService;

	/** Servicio seguridad. */
	@Autowired
	private SecurityService securityService;

	/** Entrega service. */
	@Autowired
	private EntregaService entregaService;

	/** Api externa service. */
	@Autowired
	private RestApiExternaService restApiExternaService;

	/** Registro isolated service. */
	@Autowired
	private RegistroIsolatedService registroIsolatedService;

	/** Url inicio. */
	private static final String URL_INICIO = "localhost:8080/sistramitfront/asistente/iniciarTramite.html?tramite="
			+ SistragesMock.ID_TRAMITE + "&version=" + SistragesMock.VERSION_TRAMITE + "&idioma=" + SistragesMock.IDIOMA
			+ "&idTramiteCatalogo=" + SistragesMock.ID_TRAMITE_CP;

	/** Publicación JNDI Datasource y creación de BBDD en memoria. */
	@BeforeClass
	public static void setUpClass() throws Exception {
		JndiBean.doSetup();
	}

	/**
	 * Verificación login autenticado: Se verifica proceso de login autenticado.
	 */
	@Test
	public void test1_loginAutenticado() {
		final UsuarioAutenticadoInfo usuarioAutenticadoInfo = loginSimulado(TypeAutenticacion.AUTENTICADO);
		Assert.isTrue(
				usuarioAutenticadoInfo != null
						&& usuarioAutenticadoInfo.getAutenticacion() == TypeAutenticacion.AUTENTICADO,
				"No se ha autenticado correctamente");
		this.logger.info("Autenticado: " + usuarioAutenticadoInfo.getNif() + " - " + usuarioAutenticadoInfo.getNombre()
				+ " " + usuarioAutenticadoInfo.getApellido1() + " " + usuarioAutenticadoInfo.getApellido2());
	}

	/** Verificación login anonimo. */
	@Test
	public void test2_loginAnonimo() {
		final UsuarioAutenticadoInfo usuarioAutenticadoInfo = loginSimulado(TypeAutenticacion.ANONIMO);
		Assert.isTrue(
				usuarioAutenticadoInfo != null
						&& usuarioAutenticadoInfo.getAutenticacion() == TypeAutenticacion.ANONIMO,
				"No se ha autenticado correctamente");
		this.logger.info("Autenticado anonimo");
	}

	/**
	 * Carga trámite autenticado: verificación de recarga de un trámite autenticado
	 * desde la sesión activa (p.e. tras un error) o carga de un trámite autenticado
	 * (p.e. desde carpeta ciudadana).
	 */
	@Test
	public void test3_cargaTramiteAutenticado() {

		DetalleTramite dt = null;

		// Simula login autenticado
		final UsuarioAutenticadoInfo usuarioAutenticadoInfo = loginSimulado(TypeAutenticacion.AUTENTICADO);

		// Iniciar trámite
		final Map<String, String> parametrosInicio = new HashMap<>();

		final String idSesionTramitacion = flujoTramitacionService.iniciarTramite(usuarioAutenticadoInfo,
				SistragesMock.ID_TRAMITE, SistragesMock.VERSION_TRAMITE, SistragesMock.IDIOMA,
				SistragesMock.ID_TRAMITE_CP, false, URL_INICIO, parametrosInicio);
		Assert.isTrue(idSesionTramitacion != null, "No se devuelve id sesion tramitacion");

		// Recargar trámite (dentro sesion)
		flujoTramitacionService.recargarTramite(idSesionTramitacion, usuarioAutenticadoInfo);
		dt = flujoTramitacionService.obtenerDetalleTramite(idSesionTramitacion);
		Assert.isTrue(idSesionTramitacion.equals(dt.getTramite().getIdSesion()),
				"No se devuelve id sesion tramitacion");

		// Cargar trámite (fuera sesion)
		flujoTramitacionService.cargarTramite(idSesionTramitacion, usuarioAutenticadoInfo);
		dt = flujoTramitacionService.obtenerDetalleTramite(idSesionTramitacion);
		Assert.isTrue(idSesionTramitacion.equals(dt.getTramite().getIdSesion()),
				"No se devuelve id sesion tramitacion");

	}

	/**
	 * Carga trámite anónimo: verificación de recarga de un trámite anónimo desde la
	 * sesión activa (p.e. tras un error) o carga de un trámite a partir de la clave
	 * de tramitación .
	 */
	@Test
	public void test4_cargaTramiteAnonimo() {

		DetalleTramite dt = null;

		// Simula login anonimo
		final UsuarioAutenticadoInfo usuarioAutenticadoInfo = loginSimulado(TypeAutenticacion.ANONIMO);

		// Iniciar trámite
		final Map<String, String> parametrosInicio = new HashMap<>();
		final String idSesionTramitacion = flujoTramitacionService.iniciarTramite(usuarioAutenticadoInfo,
				SistragesMock.ID_TRAMITE, SistragesMock.VERSION_TRAMITE, SistragesMock.IDIOMA,
				SistragesMock.ID_TRAMITE_CP, false, URL_INICIO, parametrosInicio);
		Assert.isTrue(idSesionTramitacion != null, "No se devuelve id sesion tramitacion");

		// Recargar trámite (dentro sesion)
		flujoTramitacionService.recargarTramite(idSesionTramitacion, usuarioAutenticadoInfo);
		dt = flujoTramitacionService.obtenerDetalleTramite(idSesionTramitacion);
		Assert.isTrue(idSesionTramitacion.equals(dt.getTramite().getIdSesion()),
				"No se devuelve id sesion tramitacion");

		// Cargar trámite mediante clave tramitacion (fuera sesion)
		final InfoLoginTramite infoLogin = securityService.obtenerInfoLoginTramite(idSesionTramitacion);
		Assert.isTrue(infoLogin.getNiveles().contains(TypeAutenticacion.ANONIMO), "No se permite login anónimo");
		flujoTramitacionService.cargarTramite(idSesionTramitacion, usuarioAutenticadoInfo);
		dt = flujoTramitacionService.obtenerDetalleTramite(idSesionTramitacion);
		Assert.isTrue(idSesionTramitacion.equals(dt.getTramite().getIdSesion()),
				"No se devuelve id sesion tramitacion");

	}

	/**
	 * Verificación flujo tramitación: verifica la funcionalidad básica de los
	 * diferentes pasos de tramitación a partir de la definición simulada de una
	 * versión de trámite.
	 */
	@Test
	public void test6_flujoTramitacionElectronico() throws Exception {
		test_flujoTramitacionElectronico(true, false);
	}

	/**
	 * Verificación flujo tramitación: trámite tipo servicio.
	 */
	@Test
	public void test7_flujoTramitacionTramiteServicio() throws Exception {
		test_flujoTramitacionElectronico(false, false);
	}

	/**
	 * Verificación flujo tramitación en modo FH adaptando definición del trámite para que sea compatible con FH (quitar pagos y anexo xml)
	 */
	@Test
	public void test8_flujoTramitacionElectronicoFH() throws Exception {
		// Tramitacion FH
		test_flujoTramitacionElectronico(true, true);
	}



	/**
	 * Verificación flujo tramitación de tipo servicio en modo FH adaptando definición del trámite para que sea compatible con FH
	 */
	@Test
	public void test9_flujoTramitacionTramiteServicioFH() throws Exception {
		test_flujoTramitacionElectronico(false, true);
	}


	@Test
	public void testA_procesarTramitesFinalizados_entrega() {
		// -- Entrega CES2
		ResultadoProcesoProgramado rpe = entregaService.procesarEnvioRemotoFinalizadosInmediatos();
		int procesadasOK = Integer.parseInt(rpe.getDetalles().getPropiedad("procesadasOK"));
		int procesadasKO = Integer.parseInt(rpe.getDetalles().getPropiedad("procesadasKO"));
		Assert.isTrue(procesadasOK > 0 && procesadasKO == 0,
				"No se ha procesado la entrega inmediata correctamente: procesadasOK=" + procesadasOK + " - procesadasKO=" + procesadasKO);
	}

	@Test
	public void testB_procesarTramitesFinalizados_avisoFH() {
		// -- Aviso RFHAB
		ResultadoProcesoProgramado rpf = entregaService.procesarFuncionarioHabilitadoFinalizados();
		int avisadosOK = Integer.parseInt(rpf.getDetalles().getPropiedad("avisadosOK"));
		int avisadosKO = Integer.parseInt(rpf.getDetalles().getPropiedad("avisadosKO"));
		Assert.isTrue(avisadosOK > 0 && avisadosKO == 0,
				"No se ha procesado aviso FH correctamente: procesadasOK=" + avisadosOK + " - procesadasKO=" + avisadosKO);
	}

	protected void test_flujoTramitacionElectronico(final boolean registro, final boolean modoFH)
			throws IOException {

		String idTramite;

		if (registro) {
			idTramite = SistragesMock.ID_TRAMITE;
		} else {
			idTramite = SistragesMock.ID_TRAMITE_SERVICIO;
		}

		if (modoFH) {
			idTramite += SistragesMock.SUFIJO_TRAMITE_FH;
		}


		// Inicia tramite
		UsuarioAutenticadoInfo usuarioAutenticadoInfo;
		PersonaDesglosado fh = null;
		if (!modoFH) {
			usuarioAutenticadoInfo = loginSimulado(TypeAutenticacion.AUTENTICADO);
		} else {
			usuarioAutenticadoInfo = loginSimuladoFH(idTramite, !registro);
		}

		// Iniciar trámite
		final String idSesionTramitacion = flujoTramitacion_iniciarTramite(idTramite, usuarioAutenticadoInfo);

		// Detalle paso actual: Debe saber
		flujoTramitacion_debeSaber(idSesionTramitacion);

		// Pasamos a paso siguiente: rellenar
		flujoTramitacion_rellenar(idSesionTramitacion, registro);

		if (registro) {
			if (!modoFH) {
				// Pasamos a paso siguiente: anexar
				flujoTramitacion_anexar_electronico(idSesionTramitacion);
				// Pasamos a paso siguiente: pagar
				flujoTramitacion_pagar_electronico(idSesionTramitacion, usuarioAutenticadoInfo);
			} else {
				// Pasamos a paso siguiente: anexar
				flujoTramitacion_anexar_electronico_FH(idSesionTramitacion);
			}
		}

		// Pasamos a paso siguiente: registrar
		flujoTramitacion_registro_electronico(idSesionTramitacion, usuarioAutenticadoInfo, fh, registro, modoFH);

	}

	private void flujoTramitacion_anexar_electronico_FH(String idSesionTramitacion) throws IOException {
		DetallePasos dp;
		ResultadoIrAPaso rp;
		ResultadoAccionPaso ra;
		ParametrosAccionPaso params;
		RedireccionDigitalizacion rd;
		DigitalizacionResultado dr;

		String idPasoAnexar;

		// - Pasamos a paso anexar
		dp = flujoTramitacionService.obtenerDetallePasos(idSesionTramitacion);
		rp = flujoTramitacionService.irAPaso(idSesionTramitacion, dp.getSiguiente());
		Assert.isTrue(StringUtils.equals(rp.getIdPasoActual(), dp.getSiguiente()),
				"No se ha podido pasar a siguiente paso");
		dp = flujoTramitacionService.obtenerDetallePasos(idSesionTramitacion);
		Assert.isTrue(dp.getActual().getTipo() == TypePaso.ANEXAR, "Paso actual no es anexar");
		idPasoAnexar = dp.getActual().getId();
		this.logger.info("Detalle paso: " + dp.print());

		// - Anexamos primer anexo
		params = new ParametrosAccionPaso();
		params.addParametroEntrada("idAnexo", ((DetallePasoAnexar) dp.getActual()).getAnexos().get(0).getId());
		ra = flujoTramitacionService.accionPaso(idSesionTramitacion, idPasoAnexar,
				TypeAccionPasoAnexar.INICIAR_DIGITALIZACION_ANEXO, params);
		rd = (RedireccionDigitalizacion) ra.getParametroRetorno("redireccion");
		Assert.isTrue(rd != null && StringUtils.isNotBlank(rd.getUrl()), "No se devuelve url redireccion");
		ra = flujoTramitacionService.accionPaso(idSesionTramitacion, idPasoAnexar,
				TypeAccionPasoAnexar.FINALIZAR_DIGITALIZACION_ANEXO, params);
		dr = (DigitalizacionResultado) ra.getParametroRetorno("resultado");
		Assert.isTrue(dr != null && dr.getDigitalizado() == TypeSiNo.SI, "No se ha digitalizado");
		dp = flujoTramitacionService.obtenerDetallePasos(idSesionTramitacion);
		this.logger.info("Detalle paso: " + dp.print());

		// - Descargar anexo
		params = new ParametrosAccionPaso();
		params.addParametroEntrada("idAnexo", ((DetallePasoAnexar) dp.getActual()).getAnexos().get(0).getId());
		ra = flujoTramitacionService.accionPaso(idSesionTramitacion, idPasoAnexar, TypeAccionPasoAnexar.DESCARGAR_ANEXO,
				params);
		Assert.isTrue(StringUtils.isNotBlank((String) ra.getParametroRetorno("nombreFichero")),
				"No se devuelve nombre fichero");
		Assert.isTrue(ra.getParametroRetorno("datosFichero") != null, "No se devuelve datos fichero");

		// - Anexamos segundo anexo: genérico primera instancia
		params = new ParametrosAccionPaso();
		params.addParametroEntrada("idAnexo", ((DetallePasoAnexar) dp.getActual()).getAnexos().get(1).getId());
		params.addParametroEntrada("instancia", "1");
		ra = flujoTramitacionService.accionPaso(idSesionTramitacion, idPasoAnexar,
				TypeAccionPasoAnexar.INICIAR_DIGITALIZACION_ANEXO, params);
		rd = (RedireccionDigitalizacion) ra.getParametroRetorno("redireccion");
		Assert.isTrue(rd != null && StringUtils.isNotBlank(rd.getUrl()), "No se devuelve url redireccion");
		ra = flujoTramitacionService.accionPaso(idSesionTramitacion, idPasoAnexar,
				TypeAccionPasoAnexar.FINALIZAR_DIGITALIZACION_ANEXO, params);
		dr = (DigitalizacionResultado) ra.getParametroRetorno("resultado");
		Assert.isTrue(dr != null && dr.getDigitalizado() == TypeSiNo.SI, "No se ha digitalizado");

		// - Anexamos segundo anexo: genérico segunda instancia
		params = new ParametrosAccionPaso();
		params.addParametroEntrada("idAnexo", ((DetallePasoAnexar) dp.getActual()).getAnexos().get(1).getId());
		params.addParametroEntrada("instancia", "2");
		ra = flujoTramitacionService.accionPaso(idSesionTramitacion, idPasoAnexar,
				TypeAccionPasoAnexar.INICIAR_DIGITALIZACION_ANEXO, params);
		rd = (RedireccionDigitalizacion) ra.getParametroRetorno("redireccion");
		Assert.isTrue(rd != null && StringUtils.isNotBlank(rd.getUrl()), "No se devuelve url redireccion");
		ra = flujoTramitacionService.accionPaso(idSesionTramitacion, idPasoAnexar,
				TypeAccionPasoAnexar.FINALIZAR_DIGITALIZACION_ANEXO, params);
		dr = (DigitalizacionResultado) ra.getParametroRetorno("resultado");
		Assert.isTrue(dr != null && dr.getDigitalizado() == TypeSiNo.SI, "No se ha digitalizado");

		dp = flujoTramitacionService.obtenerDetallePasos(idSesionTramitacion);
		this.logger.info("Detalle paso: " + dp.print());

		// - Anexamos anexo PDF con validación datos (no se ejecutará validación al ser digitalizado)
		params = new ParametrosAccionPaso();
		params.addParametroEntrada("idAnexo", ((DetallePasoAnexar) dp.getActual()).getAnexos().get(2).getId());
		ra = flujoTramitacionService.accionPaso(idSesionTramitacion, idPasoAnexar,
				TypeAccionPasoAnexar.INICIAR_DIGITALIZACION_ANEXO, params);
		rd = (RedireccionDigitalizacion) ra.getParametroRetorno("redireccion");
		Assert.isTrue(rd != null && StringUtils.isNotBlank(rd.getUrl()), "No se devuelve url redireccion");
		ra = flujoTramitacionService.accionPaso(idSesionTramitacion, idPasoAnexar,
				TypeAccionPasoAnexar.FINALIZAR_DIGITALIZACION_ANEXO, params);
		dr = (DigitalizacionResultado) ra.getParametroRetorno("resultado");
		Assert.isTrue(dr != null && dr.getDigitalizado() == TypeSiNo.SI, "No se ha digitalizado");

		// - Anexamos anexo PDF marcado para que se firme en definición trámite
		params = new ParametrosAccionPaso();
		params.addParametroEntrada("idAnexo", ((DetallePasoAnexar) dp.getActual()).getAnexos().get(3).getId());
		ra = flujoTramitacionService.accionPaso(idSesionTramitacion, idPasoAnexar,
				TypeAccionPasoAnexar.INICIAR_DIGITALIZACION_ANEXO, params);
		rd = (RedireccionDigitalizacion) ra.getParametroRetorno("redireccion");
		Assert.isTrue(rd != null && StringUtils.isNotBlank(rd.getUrl()), "No se devuelve url redireccion");
		ra = flujoTramitacionService.accionPaso(idSesionTramitacion, idPasoAnexar,
				TypeAccionPasoAnexar.FINALIZAR_DIGITALIZACION_ANEXO, params);
		dr = (DigitalizacionResultado) ra.getParametroRetorno("resultado");
		Assert.isTrue(dr != null && dr.getDigitalizado() == TypeSiNo.SI, "No se ha digitalizado");

		// - Anexamos anexo DINAMICO (primera instancia)
		params = new ParametrosAccionPaso();
		params.addParametroEntrada("idAnexo", "DIN1");
		ra = flujoTramitacionService.accionPaso(idSesionTramitacion, idPasoAnexar,
				TypeAccionPasoAnexar.INICIAR_DIGITALIZACION_ANEXO, params);
		rd = (RedireccionDigitalizacion) ra.getParametroRetorno("redireccion");
		Assert.isTrue(rd != null && StringUtils.isNotBlank(rd.getUrl()), "No se devuelve url redireccion");
		ra = flujoTramitacionService.accionPaso(idSesionTramitacion, idPasoAnexar,
				TypeAccionPasoAnexar.FINALIZAR_DIGITALIZACION_ANEXO, params);
		dr = (DigitalizacionResultado) ra.getParametroRetorno("resultado");
		Assert.isTrue(dr != null && dr.getDigitalizado() == TypeSiNo.SI, "No se ha digitalizado");

		dp = flujoTramitacionService.obtenerDetallePasos(idSesionTramitacion);
		this.logger.info("Detalle paso: " + dp.print());

		// - Anexamos anexo DINAMICO (segunda instancia)
		params = new ParametrosAccionPaso();
		params.addParametroEntrada("idAnexo", "DIN1");
		ra = flujoTramitacionService.accionPaso(idSesionTramitacion, idPasoAnexar,
				TypeAccionPasoAnexar.INICIAR_DIGITALIZACION_ANEXO, params);
		rd = (RedireccionDigitalizacion) ra.getParametroRetorno("redireccion");
		Assert.isTrue(rd != null && StringUtils.isNotBlank(rd.getUrl()), "No se devuelve url redireccion");
		ra = flujoTramitacionService.accionPaso(idSesionTramitacion, idPasoAnexar,
				TypeAccionPasoAnexar.FINALIZAR_DIGITALIZACION_ANEXO, params);
		dr = (DigitalizacionResultado) ra.getParametroRetorno("resultado");
		Assert.isTrue(dr != null && dr.getDigitalizado() == TypeSiNo.SI, "No se ha digitalizado");

		dp = flujoTramitacionService.obtenerDetallePasos(idSesionTramitacion);
		this.logger.info("Detalle paso: " + dp.print());

		// -- Paso terminado
		dp = flujoTramitacionService.obtenerDetallePasos(idSesionTramitacion);
		Assert.isTrue(dp.getActual().getTipo() == TypePaso.ANEXAR, "No esta en paso anexar");
		Assert.isTrue(dp.getActual().getCompletado() == TypeSiNo.SI, "Paso anexar no esta completado");
		this.logger.info("Detalle paso: " + dp.print());
	}

	/**
	 * Simula login autenticado con FH
	 * @return usuario autenticado
	 */
	private UsuarioAutenticadoInfo loginSimuladoFH(String idTramite, boolean servicio) {

		PersonaDesglosado fh = new PersonaDesglosado("00000000T", "Nombre FH", "Apellido1 FH", "Apellido2 FH");
		PersonaDesglosado interesado = new PersonaDesglosado("11111111H", "José", "García", "Pérez");

		InfoTicketAcceso infoTicketAcceso = new InfoTicketAcceso();
		infoTicketAcceso.setTipoTicketAcceso(TypeTicketAcceso.FUNCIONARIO_HABILITADO);
		UsuarioAutenticadoInfo usuarioAutenticado = new UsuarioAutenticadoInfo();
		usuarioAutenticado.setUsername(fh.getNif());
		usuarioAutenticado.setNif(fh.getNif());
		usuarioAutenticado.setNombre(fh.getNombre());
		usuarioAutenticado.setApellido1(fh.getApellido1());
		usuarioAutenticado.setApellido2(fh.getApellido2());
		usuarioAutenticado.setAutenticacion(TypeAutenticacion.AUTENTICADO);
		usuarioAutenticado.setMetodoAutenticacion(TypeMetodoAutenticacion.CLAVE_CERTIFICADO);
		usuarioAutenticado.setQaa(TypeQAA.MEDIO);
		infoTicketAcceso.setUsuarioAutenticadoInfo(usuarioAutenticado);
		InfoAccesoFH infoFH = new InfoAccesoFH();
		infoFH.setIdActuacionFH("ACT1");
		infoFH.setDir3FH("ES07000000");
		infoFH.setInteresado(interesado);
		InfoTramiteFH tramiteFH = new InfoTramiteFH();
		tramiteFH.setTramite(idTramite);
		tramiteFH.setVersion(1);
		tramiteFH.setIdTramiteCatalogo(SistragesMock.ID_TRAMITE_CP);
		tramiteFH.setServicioCatalogo(false);
		tramiteFH.setIdioma(SistragesMock.IDIOMA);
		infoFH.setTramiteFH(tramiteFH);
		infoTicketAcceso.setInfoAccesoFH(infoFH);
		// Obtiene url acceso:  http://localhost:8080/sistramitfront/asistente/retornoFH.html?ticket=G5VQW6M4-ERX5MJT8-T8OYGYGT-lang:es
		String urlAcceso = restApiExternaService.obtenerTicketAcceso(infoTicketAcceso);
		String ticketFH = urlAcceso.substring(urlAcceso.indexOf("ticket=") + 7);

		final SesionInfo sesionInfo = new SesionInfo();
		sesionInfo.setIdioma(SistragesMock.IDIOMA);
		sesionInfo.setUserAgent("");
		UsuarioAutenticadoInfo usuAutenticadoTramite = securityService.validarTicketFH(sesionInfo, ticketFH);
		return usuAutenticadoTramite;
	}

	/**
	 * Test paso rellenar.
	 *
	 * @param idSesionTramitacion
	 *                                id sesión
	 * @param registro
	 *                                si se registra
	 * @throws UnsupportedEncodingException
	 */
	private void flujoTramitacion_rellenar(final String idSesionTramitacion, final boolean registro)
			throws UnsupportedEncodingException {
		DetallePasos dp;

		// Pasa al paso Rellenar
		dp = flujoTramitacionService.obtenerDetallePasos(idSesionTramitacion);
		final ResultadoIrAPaso rp = flujoTramitacionService.irAPaso(idSesionTramitacion, dp.getSiguiente());
		Assert.isTrue(StringUtils.equals(rp.getIdPasoActual(), dp.getSiguiente()),
				"No se ha podido pasar a siguiente paso (debe saber)");
		dp = flujoTramitacionService.obtenerDetallePasos(idSesionTramitacion);
		Assert.isTrue(dp.getActual().getTipo() == TypePaso.RELLENAR, "Paso actual no es rellenar");
		this.logger.info("Detalle paso: " + dp.print());

		if (registro) {
			// Rellenar formulario interno
			flujoTramitacion_rellenar_formInterno_complejo(idSesionTramitacion);
			// Rellenar formulario externo
			flujoTramitacion_rellenar_formExterno(idSesionTramitacion);
		} else {
			// Rellenar formulario simple
			flujoTramitacion_rellenar_formInterno_simple(idSesionTramitacion);

		}

		// Paso terminado
		dp = flujoTramitacionService.obtenerDetallePasos(idSesionTramitacion);
		Assert.isTrue(dp.getActual().getTipo() == TypePaso.RELLENAR, "No esta en paso rellenar");
		Assert.isTrue(dp.getActual().getCompletado() == TypeSiNo.SI, "Paso rellenar no esta completado");
		this.logger.info("Detalle paso: " + dp.print());

	}

	protected void flujoTramitacion_rellenar_formInterno_complejo(final String idSesionTramitacion)
			throws UnsupportedEncodingException {
		ParametrosAccionPaso parametros;
		ResultadoAccionPaso resPaso;
		String nombreFichero;
		byte[] datosFichero;
		XmlFormulario xmlForm;
		PaginaFormulario paginaData;
		PaginaFormulario paginaDataElemento;
		ResultadoGuardarPagina resGuardar;
		List<ValorCampo> valoresIniciales;
		List<ValorCampo> valoresActuales;
		List<ValoresPosiblesCampo> valoresPosibles;
		DetallePasos dp;

		// Verifica que esta en paso rellenar
		dp = flujoTramitacionService.obtenerDetallePasos(idSesionTramitacion);
		Assert.isTrue(dp.getActual().getTipo() == TypePaso.RELLENAR, "Paso actual no es rellenar");
		this.logger.info("Detalle paso: " + dp.print());

		// -- Mostramos xml inicial
		final DetallePasoRellenar dpr = (DetallePasoRellenar) dp.getActual();
		parametros = new ParametrosAccionPaso();
		parametros.addParametroEntrada("idFormulario", dpr.getFormularios().get(0).getId());
		resPaso = flujoTramitacionService.accionPaso(idSesionTramitacion, dp.getActual().getId(),
				TypeAccionPasoRellenar.DESCARGAR_XML, parametros);
		datosFichero = (byte[]) resPaso.getParametroRetorno("xml");
		xmlForm = UtilsFormulario.xmlToValores(datosFichero);
		valoresIniciales = xmlForm.getValores();
		this.logger.info("XML formulario inicial: " + new String(datosFichero, "UTF-8"));

		// -- Abrimos formulario
		resPaso = flujoTramitacionService.accionPaso(idSesionTramitacion, dp.getActual().getId(),
				TypeAccionPasoRellenar.ABRIR_FORMULARIO, parametros);
		final AbrirFormulario af = (AbrirFormulario) resPaso.getParametroRetorno("referencia");
		Assert.isTrue(af.getTipo() == TypeFormulario.INTERNO, "Tipo formulario no es interno");
		Assert.isTrue(af.getTicket() != null, "No se ha devuelto ticket formulario");

		// -- Redirigimos formulario
		final String idSesionFormulario = flujoFormularioInternoService.cargarSesion(af.getTicket());
		flujoFormularioInternoService.inicializarSesion(idSesionFormulario);

		// -- Cargamos pagina actual
		paginaData = flujoFormularioInternoService.cargarPaginaActual(idSesionFormulario);
		valoresActuales = paginaData.getValores();
		valoresPosibles = paginaData.getValoresPosibles();
		// Verificamos acciones carga
		// * Dato inicial precargado
		for (final ValorCampo valorPagina : valoresActuales) {
			final ValorCampo valorInicial = UtilsFormularioInterno.buscarValorCampo(valoresIniciales,
					valorPagina.getId());
			if (valorInicial != null) {
				Assert.isTrue(valorPagina != null && valorInicial.esValorIgual(valorPagina),
						"No concuerda valor inicial campo " + valorInicial.getId());
			}
		}
		// * Valor por defecto para lista fija SEL_LISTA
		ValorCampoIndexado valorDefecto_SEL_LISTA = new ValorCampoIndexado("SEL_LISTA", "V1", "Valor 1 es");
		ValorCampoIndexado valorActual_SEL_LISTA = (ValorCampoIndexado) UtilsFormularioInterno.buscarValorCampo(paginaData.getValores(), "SEL_LISTA");
		Assert.isTrue(valorDefecto_SEL_LISTA.esValorIgual(valorActual_SEL_LISTA));
		// * Estado campo
		Assert.isTrue(paginaData.getConfiguracion("TXT_CALC").getSoloLectura() == TypeSiNo.SI,
				"El campo no está como solo lectura");

		// -- Buscador dinamico
		// * Valores posibles de selector dinámico debe estar vacio de inicio
		final ValoresPosiblesCampo vpcSelDin = UtilsFormularioInterno.buscarValoresPosibles(valoresPosibles,
				"SEL_DINAMICO");
		Assert.isTrue(vpcSelDin == null, "No se deben establecer valores posibles para selector dinámico");
		// * Busca valor por texto "lor 2" -> debe devolver "Valor2"
		final ResultadoBuscadorDinamico rbd = flujoFormularioInternoService.buscadorDinamico(idSesionFormulario,
				"SEL_DINAMICO", "lor 2", valoresActuales);
		Assert.isTrue(rbd.getValores().size() == 1 && rbd.getValores().get(0).getValor().equals("V2"),
				"La búsqueda para selector dinámico debe devolver el elemento V2");

		// -- Evaluar cambio campo
		final ValorCampoSimple vcs = (ValorCampoSimple) UtilsFormularioInterno.buscarValorCampo(valoresActuales,
				"CHK_ESTADO");
		vcs.setValor("N");
		final ResultadoEvaluarCambioCampo resCambioCampo = flujoFormularioInternoService
				.evaluarCambioCampoPagina(idSesionFormulario, "CHK_ESTADO", valoresActuales);
		// * Campo calculado (cambio valor para TXT_CALC = CHK_ESTADO)
		Assert.isTrue(
				UtilsFormularioInterno.buscarValorCampo(resCambioCampo.getValores(), "TXT_CALC").esValorIgual(vcs),
				"No se ha calculado valor TXT_CALC");
		Assert.isTrue(
				UtilsFormularioInterno.buscarValorCampo(resCambioCampo.getValores(), "OCULTO_1").esValorIgual(vcs),
				"No se ha calculado valor OCULTO_1");
		// * Estado (cambio estado segun CHK_ESTADO)
		Assert.isTrue(
				UtilsFormularioInterno.buscarConfiguracionModificadaCampo(resCambioCampo.getConfiguracion(), "TXT_CALC")
						.getSoloLectura() == TypeSiNo.fromBoolean("S".equals(vcs.getValor())),
				"No se ha calculado estado TXT_CALC");
		// * Valores posibles (recalculados para SEL_CALC)
		Assert.isTrue(resCambioCampo.getValoresPosibles().get(0).getId().equals("SEL_CALC"),
				"No se ha calculado estado TXT_CALC");
		// * Actualizamos valores calculados
		for (final ValorCampo vcModif : resCambioCampo.getValores()) {
			final ValorCampo vcActual = UtilsFormularioInterno.buscarValorCampo(valoresActuales, vcModif.getId());
			vcActual.reemplazaValor(vcModif);
		}

		// -- Nuevo elemento formulario
		List<ValorCampo> valoresElemento;
		paginaDataElemento = flujoFormularioInternoService.anyadirElemento(idSesionFormulario, "LEL_1",
				valoresActuales);
		//  * Evaluar campo: modificamos campo 1 y se debe alimentar el campo 2
		ValorCampoSimple valorCampo1LEL = new ValorCampoSimple("LE1_TXT1", "XXX");
		valoresElemento = new ArrayList<>();
		valoresElemento.add(valorCampo1LEL);
		ResultadoEvaluarCambioCampo ree = flujoFormularioInternoService.evaluarCambioCampoElemento(idSesionFormulario, "LEL_1", "LE1_TXT1", valoresElemento);
		ValorCampo valorCampo2LEL = (ree.getValores() != null && ree.getValores().size() == 1) ? ree.getValores().get(0) : null;
		Assert.isTrue(valorCampo2LEL != null && valorCampo1LEL.esValorIgual (valorCampo2LEL),
				"No se ha calculado el valor de LE1_TXT2 al cambiar LE1_TXT1");
		//  * Guardamos elemento
		valoresElemento = new ArrayList<>();
		valoresElemento.add(valorCampo1LEL);
		valoresElemento.add(valorCampo2LEL);
		ResultadoGuardarElemento rge = flujoFormularioInternoService.guardarElemento(idSesionFormulario, "LEL_1", valoresElemento);
		// * Verificamos que la lista de valores es igual
		esIgualListaValores(valoresElemento, rge.getValor());
		// * Añadimos elemento LEL a valores actuales
		addElementoLEL("LEL_1", valoresActuales,  valoresElemento);

		// -- Editar elemento formulario
		//	 * Cargamos primer elemento
		paginaDataElemento = flujoFormularioInternoService.modificarElemento(idSesionFormulario, "LEL_1", 0, valoresActuales);
		//   * Verificamos que coinciden valores
		esIgualListaValores(valoresElemento, paginaDataElemento.getValores());
		//   * Modificamos campo 2
		valoresElemento.get(1).reemplazaValor(new ValorCampoSimple("LE1_TXT2","YYY"));
		//  * Guardamos elemento
		rge = flujoFormularioInternoService.guardarElemento(idSesionFormulario, "LEL_1", valoresElemento);
		// * Verificamos que la lista de valores es igual
		esIgualListaValores(valoresElemento, rge.getValor());
		// * Reemplazamos elemento LEL a valores actuales
		replaceElementoLEL("LEL_1", 0, valoresActuales,  valoresElemento);

		// -- Consultar elemento formulario
		//	 * Cargamos primer elemento
		paginaDataElemento = flujoFormularioInternoService.consultarElemento(idSesionFormulario, "LEL_1", 0, valoresActuales);
		//   * Verificamos que coinciden valores
		esIgualListaValores(valoresElemento, paginaDataElemento.getValores());


		// -- Guardar pagina 1 (modificamos algunos valores)
		// * Metemos valores campos textos
		((ValorCampoSimple) UtilsFormularioInterno.buscarValorCampo(valoresActuales, "TXT_NORMAL"))
				.setValor("Valor modificado");
		((ValorCampoSimple) UtilsFormularioInterno.buscarValorCampo(valoresActuales, "TXT_FECHA"))
				.setValor("28/02/2019");
		((ValorCampoSimple) UtilsFormularioInterno.buscarValorCampo(valoresActuales, "TXT_HORA")).setValor("23:59");
		// * Metemos valores selectores (primero de valores posibles)
		final ValorIndexado vci = UtilsFormularioInterno.buscarValoresPosibles(valoresPosibles, "SEL_LISTA")
				.getValores().get(0);
		((ValorCampoIndexado) UtilsFormularioInterno.buscarValorCampo(valoresActuales, "SEL_LISTA")).setValor(vci);
		final ValorIndexado vci2 = UtilsFormularioInterno.buscarValoresPosibles(valoresPosibles, "SEL_MULTIPLE")
				.getValores().get(0);
		((ValorCampoListaIndexados) UtilsFormularioInterno.buscarValorCampo(valoresActuales, "SEL_MULTIPLE"))
				.addValorIndexado(vci2.getValor(), vci2.getDescripcion());
		final ValorIndexado vci3 = UtilsFormularioInterno.buscarValoresPosibles(valoresPosibles, "SEL_UNICA")
				.getValores().get(0);
		((ValorCampoIndexado) UtilsFormularioInterno.buscarValorCampo(valoresActuales, "SEL_UNICA")).setValor(vci3);
		// * Metemos valor campo validación
		((ValorCampoSimple) UtilsFormularioInterno.buscarValorCampo(valoresActuales, "TXT_VAL")).setValor("PRUEBA");
		// * Lista Elementos
		// Ya se metido en valores actuales


		// * Guardar pagina
		final List<ValorCampo> valoresPagina1 = duplicarListaValores(valoresActuales);
		resGuardar = flujoFormularioInternoService.guardarPagina(idSesionFormulario, valoresActuales, null);
		Assert.isTrue(resGuardar.getValidacion() == null,
				"El formulario tiene mensaje validación: " + resGuardar.getValidacion());
		Assert.isTrue(resGuardar.getFinalizado() == TypeSiNo.NO,
				"Se ha finalizado formulario tras guardar primera página");

		// -- Cargar pagina 2
		paginaData = flujoFormularioInternoService.cargarPaginaActual(idSesionFormulario);
		valoresActuales = paginaData.getValores();
		// * Verificar pagina
		Assert.isTrue(paginaData.getIdPagina().equals("P2"), "No es la pagina 2");
		// * Valor inicializado de valores iniciales
		Assert.isTrue(
				UtilsFormularioInterno.buscarValorCampo(valoresActuales, "TXT_VALINIP2")
						.esValorIgual(UtilsFormularioInterno.buscarValorCampo(valoresIniciales, "TXT_VALINIP2")),
				"No se ha calculado valor TXT_CALC");
		// * Valor calculado a partir pagina 1 (valor = TXT_CALC y estado = SOLO
		// LECTURA)
		Assert.isTrue(paginaData.getConfiguracion("TXT_CALCP2").getSoloLectura() == TypeSiNo
				.fromBoolean("S".equals(vcs.getValor())), "No se ha calculado estado TXT_CALCP1");
		Assert.isTrue(UtilsFormularioInterno.buscarValorCampo(valoresActuales, "TXT_CALCP2").esValorIgual(vcs),
				"No se ha calculado valor TXT_CALCP2");
		// * Valor autorrellenado a partir TXT_CALCP2 tras carga (valor = TXT_CALCP2)
		Assert.isTrue(
				UtilsFormularioInterno.buscarValorCampo(valoresActuales, "TXT_AUTOP2")
						.esValorIgual(UtilsFormularioInterno.buscarValorCampo(valoresActuales, "TXT_CALCP2")),
				"No se ha calculado valor TXT_AUTOP2");
		// * Cambiamos valor TXT_AUTOP2
		((ValorCampoSimple) UtilsFormularioInterno.buscarValorCampo(valoresActuales, "TXT_AUTOP2")).setValor("nuevo");

		// - Volvemos a pagina 1
		final List<ValorCampo> valoresPagina2 = duplicarListaValores(valoresActuales);
		paginaData = flujoFormularioInternoService.cargarPaginaAnterior(idSesionFormulario, valoresActuales);
		valoresActuales = paginaData.getValores();
		// * Verificar pagina
		Assert.isTrue(paginaData.getIdPagina().equals("P1"), "No es la pagina 1");
		// * Verifica valores pagina 1
		esIgualListaValores(valoresActuales, valoresPagina1);

		// - Volvemos a pagina 2
		resGuardar = flujoFormularioInternoService.guardarPagina(idSesionFormulario, valoresActuales, null);
		Assert.isTrue(resGuardar.getValidacion() == null,
				"El formulario tiene mensaje validación: " + resGuardar.getValidacion());
		Assert.isTrue(resGuardar.getFinalizado() == TypeSiNo.NO,
				"Se ha finalizado formulario tras guardar primera página");
		paginaData = flujoFormularioInternoService.cargarPaginaActual(idSesionFormulario);
		valoresActuales = paginaData.getValores();
		// * Verificar pagina
		Assert.isTrue(paginaData.getIdPagina().equals("P2"), "No es la pagina 2");
		// * Verifica valores pagina 1
		esIgualListaValores(valoresActuales, valoresPagina2);

		// - Guardar pagina 2
		resGuardar = flujoFormularioInternoService.guardarPagina(idSesionFormulario, valoresActuales, null);
		Assert.isTrue(resGuardar.getValidacion() == null,
				"El formulario tiene mensaje validación: " + resGuardar.getValidacion());
		Assert.isTrue(resGuardar.getFinalizado() == TypeSiNo.SI, "No se ha finalizado formulario tras guardar página");

		// -- Guardar formulario
		parametros = new ParametrosAccionPaso();
		parametros.addParametroEntrada("idFormulario", dpr.getFormularios().get(0).getId());
		parametros.addParametroEntrada("ticket", idSesionFormulario);
		resPaso = flujoTramitacionService.accionPaso(idSesionTramitacion, dp.getActual().getId(),
				TypeAccionPasoRellenar.GUARDAR_FORMULARIO, parametros);

		// -- Mostramos xml tras guardar
		parametros = new ParametrosAccionPaso();
		parametros.addParametroEntrada("idFormulario", dpr.getFormularios().get(0).getId());
		resPaso = flujoTramitacionService.accionPaso(idSesionTramitacion, dp.getActual().getId(),
				TypeAccionPasoRellenar.DESCARGAR_XML, parametros);
		datosFichero = (byte[]) resPaso.getParametroRetorno("xml");
		this.logger.info("XML formulario guardado: " + new String(datosFichero, "UTF-8"));

		// -- Descargar pdf
		parametros = new ParametrosAccionPaso();
		parametros.addParametroEntrada("idFormulario", dpr.getFormularios().get(0).getId());
		resPaso = flujoTramitacionService.accionPaso(idSesionTramitacion, dp.getActual().getId(),
				TypeAccionPasoRellenar.DESCARGAR_FORMULARIO, parametros);
		nombreFichero = (String) resPaso.getParametroRetorno("nombreFichero");
		datosFichero = (byte[]) resPaso.getParametroRetorno("datosFichero");
		Assert.isTrue(nombreFichero.endsWith(".pdf"), "El fichero no es pdf");
		Assert.isTrue(datosFichero.length > 0, "El fichero no tiene contenido");
	}

	private static void addElementoLEL(String idListaElementos, List<ValorCampo> valoresPagina, List<ValorCampo> valoresElemento) {
		final ValorCampoListaElementos vcLEL = ((ValorCampoListaElementos) UtilsFormularioInterno
				.buscarValorCampo(valoresPagina, idListaElementos));
		ValorElemento ve;
		ve = new ValorElemento();
		ve.setElemento(valoresElemento);
		vcLEL.addElemento(ve);
	}

	private static void replaceElementoLEL(String idListaElementos, int indice, List<ValorCampo> valoresPagina, List<ValorCampo> valoresElemento) {
		final ValorCampoListaElementos vcLEL = ((ValorCampoListaElementos) UtilsFormularioInterno
				.buscarValorCampo(valoresPagina, idListaElementos));

		ValorElemento ve;
		ve = new ValorElemento();
		ve.setElemento(valoresElemento);

		vcLEL.getValor().set(indice, ve);
	}

	protected void flujoTramitacion_rellenar_formInterno_simple(final String idSesionTramitacion)
			throws UnsupportedEncodingException {
		ParametrosAccionPaso parametros;
		ResultadoAccionPaso resPaso;
		byte[] datosFichero;
		final XmlFormulario xmlForm;
		PaginaFormulario paginaData;
		ResultadoGuardarPagina resGuardar;
		List<ValorCampo> valoresActuales;
		DetallePasos dp;

		// Verifica que esta en paso rellenar
		dp = flujoTramitacionService.obtenerDetallePasos(idSesionTramitacion);
		Assert.isTrue(dp.getActual().getTipo() == TypePaso.RELLENAR, "Paso actual no es rellenar");
		this.logger.info("Detalle paso: " + dp.print());
		final DetallePasoRellenar dpr = (DetallePasoRellenar) dp.getActual();

		// -- Abrimos formulario
		parametros = new ParametrosAccionPaso();
		parametros.addParametroEntrada("idFormulario", dpr.getFormularios().get(0).getId());
		resPaso = flujoTramitacionService.accionPaso(idSesionTramitacion, dp.getActual().getId(),
				TypeAccionPasoRellenar.ABRIR_FORMULARIO, parametros);
		final AbrirFormulario af = (AbrirFormulario) resPaso.getParametroRetorno("referencia");
		Assert.isTrue(af.getTipo() == TypeFormulario.INTERNO, "Tipo formulario no es interno");
		Assert.isTrue(af.getTicket() != null, "No se ha devuelto ticket formulario");

		// -- Redirigimos formulario
		final String idSesionFormulario = flujoFormularioInternoService.cargarSesion(af.getTicket());
		flujoFormularioInternoService.inicializarSesion(idSesionFormulario);

		// -- Cargamos pagina actual
		paginaData = flujoFormularioInternoService.cargarPaginaActual(idSesionFormulario);
		valoresActuales = paginaData.getValores();

		// -- Guardar pagina 1
		// * Metemos valores campos textos
		((ValorCampoSimple) UtilsFormularioInterno.buscarValorCampo(valoresActuales, "TXT_NORMAL"))
				.setValor("Valor modificado");

		// * Guardar pagina
		resGuardar = flujoFormularioInternoService.guardarPagina(idSesionFormulario, valoresActuales, null);
		Assert.isTrue(resGuardar.getValidacion() == null,
				"El formulario tiene mensaje validación: " + resGuardar.getValidacion());
		Assert.isTrue(resGuardar.getFinalizado() == TypeSiNo.SI, "No se ha finalizado formulario tras guardar página");

		// -- Guardar formulario
		parametros = new ParametrosAccionPaso();
		parametros.addParametroEntrada("idFormulario", dpr.getFormularios().get(0).getId());
		parametros.addParametroEntrada("ticket", idSesionFormulario);
		resPaso = flujoTramitacionService.accionPaso(idSesionTramitacion, dp.getActual().getId(),
				TypeAccionPasoRellenar.GUARDAR_FORMULARIO, parametros);

		// -- Mostramos xml tras guardar
		parametros = new ParametrosAccionPaso();
		parametros.addParametroEntrada("idFormulario", dpr.getFormularios().get(0).getId());
		resPaso = flujoTramitacionService.accionPaso(idSesionTramitacion, dp.getActual().getId(),
				TypeAccionPasoRellenar.DESCARGAR_XML, parametros);
		datosFichero = (byte[]) resPaso.getParametroRetorno("xml");
		this.logger.info("XML formulario guardado: " + new String(datosFichero, "UTF-8"));

	}

	protected void esIgualListaValores(final List<ValorCampo> valoresActuales, final List<ValorCampo> valoresPagina1) {
		Assert.isTrue(valoresActuales.size() == valoresPagina1.size(), "No tienen mismo numero valores");
		for (final ValorCampo vp : valoresPagina1) {
			Assert.isTrue(vp.esValorIgual(UtilsFormularioInterno.buscarValorCampo(valoresActuales, vp.getId())),
					"No es valor igual " + vp.getId());
		}
	}

	protected List<ValorCampo> duplicarListaValores(final List<ValorCampo> valoresActuales) {
		final List<ValorCampo> valoresPagina2 = new ArrayList<>();
		for (final ValorCampo vcp : valoresActuales) {
			valoresPagina2.add(vcp.duplicar());
		}
		return valoresPagina2;
	}

	protected void flujoTramitacion_rellenar_formExterno(final String idSesionTramitacion)
			throws UnsupportedEncodingException {
		ParametrosAccionPaso parametros;
		ResultadoAccionPaso resPaso;
		String nombreFichero;
		byte[] datosFichero;
		XmlFormulario xmlForm;
		List<ValorCampo> valoresIniciales;
		final List<ValorCampo> valoresActuales;
		DetallePasos dp;

		// Verifica que esta en paso rellenar
		dp = flujoTramitacionService.obtenerDetallePasos(idSesionTramitacion);
		Assert.isTrue(dp.getActual().getTipo() == TypePaso.RELLENAR, "Paso actual no es rellenar");
		this.logger.info("Detalle paso: " + dp.print());

		// -- Mostramos xml inicial
		final DetallePasoRellenar dpr = (DetallePasoRellenar) dp.getActual();
		parametros = new ParametrosAccionPaso();
		parametros.addParametroEntrada("idFormulario", dpr.getFormularios().get(1).getId());
		resPaso = flujoTramitacionService.accionPaso(idSesionTramitacion, dp.getActual().getId(),
				TypeAccionPasoRellenar.DESCARGAR_XML, parametros);
		datosFichero = (byte[]) resPaso.getParametroRetorno("xml");
		xmlForm = UtilsFormulario.xmlToValores(datosFichero);
		valoresIniciales = xmlForm.getValores();
		this.logger.info("XML formulario inicial: " + new String(datosFichero, "UTF-8"));

		// -- Abrimos formulario
		resPaso = flujoTramitacionService.accionPaso(idSesionTramitacion, dp.getActual().getId(),
				TypeAccionPasoRellenar.ABRIR_FORMULARIO, parametros);
		final AbrirFormulario af = (AbrirFormulario) resPaso.getParametroRetorno("referencia");
		Assert.isTrue(af.getTipo() == TypeFormulario.EXTERNO, "Tipo formulario no es externo");
		Assert.isTrue(af.getUrl() != null, "No se ha devuelto url redireccion formulario");

		// -- Redirigimos formulario (se plugin mock: retorna url redireccion
		// directamente el callback)
		final String ticketGFE = af.getUrl().substring(af.getUrl().indexOf("?ticket=") + "?ticket=".length());
		final SesionInfo sesionInfo = new SesionInfo();
		final UsuarioAutenticadoInfo usuInfo = securityService.validarTicketFormularioExterno(sesionInfo, ticketGFE);
		final RetornoFormularioExterno infoTicket = securityService.obtenerTicketFormularioExterno(ticketGFE);
		flujoTramitacionService.cargarTramite(idSesionTramitacion, infoTicket.getUsuario());

		// Verifica que esta en paso rellenar
		dp = flujoTramitacionService.obtenerDetallePasos(idSesionTramitacion);
		Assert.isTrue(dp.getActual().getTipo() == TypePaso.RELLENAR, "Paso actual no es rellenar");
		this.logger.info("Detalle paso: " + dp.print());

		// Ejecutamos accion guardar formulario
		ParametrosAccionPaso pParametros;
		pParametros = new ParametrosAccionPaso();
		pParametros.addParametroEntrada("idFormulario", infoTicket.getIdFormulario());
		pParametros.addParametroEntrada("ticket", infoTicket.getTicket());
		resPaso = flujoTramitacionService.accionPaso(idSesionTramitacion, infoTicket.getIdPaso(),
				TypeAccionPasoRellenar.GUARDAR_FORMULARIO, pParametros);

		// -- Mostramos xml tras guardar
		parametros = new ParametrosAccionPaso();
		parametros.addParametroEntrada("idFormulario", dpr.getFormularios().get(1).getId());
		resPaso = flujoTramitacionService.accionPaso(idSesionTramitacion, dp.getActual().getId(),
				TypeAccionPasoRellenar.DESCARGAR_XML, parametros);
		datosFichero = (byte[]) resPaso.getParametroRetorno("xml");
		this.logger.info("XML formulario guardado: " + new String(datosFichero, "UTF-8"));

		// -- Descargar pdf
		parametros = new ParametrosAccionPaso();
		parametros.addParametroEntrada("idFormulario", dpr.getFormularios().get(1).getId());
		resPaso = flujoTramitacionService.accionPaso(idSesionTramitacion, dp.getActual().getId(),
				TypeAccionPasoRellenar.DESCARGAR_FORMULARIO, parametros);
		nombreFichero = (String) resPaso.getParametroRetorno("nombreFichero");
		datosFichero = (byte[]) resPaso.getParametroRetorno("datosFichero");
		Assert.isTrue(nombreFichero.endsWith(".pdf"), "El fichero no es pdf");
		Assert.isTrue(datosFichero.length > 0, "El fichero no tiene contenido");
	}

	/**
	 * Test paso anexar.
	 *
	 * @param idSesionTramitacion
	 *                                id sesión
	 * @throws IOException
	 */
	private void flujoTramitacion_anexar_presencial(final String idSesionTramitacion) throws IOException {
		DetallePasos dp;
		ResultadoIrAPaso rp;
		ResultadoAccionPaso ra;
		ParametrosAccionPaso params;

		String idPasoAnexar;

		// - Pasamos a paso anexar
		dp = flujoTramitacionService.obtenerDetallePasos(idSesionTramitacion);
		rp = flujoTramitacionService.irAPaso(idSesionTramitacion, dp.getSiguiente());
		Assert.isTrue(StringUtils.equals(rp.getIdPasoActual(), dp.getSiguiente()),
				"No se ha podido pasar a siguiente paso");
		dp = flujoTramitacionService.obtenerDetallePasos(idSesionTramitacion);
		Assert.isTrue(dp.getActual().getTipo() == TypePaso.ANEXAR, "Paso actual no es anexar");
		idPasoAnexar = dp.getActual().getId();
		this.logger.info("Detalle paso: " + dp.print());

		// - Anexamos primer anexo
		params = new ParametrosAccionPaso();
		params.addParametroEntrada("idAnexo", ((DetallePasoAnexar) dp.getActual()).getAnexos().get(0).getId());
		params.addParametroEntrada("presentacion", TypePresentacion.PRESENCIAL);
		ra = flujoTramitacionService.accionPaso(idSesionTramitacion, idPasoAnexar,
				TypeAccionPasoAnexar.ANEXAR_DOCUMENTO, params);

		dp = flujoTramitacionService.obtenerDetallePasos(idSesionTramitacion);
		this.logger.info("Detalle paso: " + dp.print());

		// - Anexamos segundo anexo
		params = new ParametrosAccionPaso();
		params.addParametroEntrada("idAnexo", ((DetallePasoAnexar) dp.getActual()).getAnexos().get(1).getId());
		params.addParametroEntrada("presentacion", TypePresentacion.PRESENCIAL);
		ra = flujoTramitacionService.accionPaso(idSesionTramitacion, idPasoAnexar,
				TypeAccionPasoAnexar.ANEXAR_DOCUMENTO, params);

		// - Anexamos tercer anexo
		params = new ParametrosAccionPaso();
		params.addParametroEntrada("idAnexo", ((DetallePasoAnexar) dp.getActual()).getAnexos().get(2).getId());
		params.addParametroEntrada("presentacion", TypePresentacion.PRESENCIAL);
		ra = flujoTramitacionService.accionPaso(idSesionTramitacion, idPasoAnexar,
				TypeAccionPasoAnexar.ANEXAR_DOCUMENTO, params);
		dp = flujoTramitacionService.obtenerDetallePasos(idSesionTramitacion);
		this.logger.info("Detalle paso: " + dp.print());

		// -- Paso terminado
		dp = flujoTramitacionService.obtenerDetallePasos(idSesionTramitacion);
		Assert.isTrue(dp.getActual().getTipo() == TypePaso.ANEXAR, "No esta en paso anexar");
		Assert.isTrue(dp.getActual().getCompletado() == TypeSiNo.SI, "Paso rellenar no esta completado");
		this.logger.info("Detalle paso: " + dp.print());

	}

	/**
	 * Test paso anexar.
	 *
	 * @param idSesionTramitacion
	 *                                id sesión
	 * @throws IOException
	 */
	private void flujoTramitacion_anexar_electronico(final String idSesionTramitacion) throws IOException {
		DetallePasos dp;
		ResultadoIrAPaso rp;
		ResultadoAccionPaso ra;
		ParametrosAccionPaso params;

		String idPasoAnexar;

		// - Pasamos a paso anexar
		dp = flujoTramitacionService.obtenerDetallePasos(idSesionTramitacion);
		rp = flujoTramitacionService.irAPaso(idSesionTramitacion, dp.getSiguiente());
		Assert.isTrue(StringUtils.equals(rp.getIdPasoActual(), dp.getSiguiente()),
				"No se ha podido pasar a siguiente paso");
		dp = flujoTramitacionService.obtenerDetallePasos(idSesionTramitacion);
		Assert.isTrue(dp.getActual().getTipo() == TypePaso.ANEXAR, "Paso actual no es anexar");
		idPasoAnexar = dp.getActual().getId();
		this.logger.info("Detalle paso: " + dp.print());

		// - Anexamos primer anexo
		params = new ParametrosAccionPaso();
		params.addParametroEntrada("idAnexo", ((DetallePasoAnexar) dp.getActual()).getAnexos().get(0).getId());
		params.addParametroEntrada("presentacion", TypePresentacion.ELECTRONICA);
		params.addParametroEntrada("nombreFichero", "18KB.pdf");
		params.addParametroEntrada("datosFichero", readResourceFromClasspath("test-files/18KB.pdf"));
		ra = flujoTramitacionService.accionPaso(idSesionTramitacion, idPasoAnexar,
				TypeAccionPasoAnexar.ANEXAR_DOCUMENTO, params);

		dp = flujoTramitacionService.obtenerDetallePasos(idSesionTramitacion);
		this.logger.info("Detalle paso: " + dp.print());

		// - Descargar anexo
		params = new ParametrosAccionPaso();
		params.addParametroEntrada("idAnexo", ((DetallePasoAnexar) dp.getActual()).getAnexos().get(0).getId());
		ra = flujoTramitacionService.accionPaso(idSesionTramitacion, idPasoAnexar, TypeAccionPasoAnexar.DESCARGAR_ANEXO,
				params);
		Assert.isTrue(StringUtils.isNotBlank((String) ra.getParametroRetorno("nombreFichero")),
				"No se devuelve nombre fichero");
		Assert.isTrue(ra.getParametroRetorno("datosFichero") != null, "No se devuelve datos fichero");

		// - Anexamos segundo anexo: genérico primera instancia
		params = new ParametrosAccionPaso();
		params.addParametroEntrada("idAnexo", ((DetallePasoAnexar) dp.getActual()).getAnexos().get(1).getId());
		params.addParametroEntrada("presentacion", TypePresentacion.ELECTRONICA);
		params.addParametroEntrada("instancia", "1");
		params.addParametroEntrada("titulo", "instancia A");
		params.addParametroEntrada("nombreFichero", "18KB.pdf");
		params.addParametroEntrada("datosFichero", readResourceFromClasspath("test-files/18KB.pdf"));
		ra = flujoTramitacionService.accionPaso(idSesionTramitacion, idPasoAnexar,
				TypeAccionPasoAnexar.ANEXAR_DOCUMENTO, params);

		// - Anexamos segundo anexo: genérico segunda instancia
		params = new ParametrosAccionPaso();
		params.addParametroEntrada("idAnexo", ((DetallePasoAnexar) dp.getActual()).getAnexos().get(1).getId());
		params.addParametroEntrada("presentacion", TypePresentacion.ELECTRONICA);
		params.addParametroEntrada("instancia", "2");
		params.addParametroEntrada("titulo", "instancia B");
		params.addParametroEntrada("nombreFichero", "18KB.pdf");
		params.addParametroEntrada("datosFichero", readResourceFromClasspath("test-files/18KB.pdf"));
		ra = flujoTramitacionService.accionPaso(idSesionTramitacion, idPasoAnexar,
				TypeAccionPasoAnexar.ANEXAR_DOCUMENTO, params);

		// Borramos instancia segundo anexo
		params = new ParametrosAccionPaso();
		params.addParametroEntrada("idAnexo", ((DetallePasoAnexar) dp.getActual()).getAnexos().get(1).getId());
		params.addParametroEntrada("instancia", "1");
		ra = flujoTramitacionService.accionPaso(idSesionTramitacion, idPasoAnexar, TypeAccionPasoAnexar.BORRAR_ANEXO,
				params);

		// - Anexamos segundo anexo: genérico tercera instancia
		params = new ParametrosAccionPaso();
		params.addParametroEntrada("idAnexo", ((DetallePasoAnexar) dp.getActual()).getAnexos().get(1).getId());
		params.addParametroEntrada("presentacion", TypePresentacion.ELECTRONICA);
		params.addParametroEntrada("instancia", "2");
		params.addParametroEntrada("titulo", "instancia C");
		params.addParametroEntrada("nombreFichero", "18KB.pdf");
		params.addParametroEntrada("datosFichero", readResourceFromClasspath("test-files/18KB.pdf"));
		ra = flujoTramitacionService.accionPaso(idSesionTramitacion, idPasoAnexar,
				TypeAccionPasoAnexar.ANEXAR_DOCUMENTO, params);

		// - Anexamos anexo XML y validamos datos
		params = new ParametrosAccionPaso();
		params.addParametroEntrada("idAnexo", ((DetallePasoAnexar) dp.getActual()).getAnexos().get(2).getId());
		params.addParametroEntrada("presentacion", TypePresentacion.ELECTRONICA);
		params.addParametroEntrada("nombreFichero", "fichero.xml");
		params.addParametroEntrada("datosFichero", readResourceFromClasspath("test-files/fichero.xml"));
		ra = flujoTramitacionService.accionPaso(idSesionTramitacion, idPasoAnexar,
				TypeAccionPasoAnexar.ANEXAR_DOCUMENTO, params);

		// - Anexamos anexo PDF y validamos datos
		params = new ParametrosAccionPaso();
		params.addParametroEntrada("idAnexo", ((DetallePasoAnexar) dp.getActual()).getAnexos().get(3).getId());
		params.addParametroEntrada("presentacion", TypePresentacion.ELECTRONICA);
		params.addParametroEntrada("nombreFichero", "anexoFormulario.pdf");
		params.addParametroEntrada("datosFichero", readResourceFromClasspath("test-files/anexoFormulario.pdf"));
		ra = flujoTramitacionService.accionPaso(idSesionTramitacion, idPasoAnexar,
				TypeAccionPasoAnexar.ANEXAR_DOCUMENTO, params);

		// - Anexamos anexo PDF firmado y validamos datos
		params = new ParametrosAccionPaso();
		params.addParametroEntrada("idAnexo", ((DetallePasoAnexar) dp.getActual()).getAnexos().get(4).getId());
		params.addParametroEntrada("presentacion", TypePresentacion.ELECTRONICA);
		params.addParametroEntrada("nombreFichero", "18KB_firmado.pdf");
		params.addParametroEntrada("datosFichero", readResourceFromClasspath("test-files/18KB_firmado.pdf"));
		ra = flujoTramitacionService.accionPaso(idSesionTramitacion, idPasoAnexar,
				TypeAccionPasoAnexar.ANEXAR_DOCUMENTO, params);

		// - Anexamos anexo DINAMICO (primera instancia)
		params = new ParametrosAccionPaso();
		params.addParametroEntrada("idAnexo", "DIN1");
		params.addParametroEntrada("presentacion", TypePresentacion.ELECTRONICA);
		params.addParametroEntrada("nombreFichero", "dinamico1.pdf");
		params.addParametroEntrada("titulo", "instancia dinamica 1");
		params.addParametroEntrada("datosFichero", readResourceFromClasspath("test-files/anexoFormulario.pdf"));
		ra = flujoTramitacionService.accionPaso(idSesionTramitacion, idPasoAnexar,
				TypeAccionPasoAnexar.ANEXAR_DOCUMENTO, params);

		dp = flujoTramitacionService.obtenerDetallePasos(idSesionTramitacion);
		this.logger.info("Detalle paso: " + dp.print());

		// - Anexamos anexo DINAMICO (segunda instancia)
		params = new ParametrosAccionPaso();
		params.addParametroEntrada("idAnexo", "DIN1");
		params.addParametroEntrada("presentacion", TypePresentacion.ELECTRONICA);
		params.addParametroEntrada("nombreFichero", "dinamico2.pdf");
		params.addParametroEntrada("titulo", "instancia dinamica 2");
		params.addParametroEntrada("datosFichero", readResourceFromClasspath("test-files/anexoFormulario.pdf"));
		ra = flujoTramitacionService.accionPaso(idSesionTramitacion, idPasoAnexar,
				TypeAccionPasoAnexar.ANEXAR_DOCUMENTO, params);

		dp = flujoTramitacionService.obtenerDetallePasos(idSesionTramitacion);
		this.logger.info("Detalle paso: " + dp.print());

		// -- Paso terminado
		dp = flujoTramitacionService.obtenerDetallePasos(idSesionTramitacion);
		Assert.isTrue(dp.getActual().getTipo() == TypePaso.ANEXAR, "No esta en paso anexar");
		Assert.isTrue(dp.getActual().getCompletado() == TypeSiNo.SI, "Paso anexar no esta completado");
		this.logger.info("Detalle paso: " + dp.print());

	}

	/**
	 * Test paso pagar.
	 *
	 * @param idSesionTramitacion
	 *                                id sesión
	 * @throws IOException
	 */
	private void flujoTramitacion_pagar_electronico(final String idSesionTramitacion,
			final UsuarioAutenticadoInfo usuarioAutenticadoInfo) throws IOException {

		DetallePasos dp;
		ResultadoIrAPaso rp;

		String idPasoPagar;

		// - Pasamos a paso pagar
		dp = flujoTramitacionService.obtenerDetallePasos(idSesionTramitacion);
		rp = flujoTramitacionService.irAPaso(idSesionTramitacion, dp.getSiguiente());
		Assert.isTrue(StringUtils.equals(rp.getIdPasoActual(), dp.getSiguiente()),
				"No se ha podido pasar a siguiente paso");
		dp = flujoTramitacionService.obtenerDetallePasos(idSesionTramitacion);
		Assert.isTrue(dp.getActual().getTipo() == TypePaso.PAGAR, "Paso actual no es pagar");
		idPasoPagar = dp.getActual().getId();
		this.logger.info("Detalle paso: " + dp.print());

		// - Iniciamos pago electronico FIJO
		this.logger.info("Iniciamos pago electronico FIJO...");
		flujo_realizar_pago(idSesionTramitacion, usuarioAutenticadoInfo, ((DetallePasoPagar) dp.getActual()).getPagos().get(0).getId(), idPasoPagar);

		// - Iniciamos pago electronico DINAMICO
		this.logger.info("Iniciamos pago electronico DINAMICO...");
		flujo_realizar_pago(idSesionTramitacion, usuarioAutenticadoInfo, ((DetallePasoPagar) dp.getActual()).getPagos().get(1).getId(), idPasoPagar);

	}

	private void flujo_realizar_pago(String idSesionTramitacion, UsuarioAutenticadoInfo usuarioAutenticadoInfo, String idPago, String idPasoPagar) {
		ParametrosAccionPaso params;
		ResultadoAccionPaso ra;
		DetallePasos dp;
		params = new ParametrosAccionPaso();
		params.addParametroEntrada("idPago", idPago);
		ra = flujoTramitacionService.accionPaso(idSesionTramitacion, idPasoPagar, TypeAccionPasoPagar.INICIAR_PAGO,
				params);
		final String url = (String) ra.getParametroRetorno("url");
		Assert.isTrue(StringUtils.isNotBlank(url), "No se ha devuelto URL de redireccion a pago");
		dp = flujoTramitacionService.obtenerDetallePasos(idSesionTramitacion);
		this.logger.info("Detalle paso: " + dp.print());

		// - Simulamos retorno (carga de trámite desde fuera sesión activa)
		this.logger.info("Simulamos retorno...");
		flujoTramitacionService.cargarTramite(idSesionTramitacion, usuarioAutenticadoInfo);

		dp = flujoTramitacionService.obtenerDetallePasos(idSesionTramitacion);
		Assert.isTrue(dp.getActual().getTipo() == TypePaso.PAGAR, "Paso actual no es pagar");
		params = new ParametrosAccionPaso();
		params.addParametroEntrada("idPago", idPago);
		ra = flujoTramitacionService.accionPaso(idSesionTramitacion, idPasoPagar,
				TypeAccionPasoPagar.VERIFICAR_PAGO_PASARELA, params);
		final PagoVerificacion verificacionPago = (PagoVerificacion) ra.getParametroRetorno("pagoActualVerificacion");
		Assert.isTrue(verificacionPago.getRealizado() == TypeSiNo.SI, "Pago no se indica como pagado");
		dp = flujoTramitacionService.obtenerDetallePasos(idSesionTramitacion);
		this.logger.info("Detalle paso: " + dp.print());

		this.logger.info("Descargamos justificante...");
		params = new ParametrosAccionPaso();
		params.addParametroEntrada("idPago", idPago);
		ra = flujoTramitacionService.accionPaso(idSesionTramitacion, idPasoPagar,
				TypeAccionPasoPagar.DESCARGAR_JUSTIFICANTE, params);
		final byte[] justif = (byte[]) ra.getParametroRetorno("datos");
		Assert.isTrue(justif.length > 0, "No se puede obtener justificante");
	}

	/**
	 * Pago presencial.
	 *
	 * @param idSesionTramitacion
	 *                                id sesión
	 * @throws IOException
	 */
	private void flujoTramitacion_pagar_presencial(final String idSesionTramitacion,
			final UsuarioAutenticadoInfo usuarioAutenticadoInfo) throws IOException {

		DetallePasos dp;
		ResultadoIrAPaso rp;
		ResultadoAccionPaso ra;
		ParametrosAccionPaso params;

		String idPasoPagar;

		// - Pasamos a paso pagar
		dp = flujoTramitacionService.obtenerDetallePasos(idSesionTramitacion);
		rp = flujoTramitacionService.irAPaso(idSesionTramitacion, dp.getSiguiente());
		Assert.isTrue(StringUtils.equals(rp.getIdPasoActual(), dp.getSiguiente()),
				"No se ha podido pasar a siguiente paso");
		dp = flujoTramitacionService.obtenerDetallePasos(idSesionTramitacion);
		Assert.isTrue(dp.getActual().getTipo() == TypePaso.PAGAR, "Paso actual no es pagar");
		idPasoPagar = dp.getActual().getId();
		this.logger.info("Detalle paso: " + dp.print());

		// - Iniciamos pago electronico
		this.logger.info("Iniciamos pago presencial...");
		params = new ParametrosAccionPaso();
		params.addParametroEntrada("idPago", ((DetallePasoPagar) dp.getActual()).getPagos().get(0).getId());
		ra = flujoTramitacionService.accionPaso(idSesionTramitacion, idPasoPagar,
				TypeAccionPasoPagar.CARTA_PAGO_PRESENCIAL, params);

		dp = flujoTramitacionService.obtenerDetallePasos(idSesionTramitacion);
		this.logger.info("Detalle paso: " + dp.print());

		// - Descargamos carta pago
		this.logger.info("Descargamos carta pago...");
		params = new ParametrosAccionPaso();
		params.addParametroEntrada("idPago", ((DetallePasoPagar) dp.getActual()).getPagos().get(0).getId());
		ra = flujoTramitacionService.accionPaso(idSesionTramitacion, idPasoPagar,
				TypeAccionPasoPagar.DESCARGAR_JUSTIFICANTE, params);
		final byte[] justif = (byte[]) ra.getParametroRetorno("datos");
		Assert.isTrue(justif.length > 0, "No se puede obtener carta pago");
	}

	/**
	 * Test paso Debe saber.
	 *
	 * @param idSesionTramitacion
	 *                                id sesión tramitación
	 */
	private void flujoTramitacion_debeSaber(final String idSesionTramitacion) {
		final DetallePasos dp = flujoTramitacionService.obtenerDetallePasos(idSesionTramitacion);
		Assert.isTrue(dp.getActual().getTipo() == TypePaso.DEBESABER, "Paso inicial no es debe saber");
		this.logger.info("Detalle paso: " + dp.print());
	}

	/**
	 * Inicio de un trámite.
	 *
	 * @param usuarioAutenticadoInfo
	 *                                   id sesión tramitación
	 */
	private String flujoTramitacion_iniciarTramite(final String idTramite,
												   final UsuarioAutenticadoInfo usuarioAutenticadoInfo) {
		final Map<String, String> parametrosInicio = new HashMap<>();

		final String idSesionTramitacion = flujoTramitacionService.iniciarTramite(usuarioAutenticadoInfo, idTramite,
				SistragesMock.VERSION_TRAMITE, SistragesMock.IDIOMA, SistragesMock.ID_TRAMITE_CP, false, URL_INICIO,
				parametrosInicio);
		Assert.isTrue(usuarioAutenticadoInfo != null, "No se devuelve id sesion tramitacion");
		this.logger.info("Tramite iniciado: " + usuarioAutenticadoInfo);

		// Detalle tramite
		final DetalleTramite dt = flujoTramitacionService.obtenerDetalleTramite(idSesionTramitacion);
		Assert.isTrue(idSesionTramitacion.equals(dt.getTramite().getIdSesion()), "No coincide id sesion tramitacion");
		Assert.isTrue(dt.getFuncionarioHabilitado() == TypeSiNo.fromBoolean( usuarioAutenticadoInfo.getFuncionarioHabilitado() != null), "No coincide modo FH");
		this.logger.info("Detalle Tramite: " + dt.print());


		return idSesionTramitacion;
	}

	/**
	 * Formulario soporte incidencias: verificación funcionamiento formulario
	 * soporte de incidencias.
	 */
	@Test
	public void test5_soporteIncidencias() {

		final UsuarioAutenticadoInfo usuarioAutenticadoInfo = loginSimulado(TypeAutenticacion.AUTENTICADO);

		// Iniciar trámite
		final Map<String, String> parametrosInicio = new HashMap<>();
		final String idSesionTramitacion = flujoTramitacionService.iniciarTramite(usuarioAutenticadoInfo,
				SistragesMock.ID_TRAMITE, SistragesMock.VERSION_TRAMITE, SistragesMock.IDIOMA,
				SistragesMock.ID_TRAMITE_CP, false, URL_INICIO, parametrosInicio);
		Assert.isTrue(idSesionTramitacion != null, "No se devuelve id sesion tramitacion");
		this.logger.info("Tramite iniciado: " + idSesionTramitacion);

		// Detalle tramite
		final DetalleTramite dt = flujoTramitacionService.obtenerDetalleTramite(idSesionTramitacion);
		Assert.isTrue(idSesionTramitacion.equals(dt.getTramite().getIdSesion()), "No coincide id sesion tramitacion");
		this.logger.info("Detalle Tramite: " + dt.print());

		final AnexoFichero anexo = new AnexoFichero();
		anexo.setFileName("fichero.txt");
		anexo.setFileContent("Hola".getBytes());
		anexo.setFileContentType("text/plain");
		flujoTramitacionService.envioFormularioSoporte(idSesionTramitacion, usuarioAutenticadoInfo.getNif(),
				usuarioAutenticadoInfo.getNombre(), "961234567", "usu@correo.es",
				dt.getEntidad().getSoporte().getProblemas().get(0).getCodigo(), "Problema", "Mañana y tarde", anexo);

		this.logger.info("Email enviado");

	}

	private UsuarioAutenticadoInfo loginSimulado(final TypeAutenticacion auth) {

		// Recuperacion info login
		final InfoLoginTramite infoLogin = securityService.obtenerInfoLoginTramite(SistragesMock.ID_TRAMITE,
				SistragesMock.VERSION_TRAMITE, SistragesMock.ID_TRAMITE_CP, false, SistragesMock.IDIOMA);

		// Inicio sesion hacia redireccion
		// - Como se usa plugin mock, ponemos primero el metodo con el que se autentica
		final List<TypeMetodoAutenticacion> authList = new ArrayList<>();
		authList.add(TypeMetodoAutenticacion.CLAVE_CERTIFICADO);
		authList.add(TypeMetodoAutenticacion.ANONIMO);

		final String urlRedirect = securityService.iniciarSesionAutenticacion(
				SistragesMock.crearEntidad().getIdentificador(), SistragesMock.IDIOMA, authList, infoLogin.getQaa(),
				"http://localhost:8080", "http://localhost:8080", true);

		Assert.isTrue(urlRedirect != null, "No se ha devuelto url redireccion login");

		// Autenticar usuario (en modo mock, autentica segun primera letra del
		// ticket)
		final SesionInfo sesionInfo = new SesionInfo();
		sesionInfo.setIdioma(SistragesMock.IDIOMA);
		sesionInfo.setUserAgent("");
		final UsuarioAutenticadoInfo usuarioAutenticadoInfo = securityService.validarTicketAutenticacionClave(sesionInfo,
				auth.toString() + "123");
		return usuarioAutenticadoInfo;
	}

	/**
	 * Lee recurso de classpath.
	 *
	 * @param filePath
	 *                     path file
	 * @return contenido fichero
	 * @throws IOException
	 */
	private byte[] readResourceFromClasspath(final String filePath) throws IOException {
		try (final InputStream isFile = FlujoTramitacionService.class.getClassLoader().getResourceAsStream(filePath);) {
			final byte[] content = IOUtils.toByteArray(isFile);
			return content;
		}
	}

	/**
	 * Test paso registro.
	 *
	 * @param idSesionTramitacion id sesión
	 * @param fh
	 * @param modoFH
	 * @throws IOException
	 */
	private void flujoTramitacion_registro_electronico(final String idSesionTramitacion,
													   final UsuarioAutenticadoInfo usuarioAutenticadoInfo, PersonaDesglosado fh, final boolean registro, boolean modoFH) throws IOException {

		DetallePasos dp;
		ResultadoIrAPaso rp;
		ResultadoAccionPaso resPaso;
		ParametrosAccionPaso parametros;

		String idPaso;

		// - Pasamos a paso registrar
		dp = flujoTramitacionService.obtenerDetallePasos(idSesionTramitacion);
		rp = flujoTramitacionService.irAPaso(idSesionTramitacion, dp.getSiguiente());
		Assert.isTrue(StringUtils.equals(rp.getIdPasoActual(), dp.getSiguiente()),
				"No se ha podido pasar a siguiente paso");
		dp = flujoTramitacionService.obtenerDetallePasos(idSesionTramitacion);
		Assert.isTrue(dp.getActual().getTipo() == TypePaso.REGISTRAR, "Paso actual no es registrar");
		idPaso = dp.getActual().getId();
		this.logger.info("Detalle paso: " + dp.print());

		// -- Descargamos formulario
		final DocumentoRegistro formulario = ((DetallePasoRegistrar) dp.getActual()).getFormularios().get(0);
		parametros = new ParametrosAccionPaso();
		parametros.addParametroEntrada("idDocumento", formulario.getId());
		resPaso = flujoTramitacionService.accionPaso(idSesionTramitacion, idPaso,
				TypeAccionPasoRegistrar.DESCARGAR_DOCUMENTO, parametros);
		Assert.isTrue(((String) resPaso.getParametroRetorno("nombreFichero")).endsWith(".pdf"), "El fichero no es pdf");
		Assert.isTrue(((byte[]) resPaso.getParametroRetorno("datosFichero")).length > 0,
				"El fichero no tiene contenido");

		// -- Descargamos anexo
		if (registro) {
			final DocumentoRegistro anexo = ((DetallePasoRegistrar) dp.getActual()).getAnexos().get(0);
			parametros = new ParametrosAccionPaso();
			parametros.addParametroEntrada("idDocumento", anexo.getId());
			parametros.addParametroEntrada("instancia", anexo.getInstancia() + "");
			resPaso = flujoTramitacionService.accionPaso(idSesionTramitacion, idPaso,
					TypeAccionPasoRegistrar.DESCARGAR_DOCUMENTO, parametros);
			Assert.isTrue(((byte[]) resPaso.getParametroRetorno("datosFichero")).length > 0,
					"El fichero no tiene contenido");
		}

		// -- Descargamos pago
		if (registro && !modoFH) {
			final DocumentoRegistro pago = ((DetallePasoRegistrar) dp.getActual()).getPagos().get(0);
			parametros = new ParametrosAccionPaso();
			parametros.addParametroEntrada("idDocumento", pago.getId());
			resPaso = flujoTramitacionService.accionPaso(idSesionTramitacion, idPaso,
					TypeAccionPasoRegistrar.DESCARGAR_DOCUMENTO, parametros);
			Assert.isTrue(((String) resPaso.getParametroRetorno("nombreFichero")).endsWith(".pdf"),
					"El fichero no es pdf");
			Assert.isTrue(((byte[]) resPaso.getParametroRetorno("datosFichero")).length > 0,
					"El fichero no tiene contenido");
		}

		// -- Firmamos formulario
		if (registro) {
			parametros = new ParametrosAccionPaso();
			parametros.addParametroEntrada("idDocumento", formulario.getId());
			parametros.addParametroEntrada("instancia", "1");
			// En FH no hay que especificar firmante, ya que se pone auto en el flujo el FH
			if (!modoFH) {
				parametros.addParametroEntrada("firmante", usuarioAutenticadoInfo.getNif());
			}
			resPaso = flujoTramitacionService.accionPaso(idSesionTramitacion, idPaso,
					TypeAccionPasoRegistrar.INICIAR_FIRMA_DOCUMENTO, parametros);
			Assert.isTrue(resPaso.getParametroRetorno("url") != null, "No se ha retornado url inicio firma");
			// En FH vendrá como firmante el FH en el retorno de veriticar, ya que se pone auto en el flujo
			if (modoFH) {
				parametros.addParametroEntrada("firmante", usuarioAutenticadoInfo.getNif());
			}
			resPaso = flujoTramitacionService.accionPaso(idSesionTramitacion, idPaso,
					TypeAccionPasoRegistrar.VERIFICAR_FIRMA_DOCUMENTO, parametros);
			final FirmaVerificacion firmaVerificacion = (FirmaVerificacion) resPaso.getParametroRetorno("resultado");
			Assert.isTrue(
					firmaVerificacion.getRealizada() == TypeSiNo.SI && firmaVerificacion.getVerificada() == TypeSiNo.SI,
					"No se ha verificado la firma correctamente: " + firmaVerificacion.getDetalleError());

			dp = flujoTramitacionService.obtenerDetallePasos(idSesionTramitacion);
			this.logger.info("Detalle paso: " + dp.print());

			// -- Descargar firma
			parametros = new ParametrosAccionPaso();
			parametros.addParametroEntrada("idDocumento", formulario.getId());
			parametros.addParametroEntrada("instancia", "1");
			// Si es FH, no hay que pasar firmante se configura automáticamente
			if (!modoFH) {
				parametros.addParametroEntrada("firmante", usuarioAutenticadoInfo.getNif());
			}
			resPaso = flujoTramitacionService.accionPaso(idSesionTramitacion, idPaso,
					TypeAccionPasoRegistrar.DESCARGAR_FIRMA, parametros);
			Assert.isTrue((resPaso.getParametroRetorno("nombreFichero") != null
					&& resPaso.getParametroRetorno("datosFichero") != null), "No se ha recuperado firma");

		}

		// -- Registrar
		//	** Inicia sesion registro
		parametros = new ParametrosAccionPaso();
		resPaso = flujoTramitacionService.accionPaso(idSesionTramitacion, idPaso,
				TypeAccionPasoRegistrar.INICIAR_SESION_REGISTRO, parametros);
		// 	** Prepara registro
		parametros = new ParametrosAccionPaso();
		final ResultadoAccionPaso rapAsiento = flujoTramitacionService.accionPaso(idSesionTramitacion, idPaso,
				TypeAccionPasoRegistrar.PREPARAR_REGISTRO, parametros);
		RegistroIsolatedData registroIsolatedData = (RegistroIsolatedData) rapAsiento.getParametroRetorno("registroIsolatedData");
		//	** Realiza registro/reintento fuera de la transacción
		ResultadoRegistrar resultadoRegistro = registroIsolatedService.registrar(idSesionTramitacion, registroIsolatedData, false);
		Assert.isTrue(resultadoRegistro.getResultado() == TypeResultadoRegistro.CORRECTO, "No se podido registrar");
		//	** Finaliza registro
		parametros = new ParametrosAccionPaso();
		parametros.addParametroEntrada("asientoRegistral", registroIsolatedData.getAsiento());
		parametros.addParametroEntrada("resultadoRegistrar", resultadoRegistro);
		flujoTramitacionService.accionPaso(idSesionTramitacion, idPaso,
				TypeAccionPasoRegistrar.FINALIZAR_REGISTRO, parametros);
		// -- Paso terminado, pasa automáticamente a Guardar
		dp = flujoTramitacionService.obtenerDetallePasos(idSesionTramitacion);
		idPaso = dp.getActual().getId();
		Assert.isTrue(dp.getActual().getTipo() == TypePaso.GUARDAR, "No esta en paso guardar");
		Assert.isTrue(dp.getActual().getCompletado() == TypeSiNo.SI, "Paso registrar no esta completado");
		this.logger.info("Detalle paso: " + dp.print());

		// -- Paso Guardar: Descargar formulario
		parametros = new ParametrosAccionPaso();
		parametros.addParametroEntrada("idDocumento", formulario.getId());
		parametros.addParametroEntrada("instancia", "1");
		resPaso = flujoTramitacionService.accionPaso(idSesionTramitacion, idPaso,
				TypeAccionPasoGuardar.DESCARGAR_DOCUMENTO, parametros);
		Assert.isTrue((resPaso.getParametroRetorno("nombreFichero") != null
				&& resPaso.getParametroRetorno("datosFichero") != null), "No se ha recuperado documento");

		// -- Paso Guardar: Descargar firma formulario
		if (registro) {
			parametros = new ParametrosAccionPaso();
			parametros.addParametroEntrada("idDocumento", formulario.getId());
			parametros.addParametroEntrada("instancia", "1");
			// Si es FH, no hay que pasar firmante se configura automáticamente
			if (!modoFH) {
				parametros.addParametroEntrada("firmante", usuarioAutenticadoInfo.getNif());
			}
			resPaso = flujoTramitacionService.accionPaso(idSesionTramitacion, idPaso,
					TypeAccionPasoGuardar.DESCARGAR_FIRMA, parametros);
			Assert.isTrue((resPaso.getParametroRetorno("nombreFichero") != null
					&& resPaso.getParametroRetorno("datosFichero") != null), "No se ha recuperado firma");
		}

		// -- Paso Guardar: descargar justificante
		if (registro) {
			parametros = new ParametrosAccionPaso();
			resPaso = flujoTramitacionService.accionPaso(idSesionTramitacion, idPaso,
					TypeAccionPasoGuardar.DESCARGAR_JUSTIFICANTE, parametros);
			Assert.isTrue(resPaso.getParametroRetorno("nombreFichero") != null,
					"Justificante registro no tiene nombre fichero");
			Assert.isTrue(resPaso.getParametroRetorno("datosFichero") != null,
					"Justificante registro no tiene contenido");
		}

		// -- Paso Guardar: valorar trámite
		parametros = new ParametrosAccionPaso();
		parametros.addParametroEntrada("valoracion", "1");
		parametros.addParametroEntrada("problemas", "P1;P2;P3");
		parametros.addParametroEntrada("observaciones", "Observaciones valoración");
		resPaso = flujoTramitacionService.accionPaso(idSesionTramitacion, idPaso,
				TypeAccionPasoGuardar.VALORACION_TRAMITE, parametros);
		dp = flujoTramitacionService.obtenerDetallePasos(idSesionTramitacion);
		Assert.isTrue(((DetallePasoGuardar) dp.getActual()).getValoracion().getValorado() == TypeSiNo.SI,
				"No se ha valorado trámite");

	}

}
