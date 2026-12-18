package ar.ospim.empleadores.nuevo.app.servicios.convenio;

import java.math.BigDecimal;

import ar.ospim.empleadores.nuevo.infra.out.store.repository.entity.Convenio;

public interface ConvenioTotalesService {

	public void actualizarTotales(Convenio convenio);
	public BigDecimal calcularCapital(Convenio convenio);
	public BigDecimal calcularSaldoAFavor(Convenio convenio);
	public BigDecimal calcularInteres(Convenio convenio);
	
}
