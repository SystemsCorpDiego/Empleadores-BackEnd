package ar.ospim.empleadores.nuevo.app.servicios.convenio;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.stream.Collectors;

import org.springframework.context.MessageSource;
import org.springframework.stereotype.Service;

import ar.ospim.empleadores.comun.exception.BusinessException;
import ar.ospim.empleadores.exception.CommonEnumException;
import ar.ospim.empleadores.nuevo.infra.input.rest.app.deuda.dto.CalcularCuotasCalculadaDto;
import ar.ospim.empleadores.nuevo.infra.input.rest.app.deuda.dto.PlanPagoDto;
import ar.ospim.empleadores.nuevo.infra.out.store.ConvenioStorage;
import ar.ospim.empleadores.nuevo.infra.out.store.repository.ConvenioCuotaChequeRepository;
import ar.ospim.empleadores.nuevo.infra.out.store.repository.ConvenioCuotaRepository;
import ar.ospim.empleadores.nuevo.infra.out.store.repository.EmpresaRepository;
import ar.ospim.empleadores.nuevo.infra.out.store.repository.entity.Convenio;
import ar.ospim.empleadores.nuevo.infra.out.store.repository.entity.ConvenioCuota;
import ar.ospim.empleadores.nuevo.infra.out.store.repository.entity.Empresa;
import lombok.AllArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@Service
@AllArgsConstructor
public class ConvenioCuotasCalcularImpl implements ConvenioCuotasCalcular {

	private final MessageSource messageSource;
	private final ConvenioTotalesService convenioTotalesService;
	private final ConvenioCuotaChequeRepository convenioCuotaChequeRepository;
	private final ConvenioCuotaRepository convenioCuotaRepository;
	private final ConvenioStorage storage;
	private final EmpresaRepository empresaRepository;
	private final ConvenioInteresService convenioInteresService;
	
	
	@Override
	public Convenio run(Convenio convenio, PlanPagoDto planPago) {
		// Modificacion de Convenio
		// convenio tiene un plan Pago => se actualiza al NUEVO
		
		boolean esAlta = false;
		if ( convenio.getId() == null) 
			esAlta = true;

		convenio.setIntencionDePago( planPago.getIntencionPago() );
		convenio.setMedioPago(planPago.getMedioPago());
		
		if ( !esAlta ) {
			if ( convenio.getCuotasCanti() != null && planPago.getCantidadCuota() < convenio.getCuotasCanti() ) {
				//borro las cuotas sobrantes y sus cheques 			
				for (ConvenioCuota reg : convenio.getCuotas()) {
					if ( reg.getCuotaNro() > planPago.getCantidadCuota()) {
						convenioCuotaChequeRepository.deleteByConvenioCuotaId(reg.getId());					
						convenioCuotaRepository.deleteById(reg.getId());					
					}
				}
				convenioCuotaChequeRepository.flush();
				convenioCuotaRepository.flush();
				
				List<ConvenioCuota> filtered = convenio.getCuotas().stream()
		                .filter(c -> c.getCuotaNro() <= planPago.getCantidadCuota() )
		                .collect(Collectors.toList());
				convenio.setCuotas(filtered);
			}
		}
		
		
		convenio.setCuotasCanti(planPago.getCantidadCuota());		
		actualizarCuotas(convenio);		
		
		if ( !esAlta ) 
			convenio = grabar(convenio);
		
		
		return convenio;
	}

	public Convenio grabar(Convenio convenio) {
		
		if ( convenio.getCuotas() != null ) {
			 for (ConvenioCuota caj:  convenio.getCuotas()) {
					caj = convenioCuotaRepository.save(caj);
			}
		}
		convenioCuotaRepository.flush();
		
		storage.actualizarModoPago(convenio.getId(), convenio.getCuotasCanti(), convenio.getIntencionDePago());
		
		//al grabar las cuotas, tambien grabo los importes para que los intereses queden reflejados
		storage.actualizarImportes(convenio.getId(), convenio.getImporteDeuda(), convenio.getImporteIntereses(),
				convenio.getImporteSaldoFavor());
		
		return convenio;
	}
	
