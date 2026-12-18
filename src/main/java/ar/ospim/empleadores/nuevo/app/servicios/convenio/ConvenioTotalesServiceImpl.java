package ar.ospim.empleadores.nuevo.app.servicios.convenio;

import java.math.BigDecimal;

import org.springframework.stereotype.Service;

import ar.ospim.empleadores.nuevo.infra.out.store.repository.entity.Convenio;
import ar.ospim.empleadores.nuevo.infra.out.store.repository.entity.ConvenioActa;
import ar.ospim.empleadores.nuevo.infra.out.store.repository.entity.ConvenioAjuste;
import ar.ospim.empleadores.nuevo.infra.out.store.repository.entity.ConvenioCuota;
import ar.ospim.empleadores.nuevo.infra.out.store.repository.entity.ConvenioPeriodoDetalle;
import lombok.AllArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@Service
@AllArgsConstructor
public class ConvenioTotalesServiceImpl implements ConvenioTotalesService {

	public void actualizarTotales(Convenio convenio) {
		BigDecimal capitalDeuda = BigDecimal.ZERO;
		capitalDeuda = calcularCapital(convenio);
		convenio.setImporteDeuda(capitalDeuda);

		BigDecimal saldoAFavorDeuda = BigDecimal.ZERO;
		saldoAFavorDeuda = calcularSaldoAFavor(convenio);
		convenio.setImporteSaldoFavor(saldoAFavorDeuda);
		
		BigDecimal interesDeuda = BigDecimal.ZERO;
		interesDeuda = calcularInteres(convenio);
		convenio.setImporteIntereses(interesDeuda);
	}
	
	public BigDecimal calcularCapital(Convenio convenio) {
		BigDecimal importe = BigDecimal.ZERO;

		if (convenio.getPeriodos() != null) {
			for (ConvenioPeriodoDetalle cp : convenio.getPeriodos()) {
				if (cp.getImporte() != null)
					importe = importe.add(cp.getImporte());
				if (cp.getInteres() != null)
					importe = importe.add(cp.getInteres());
			}
		}

		if (convenio.getActas() != null) {
			for (ConvenioActa ca : convenio.getActas()) {
				if (ca.getActa() != null) {
					if (ca.getActa().getCapital() != null)
						importe = importe.add(ca.getActa().getCapital());
					if (ca.getActa().getInteres() != null)
						importe = importe.add(ca.getActa().getInteres());
					if (ca.getActa().getInteresEmpleadores() != null)
						importe = importe.add(ca.getActa().getInteresEmpleadores());
				}
			}
		}

		return importe;
	}

	
	public BigDecimal calcularSaldoAFavor(Convenio convenio) {
		BigDecimal importe = BigDecimal.ZERO;
		if (convenio.getAjustes() != null) {
			for (ConvenioAjuste caj : convenio.getAjustes()) {
				if (caj.getImporte() != null)
					importe = importe.add(caj.getImporte());
			}
		}

		return importe;
	}
	
	
	public BigDecimal calcularInteres(Convenio convenio) {
		BigDecimal importe = BigDecimal.ZERO;
		if (convenio.getCuotas() != null) {
			for (ConvenioCuota cuota : convenio.getCuotas()) {
				if (cuota.getInteres() != null)
					importe = importe.add(cuota.getInteres());
			}
		}
		return importe;
	}

}
