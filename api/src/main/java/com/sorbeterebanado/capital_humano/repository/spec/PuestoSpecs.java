package com.sorbeterebanado.capital_humano.repository.spec;

import com.sorbeterebanado.capital_humano.domain.Empresa;
import com.sorbeterebanado.capital_humano.domain.Puesto;
import com.sorbeterebanado.capital_humano.repository.util.Joins;
import com.sorbeterebanado.capital_humano.repository.util.Texto;
import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.Expression;
import jakarta.persistence.criteria.Join;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.jpa.domain.Specification;

import java.util.ArrayList;

/**
 * Specifications de {@link Puesto}. Solo agregan los predicados que tienen valor.
 */
public final class PuestoSpecs {
    private PuestoSpecs() {
    }

    /**
     * Filtros de {@code buscarPuestos}: puestos activos, con la empresa cargada en
     * la misma consulta, ordenados por nombre de puesto y de empresa.
     *
     * @param codigo  id del puesto; {@code null} no filtra.
     * @param nombre  texto contenido en el nombre del puesto (sin distinguir mayúsculas); vacío no filtra.
     * @param empresa texto contenido en el nombre de la empresa (sin distinguir mayúsculas); vacío no filtra.
     * @return la especificación combinada.
     */
    public static Specification<Puesto> filtros(Long codigo, String nombre, String empresa) {
        return (root, query, cb) -> {
            var predicados = new ArrayList<Predicate>();
            predicados.add(cb.isFalse(root.get("eliminado")));
            Join<Puesto, Empresa> joinEmpresa = Joins.unir(root, "empresa", query);
            if (codigo != null) {
                predicados.add(cb.equal(root.get("id"), codigo));
            }
            if (!Texto.esVacio(nombre)) {
                predicados.add(contiene(cb, root.get("nombre"), nombre));
            }
            if (!Texto.esVacio(empresa)) {
                predicados.add(contiene(cb, joinEmpresa.get("nombre"), empresa));
            }
            if (!Joins.esConteo(query)) {
                query.orderBy(cb.asc(cb.lower(root.get("nombre"))),
                        cb.asc(cb.lower(joinEmpresa.get("nombre"))), cb.asc(root.get("id")));
            }
            return cb.and(predicados.toArray(Predicate[]::new));
        };
    }

    private static Predicate contiene(CriteriaBuilder cb, Expression<String> campo,
            String texto) {
        return cb.like(cb.lower(campo), cb.lower(cb.literal(Texto.patronContiene(texto))));
    }
}