	@Override
	public Convenio run(Convenio convenio) {
		// Alta de Convenio: se debe construir un plan de Pago.-  
		boolean esAlta = false;
		if ( convenio.getId() == null ) 
			esAlta = true;
		
		actualizarCuotas(convenio);		
		
		if ( !esAlta )
			convenio = grabar(convenio);
		
		return convenio;
	}


	@Override
	public List<CalcularCuotasCalculadaDto> run(Integer empresaId, BigDecimal capital, Integer cuotas, LocalDate vencimiento ) {
		
		if (empresaId == null) {
			String errorMsg = messageSource.getMessage(CommonEnumException.ATRIBUTO_OBLIGADO.getMsgKey(), null, new Locale("es"));
			throw new BusinessException(CommonEnumException.ATRIBUTO_OBLIGADO.name(), String.format(errorMsg, " empresaId") );			
		}
		
		String cuit = null;
		try {
			Empresa empresa = empresaRepository.getById(empresaId);
			cuit = empresa.getCuit();
		} catch (Exception e) {
			String errorMsg = messageSource.getMessage(CommonEnumException.REGISTRO_INEXISTENTE_ID.getMsgKey(), null, new Locale("es"));
			throw new BusinessException(CommonEnumException.REGISTRO_INEXISTENTE_ID.name(), String.format(errorMsg,  " Empresa ( " + empresaId + ") " ) );			
		}
		
		return run(cuit, capital, cuotas, vencimiento );
	}
	
	@Override
	public List<CalcularCuotasCalculadaDto> run(String cuit, BigDecimal capital, Integer cuotas, LocalDate vencimiento ) {
		if ( capital == null || capital.compareTo(BigDecimal.ZERO) < 1 ) {
			String errorMsg = messageSource.getMessage(CommonEnumException.ATRIBUTO_MAYOR_A_CERO.getMsgKey(), null, new Locale("es"));
			throw new BusinessException(CommonEnumException.ATRIBUTO_MAYOR_A_CERO.name(), String.format(errorMsg, "El Capital de las Cuotas ") );			
		}
		if ( cuotas == null || cuotas < 1 ) {
			String errorMsg = messageSource.getMessage(CommonEnumException.ATRIBUTO_MAYOR_A_CERO.getMsgKey(), null, new Locale("es"));
			throw new BusinessException(CommonEnumException.ATRIBUTO_MAYOR_A_CERO.name(), String.format(errorMsg, "La cantida de Cuotas") );			
		}
		

		if ( vencimiento == null ) {
			String errorMsg = messageSource.getMessage(CommonEnumException.ATRIBUTO_OBLIGADO.getMsgKey(), null, new Locale("es"));
			throw new BusinessException(CommonEnumException.ATRIBUTO_OBLIGADO.name(), String.format(errorMsg, "Intención de Pago") );			
		}
		
		if ( vencimiento.isBefore(LocalDate.now()) ) {			
			String errorMsg = messageSource.getMessage(CommonEnumException.ERROR_FECHA_PASADA.getMsgKey(), null, new Locale("es"));
			throw new BusinessException(CommonEnumException.ERROR_FECHA_PASADA.name(), String.format(errorMsg, "Intención de Pago") );			
		}
		
		List<CalcularCuotasCalculadaDto> lst = new ArrayList<CalcularCuotasCalculadaDto>();
		CalcularCuotasCalculadaDto cuota = new CalcularCuotasCalculadaDto();
		BigDecimal capitalCuota = capital.divide( BigDecimal.valueOf(cuotas), 2, RoundingMode.HALF_UP);
		LocalDate calculoFechaInicio = LocalDate.now(); //Solo calculo interes de Hoy a vto.-
		LocalDate calculoFechaVtoCuota = vencimiento;
		int cuotaNro = 1;
		
		cuota.setNumero(cuotaNro);
		cuota.setImporte(capitalCuota);
		cuota.setVencimiento(calculoFechaVtoCuota);
		
		//20251024: la 1er cuota va sin interés.-". 
		//20260214: Analia => hay q ponerle intereses a la 1er cuota.
		//20260330: Si el convenio tiene 1 cuota se calcula interes, sino la 1er cuota va sin interes.-
		if ( cuotas == 1 ) {
			cuota.setInteres( convenioInteresService.calcularInteres(cuit, capitalCuota, calculoFechaInicio, calculoFechaVtoCuota) );
		} else {
			cuota.setInteres( BigDecimal.ZERO );
		}
		
		lst.add(cuota);
		
		for ( cuotaNro = 2;  cuotaNro<=cuotas;  cuotaNro++) {
			cuota = new CalcularCuotasCalculadaDto();
			calculoFechaVtoCuota = calculoFechaVtoCuota.plusMonths(1);
			
			cuota.setNumero(cuotaNro);
			cuota.setImporte(capitalCuota);
			cuota.setVencimiento(calculoFechaVtoCuota);
			cuota.setInteres( convenioInteresService.calcularInteres(cuit, capitalCuota, calculoFechaInicio, calculoFechaVtoCuota) );
			
			lst.add(cuota);
		}
			
		return lst;	
	}
	
