package es.caib.sistrahelp.frontend.controller;

import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Date;
import java.util.List;
import java.util.Objects;

import javax.faces.bean.ManagedBean;
import javax.faces.bean.ViewScoped;
import javax.inject.Inject;

import org.apache.commons.lang3.StringUtils;

import es.caib.sistrahelp.core.api.model.Alerta;
import es.caib.sistrahelp.core.api.model.Area;
import es.caib.sistrahelp.core.api.model.Entidad;
import es.caib.sistrahelp.core.api.model.FiltroAlerta;
import es.caib.sistrahelp.core.api.model.types.TypeIdioma;
import es.caib.sistrahelp.core.api.service.AlertaService;
import es.caib.sistrahelp.frontend.model.DialogResult;
import es.caib.sistrahelp.frontend.model.types.TypeModoAcceso;
import es.caib.sistrahelp.frontend.model.types.TypeNivelGravedad;
import es.caib.sistrahelp.frontend.util.UtilJSF;

@ManagedBean
@ViewScoped
public class DialogResumenDiario extends DialogControllerBase {

	@Inject
	private AlertaService alertaService;

	private Alerta data;
	private Date horaEnvio;
	private boolean activo;
	private String emails;
	private String idioma;
	private final List<String> idiomas = Arrays.asList(TypeIdioma.CATALAN.toString(), TypeIdioma.CASTELLANO.toString());

	public void init(final String modoApertura) {
		UtilJSF.checkSecOpenDialog(TypeModoAcceso.valueOf(modoApertura), null);
		final String idEntidad = getIdEntidadActiva();
		if (StringUtils.isBlank(idEntidad)) {
			throw new IllegalStateException(UtilJSF.getLiteral("dialogResumenDiario.error.entidad"));
		}
		data = buscarResumenDiario(idEntidad);
		modoAcceso = (data == null ? TypeModoAcceso.ALTA : TypeModoAcceso.EDICION).toString();
		if (isAlta()) {
			data = new Alerta();
			data.setNombre(UtilJSF.getLiteral("viewConfiguracionAlertas.resumenDiario"));
			data.setIdEntidad(idEntidad);
		}
		activo = isAlta() || data.isActivo();
		emails = data.getEmail() == null ? "" : String.join(";", data.getEmail());
		idioma = data.getIdioma() == null ? TypeIdioma.CATALAN.toString() : data.getIdioma();

		final String hora = isAlta() ? "00:00" : data.getHoraResumen();
		if (StringUtils.isBlank(hora)) {
			throw new IllegalStateException(UtilJSF.getLiteral("dialogResumenDiario.error.horaGuardada"));
		}
		final SimpleDateFormat formato = new SimpleDateFormat("HH:mm");
		formato.setLenient(false);
		try {
			horaEnvio = formato.parse(hora);
		} catch (ParseException e) {
			throw new IllegalStateException(UtilJSF.getLiteral("dialogResumenDiario.error.horaGuardada"), e);
		}
	}

	private String getIdEntidadActiva() {
		final Entidad entidad = UtilJSF.getSessionBean().getEntidad();
		return entidad == null ? null : entidad.getCodigoDIR3();
	}

	private Alerta buscarResumenDiario(final String idEntidad) {
		final FiltroAlerta filtro = new FiltroAlerta(null, idEntidad, null);
		Alerta resumen = null;
		for (final Alerta alerta : alertaService.listAlertaActivo(filtro, true)) {
			if ("RESUMEN_DIARIO".equals(alerta.getNombre()) || "RESUM_DIARI".equals(alerta.getNombre())) {
				if (resumen != null) {
					throw new IllegalStateException(UtilJSF.getLiteral("dialogResumenDiario.error.duplicado"));
				}
				resumen = alerta;
			}
		}
		return resumen;
	}

	public void aceptar() {
		final String idEntidad = getIdEntidadActiva();
		if (StringUtils.isBlank(idEntidad) || !idEntidad.equals(data.getIdEntidad())) {
			UtilJSF.addMessageContext(TypeNivelGravedad.WARNING, UtilJSF.getLiteral("dialogResumenDiario.error.entidad"));
			return;
		}
		final Alerta existente = buscarResumenDiario(idEntidad);
		if (!Objects.equals(existente == null ? null : existente.getCodigo(), data.getCodigo())) {
			UtilJSF.addMessageContext(TypeNivelGravedad.WARNING, UtilJSF.getLiteral("dialogResumenDiario.error.yaExiste"));
			return;
		}
		if (horaEnvio == null) {
			UtilJSF.addMessageContext(TypeNivelGravedad.WARNING, UtilJSF.getLiteral("error.horaEnvioRD"));
			return;
		}
		if (!idiomas.contains(idioma)) {
			UtilJSF.addMessageContext(TypeNivelGravedad.WARNING, UtilJSF.getLiteral("dialogResumenDiario.error.idioma"));
			return;
		}
		if (StringUtils.isBlank(emails)) {
			UtilJSF.addMessageContext(TypeNivelGravedad.WARNING, UtilJSF.getLiteral("error.email.vacio"));
			return;
		}
		final List<String> destinatarios = new ArrayList<>();
		for (final String correo : emails.split(";", -1)) {
			if (!UtilJSF.isEmailValido(correo.trim())) {
				UtilJSF.addMessageContext(TypeNivelGravedad.WARNING, UtilJSF.getLiteral("error.email.formato"));
				return;
			}
			destinatarios.add(correo.trim());
		}

		final List<String> areas = new ArrayList<>();
		for (final Area area : UtilJSF.getSessionBean().getListaAreasEntidad()) {
			areas.add(area.getIdentificador());
		}
		data.setActivo(activo);
		data.setEmail(destinatarios);
		data.setIdioma(idioma);
		data.setHoraResumen(new SimpleDateFormat("HH:mm").format(horaEnvio));
		data.setTipo("E");
		data.setListaAreas(areas);
		data.setTramite(null);
		data.setVersion(null);
		data.setEventos(new ArrayList<String>());
		data.setIntervaloEvaluacion(null);
		data.setPeriodoEvaluacion(null);
		data.setModoEvaluacion(null);

		if (isAlta()) {
			final Long codigo = alertaService.addAlerta(data);
			if (codigo == null) {
				throw new IllegalStateException(UtilJSF.getLiteral("dialogResumenDiario.error.guardado"));
			}
			data.setCodigo(codigo);
		} else {
			alertaService.updateAlerta(data);
		}
		final DialogResult result = new DialogResult();
		result.setModoAcceso(TypeModoAcceso.valueOf(modoAcceso));
		result.setResult(data.getCodigo());
		UtilJSF.closeDialog(result);
	}

	public void cancelar() {
		final DialogResult result = new DialogResult();
		result.setModoAcceso(TypeModoAcceso.valueOf(modoAcceso));
		result.setCanceled(true);
		UtilJSF.closeDialog(result);
	}

	public void ayuda() {
		UtilJSF.openHelp("dialogResumenDiario");
	}

	public Date getHoraEnvio() {
		return horaEnvio;
	}

	public void setHoraEnvio(final Date horaEnvio) {
		this.horaEnvio = horaEnvio;
	}

	public boolean isActivo() {
		return activo;
	}

	public void setActivo(final boolean activo) {
		this.activo = activo;
	}

	public String getEmails() {
		return emails;
	}

	public void setEmails(final String emails) {
		this.emails = emails;
	}

	public String getIdioma() {
		return idioma;
	}

	public void setIdioma(final String idioma) {
		this.idioma = idioma;
	}

	public List<String> getIdiomas() {
		return idiomas;
	}
}
