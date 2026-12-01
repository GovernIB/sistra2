package es.caib.sistra2.commons.plugins.pago.paymentib;

import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Properties;

import es.caib.paymentib.rest.api.v1.RDatosVerificarPago;
import es.caib.sistra2.commons.plugins.pago.api.DatosVerificarPago;
import org.fundaciobit.pluginsib.core.utils.AbstractPluginProperties;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.http.client.support.BasicAuthorizationInterceptor;
import org.springframework.web.client.RestTemplate;

import es.caib.paymentib.rest.api.v1.RDatosInicioPago;
import es.caib.paymentib.rest.api.v1.RDatosPago;
import es.caib.paymentib.rest.api.v1.REstadoPago;
import es.caib.sistra2.commons.plugins.pago.api.DatosPago;
import es.caib.sistra2.commons.plugins.pago.api.EstadoPago;
import es.caib.sistra2.commons.plugins.pago.api.IComponentePagoPlugin;
import es.caib.sistra2.commons.plugins.pago.api.PagoPluginException;
import es.caib.sistra2.commons.plugins.pago.api.RedireccionPago;
import es.caib.sistra2.commons.plugins.pago.api.TypeEstadoPago;

/**
 * Clase componente pago de paymentib.
 *
 * @author Indra
 *
 */
public class ComponentePagoPaymentIBPlugin extends AbstractPluginProperties implements IComponentePagoPlugin {

	/** Prefix. */
	public static final String IMPLEMENTATION_BASE_PROPERTY = "paymentib.";

	/**
	 * Constructor.
	 *
	 * @param prefijoPropiedades
	 *                               prefijo props
	 * @param properties
	 *                               propiedades
	 */
	public ComponentePagoPaymentIBPlugin(final String prefijoPropiedades, final Properties properties) {
		super(prefijoPropiedades, properties);
	}

	@Override
	public RedireccionPago iniciarPagoElectronico(final DatosPago datosPago, final String urlCallback)
			throws PagoPluginException {

		final RestTemplate restTemplate = new RestTemplate();
		restTemplate.getInterceptors().add(new BasicAuthorizationInterceptor(getPropiedad("usr"), getPropiedad("pwd")));

		final HttpHeaders headers = new HttpHeaders();
		headers.setContentType(MediaType.APPLICATION_JSON);

		final RDatosInicioPago datos = new RDatosInicioPago();
		final RDatosPago rdatosPago = new RDatosPago();
		rdatosPago.setAplicacionId(getPropiedad("idAplicacion"));
		rdatosPago.setConcepto(datosPago.getConcepto());
		rdatosPago.setDetallePago(datosPago.getDetallePago());
		rdatosPago.setEntidadId(datosPago.getEntidadId());
		rdatosPago.setIdioma(datosPago.getIdioma());
		rdatosPago.setImporte(datosPago.getImporte());
		rdatosPago.setMultiplicador(datosPago.getMultiplicador());
		rdatosPago.setModelo(datosPago.getModelo());
		rdatosPago.setOrganismoId(datosPago.getOrganismoId());
		rdatosPago.setPasarelaId(datosPago.getPasarelaId());
		rdatosPago.setSujetoPasivoNif(datosPago.getSujetoPasivoNif());
		rdatosPago.setSujetoPasivoNombre(datosPago.getSujetoPasivoNombre());
		rdatosPago.setTasaId(datosPago.getTasaId());
		rdatosPago.setMetodosPago(datosPago.getMetodosPago());
		rdatosPago.setIdTramite(datosPago.getIdTramite());
		rdatosPago.setVersionTramite(datosPago.getVersionTramite());

		datos.setDatosPago(rdatosPago);
		datos.setUrlCallback(urlCallback);

		final HttpEntity<RDatosInicioPago> request = new HttpEntity<>(datos, headers);
		final ResponseEntity<RedireccionPago> response = restTemplate
				.postForEntity(getPropiedad("url") + "/iniciarPagoElectronico/", request, RedireccionPago.class);

		return response.getBody();
	}

	@Override
	public EstadoPago verificarPagoElectronico(final String identificador, final DatosVerificarPago datosVerificarPago) throws PagoPluginException {

		final RestTemplate restTemplate = new RestTemplate();

		restTemplate.getInterceptors().add(new BasicAuthorizationInterceptor(getPropiedad("usr"), getPropiedad("pwd")));

		final REstadoPago resRest;
		if (datosVerificarPago == null) {
			// Peticion verificar pago sin datos adicionales
			resRest = restTemplate.getForObject(
					getPropiedad("url") + "/verificarPagoElectronico/" + identificador, REstadoPago.class);
		} else {
			// Peticion verificar pago con datos adicionales
			final RDatosVerificarPago rdatosVerificarPago = new RDatosVerificarPago();
			rdatosVerificarPago.setSujetoPasivoNif(datosVerificarPago.getSujetoPasivoNif());
			rdatosVerificarPago.setSujetoPasivoNombre(datosVerificarPago.getSujetoPasivoNombre());
			rdatosVerificarPago.setModelo(datosVerificarPago.getModelo());
			rdatosVerificarPago.setConcepto(datosVerificarPago.getConcepto());
			rdatosVerificarPago.setTasaId(datosVerificarPago.getTasaId());
			rdatosVerificarPago.setImporte(datosVerificarPago.getImporte());
			rdatosVerificarPago.setMultiplicador(datosVerificarPago.getMultiplicador());

			final HttpHeaders headers = new HttpHeaders();
			headers.setContentType(MediaType.APPLICATION_JSON);
			final HttpEntity<RDatosVerificarPago> request = new HttpEntity<>(rdatosVerificarPago, headers);
			resRest = restTemplate.postForObject(
					getPropiedad("url") + "/verificarPagoElectronicoConDatos/" + identificador,
					request, REstadoPago.class);
		}

		final EstadoPago res = new EstadoPago();
		res.setEstado(TypeEstadoPago.fromString(resRest.getEstado()));
		res.setFechaPago(deformateaFecha(resRest.getFechaPago()));
		res.setLocalizador(resRest.getLocalizador());
		res.setMetodoPago(resRest.getMetodoPago());
		res.setCodigoErrorPasarela(resRest.getCodigoErrorPasarela());
		res.setMensajeErrorPasarela(resRest.getMensajeErrorPasarela());
		res.setDatosCorrectos(resRest.isDatosCorrectos());
		return res;
	}