	private ConvenioCuota setCuota(Convenio convenio, CalcularCuotasCalculadaDto dto) {
		ConvenioCuota cuota = null;
		
		if ( convenio.getCuotas() != null ) {
			for ( ConvenioCuota cuotaReg: convenio.getCuotas()) {
				if  ( cuotaReg.getCuotaNro().equals(dto.getNumero()) ) {
					cuota = cuotaReg;
				}
			}
		}
		if ( cuota == null ) {
			cuota = new ConvenioCuota();
		}
		cuota.setConvenio(convenio);
		cuota.setCuotaNro(dto.getNumero());
		cuota.setImporte(dto.getImporte());
		cuota.setInteres( dto.getInteres() );
		cuota.setVencimiento( dto.getVencimiento() );
		return cuota;
	}
	
	private void actualizarCuotas(Convenio convenio) {
		ConvenioCuota cuota = null;
		BigDecimal capital = convenioTotalesService.calcularCapital(convenio); 

		//Descuento Saldo a Favor antes de calcular Cuotas.-
		//Se calcula desde los ajustes (no se lee convenio.importeSaldoFavor): en la modificacion
		//ese campo todavia tiene el valor de la base, anterior a sincronizar los ajustes.-
		BigDecimal saldoAFavor = convenioTotalesService.calcularSaldoAFavor(convenio);
		convenio.setImporteSaldoFavor(saldoAFavor);
		if ( saldoAFavor.compareTo(BigDecimal.ZERO)>0 ) {
			capital = capital.subtract(saldoAFavor);
		}
				
		BigDecimal totalInteres = BigDecimal.ZERO; 
		Integer cantiCuotas = convenio.getCuotasCanti();
		LocalDate vencimiento = convenio.getIntencionDePago();
		List<ConvenioCuota> cuotasNew = new ArrayList<ConvenioCuota>();
		
		List<CalcularCuotasCalculadaDto> lst = run(convenio.getEmpresa().getCuit(), capital, cantiCuotas, vencimiento);
		for (CalcularCuotasCalculadaDto cuotaDto : lst) {
			cuota = setCuota(convenio, cuotaDto);
			cuotasNew.add(cuota);
			totalInteres = totalInteres.add(cuota.getInteres());
		}
		convenio.setCuotas(cuotasNew);
		convenio.setImporteIntereses( totalInteres );
	}
	
}
