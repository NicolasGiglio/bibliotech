package com.portafolio.biblioteca.repository;

import java.util.List;
import java.util.Optional;

/**
 * Contrato genérico de persistencia (patrón Repository).
 *
 * @param <T>  tipo de entidad
 * @param <ID> tipo de su identificador
 */
public interface Repositorio<T, ID> {

    T guardar(T entidad);

    Optional<T> buscarPorId(ID id);

    List<T> listar();

    boolean eliminar(ID id);

    default boolean existe(ID id) {
        return buscarPorId(id).isPresent();
    }
}
