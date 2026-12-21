package ar.ospim.empleadores.nuevo.infra.out.store.repository;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import ar.ospim.empleadores.nuevo.infra.out.store.repository.entity.ConvenioSeteo;

@Repository
public interface ConvenioSeteoRepository extends JpaRepository< ConvenioSeteo, Integer>{

	
	@Query(value ="select * FROM convenio_seteo i "
			+ " where ?1 BETWEEN i.desde and COALESCE(i.hasta, ?1) "
			+ " and     i.cuit IS NULL "
			+ " order by i.id "
			+ " LIMIT 1 ",
			nativeQuery = true
			)
	Optional<ConvenioSeteo> findContenido(LocalDate desde);

	@Query(value ="select * FROM convenio_seteo i "
			+ " where ?1 BETWEEN i.desde and COALESCE(i.hasta, ?1) "
			+ " and     i.cuit IS NULL "
			+ " and     i.id <> ?2 "
			+ " order by i.id "
			+ " LIMIT 1 ",
			nativeQuery = true
			)
	Optional<ConvenioSeteo> findContenido(LocalDate desde, Integer id);

	
	@Query(value ="select * FROM convenio_seteo i "
			+ " where i.cuit = ?1 "
			+ " and     ?2 BETWEEN i.desde and COALESCE(i.hasta, ?2) "
			+ " order by i.id "
			+ " LIMIT 1 ",
			nativeQuery = true
			)
	Optional<ConvenioSeteo> findContenido(String cuit, LocalDate desde);

	@Query(value ="select * FROM convenio_seteo i "
			+ " where i.cuit = ?1 "
			+ " and     ?2 BETWEEN i.desde and COALESCE(i.hasta, ?2) "
			+ " and     i.id <> ?3 "
			+ " order by i.id "
			+ " LIMIT 1 ",
			nativeQuery = true
			)
	Optional<ConvenioSeteo> findContenido(String cuit, LocalDate desde, Integer id);

	@Query(value ="select * FROM convenio_seteo i "
			+ " where i.cuit IS NULL "
			+ " and     ?1 BETWEEN i.desde and COALESCE(i.hasta, ?1) "
			+ " order by i.id "
			+ " LIMIT 1 ",
			nativeQuery = true
			)
	Optional<ConvenioSeteo> findContenidoGeneral( LocalDate desde );

	// Solapamiento de vigencias: dos rangos se pisan si cada uno empieza antes de que termine el otro.-
	// hasta NULL = sin fin. Para un alta, id = 0 (no excluye ningun registro).-
	@Query(value ="select * FROM convenio_seteo i "
			+ " where i.cuit IS NULL "
			+ " and     i.id <> ?3 "
			+ " and     i.desde <= ?2 "
			+ " and     COALESCE(i.hasta, DATE '9999-12-31') >= ?1 "
			+ " order by i.id "
			+ " LIMIT 1 ",
			nativeQuery = true
			)
	Optional<ConvenioSeteo> findSolapadoGeneral(LocalDate desde, LocalDate hasta, Integer id);

	@Query(value ="select * FROM convenio_seteo i "
			+ " where i.cuit = ?1 "
			+ " and     i.id <> ?4 "
			+ " and     i.desde <= ?3 "
			+ " and     COALESCE(i.hasta, DATE '9999-12-31') >= ?2 "
			+ " order by i.id "
			+ " LIMIT 1 ",
			nativeQuery = true
			)
	Optional<ConvenioSeteo> findSolapado(String cuit, LocalDate desde, LocalDate hasta, Integer id);
	
	
	@Query( value ="select getintereses_convenio as interes from public.getintereses_convenio(?1, ?2, ?3, cast(?4 as date) , cast(?5 as date) )" ,
			nativeQuery = true)
	BigDecimal calcularInteres(String cuit, BigDecimal capital, BigDecimal interes, LocalDate desde, LocalDate hasta);

}