	@Override
	public byte[] obtenerJustificantePagoElectronico(final String identificador) throws PagoPluginException {

		final RestTemplate restTemplate = new RestTemplate();

		restTemplate.getInterceptors().add(new BasicAuthorizationInterceptor(getPropiedad("usr"), getPropiedad("pwd")));

		final byte[] resRest = restTemplate.getForObject(
				getPropiedad("url") + "/obtenerJustificantePagoElectronico/" + identificador, byte[].class);

		return resRest;

	}

	@Override
	public int consultaTasa(final String idPasarela, final String idTasa) throws PagoPluginException {

		final RestTemplate restTemplate = new RestTemplate();

		restTemplate.getInterceptors().add(new BasicAuthorizationInterceptor(getPropiedad("usr"), getPropiedad("pwd")));

		final Integer resRest = restTemplate
				.getForObject(getPropiedad("url") + "/consultaTasa/" + idPasarela + "/" + idTasa, Integer.class);

		return resRest;
	}

	@Override
	public boolean permitePagoPresencial(final String idPasarela) throws PagoPluginException {
		final RestTemplate restTemplate = new RestTemplate();

		restTemplate.getInterceptors().add(new BasicAuthorizationInterceptor(getPropiedad("usr"), getPropiedad("pwd")));

		final String resRest = restTemplate.getForObject(getPropiedad("url") + "/permitePagoPresencial/" + idPasarela,
				String.class);

		return Boolean.parseBoolean(resRest);
	}


	@Override
	public byte[] obtenerCartaPagoPresencial(final DatosPago datosPago) throws PagoPluginException {
		final RestTemplate restTemplate = new RestTemplate();

		restTemplate.getInterceptors().add(new BasicAuthorizationInterceptor(getPropiedad("usr"), getPropiedad("pwd")));

		final HttpHeaders headers = new HttpHeaders();
		headers.setContentType(MediaType.APPLICATION_JSON);

		final RDatosPago rdatosPago = new RDatosPago();
		rdatosPago.setAplicacionId(getPropiedad("idAplicacion"));
		rdatosPago.setConcepto(datosPago.getConcepto());
		rdatosPago.setDetallePago(datosPago.getDetallePago());
		rdatosPago.setEntidadId(datosPago.getEntidadId());
		rdatosPago.setIdioma(datosPago.getIdioma());
		rdatosPago.setImporte(datosPago.getImporte());
		rdatosPago.setModelo(datosPago.getModelo());
		rdatosPago.setOrganismoId(datosPago.getOrganismoId());
		rdatosPago.setPasarelaId(datosPago.getPasarelaId());
		rdatosPago.setSujetoPasivoNif(datosPago.getSujetoPasivoNif());
		rdatosPago.setSujetoPasivoNombre(datosPago.getSujetoPasivoNombre());
		rdatosPago.setTasaId(datosPago.getTasaId());

		final HttpEntity<RDatosPago> request = new HttpEntity<>(rdatosPago, headers);
		final ResponseEntity<byte[]> response = restTemplate
				.postForEntity(getPropiedad("url") + "/obtenerCartaPagoPresencial/", request, byte[].class);

		return response.getBody();
	}

	/**
	 * Obtiene propiedad.
	 *
	 * @param propiedad
	 *                      propiedad
	 * @return valor
	 * @throws PagoPluginException
	 */
	private String getPropiedad(final String propiedad) throws PagoPluginException {
		final String res = getProperty(PAGO_BASE_PROPERTY + IMPLEMENTATION_BASE_PROPERTY + propiedad);
		if (res == null) {
			throw new PagoPluginException("No se ha especificado parametro " + propiedad + " en propiedades");
		}
		return res;
	}

	/**
	 * Deformatea fecha.
	 *
	 * @param pFecha
	 *                   fecha
	 * @return fecha
	 * @throws PagoPluginException
	 */
	private Date deformateaFecha(final String pFecha) throws PagoPluginException {
		Date res = null;
		if (pFecha != null) {
			final SimpleDateFormat df = new SimpleDateFormat("dd/MM/yyyy HH:mm:ss");
			df.setLenient(false);
			try {
				res = df.parse(pFecha);
				return res;
			} catch (final ParseException e) {
				throw new PagoPluginException("Error al interpretar fecha: " + pFecha, e);
			}
		}
		return res;
	}

}
