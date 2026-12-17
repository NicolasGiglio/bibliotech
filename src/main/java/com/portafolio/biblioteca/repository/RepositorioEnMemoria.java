package com.portafolio.biblioteca.repository;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;

/**
 * Implementación genérica en memoria. Conserva el orden de inserción.
 */
public class RepositorioEnMemoria<T, ID> implements Repositorio<T, ID> {

    private final Map<ID, T> datos = new LinkedHashMap<>();
    private final Function<T, ID> extractorId;

    public RepositorioEnMemoria(Function<T, ID> extractorId) {
        this.extractorId = extractorId;
    }

    @Override
    public T guardar(T entidad) {
        datos.put(extractorId.apply(entidad), entidad);
        return entidad;
    }

    @Override
    public Optional<T> buscarPorId(ID id) {
        return Optional.ofNullable(datos.get(id));
    }

    @Override
    public List<T> listar() {
        return new ArrayList<>(datos.values());
    }

    @Override
    public boolean eliminar(ID id) {
        return datos.remove(id) != null;
    }
}
