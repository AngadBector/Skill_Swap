package com.skillswap.interfaces;

import com.skillswap.exception.DatabaseException;
import java.util.List;
import java.util.Optional;

/**
 * Generic CRUD Repository interface demonstrating Generics + Interface abstraction.
 *
 * @param <T>  Domain entity type
 * @param <ID> Primary key type
 */
public interface CrudRepository<T, ID> {
    T save(T entity) throws DatabaseException;
    Optional<T> findById(ID id) throws DatabaseException;
    List<T> findAll() throws DatabaseException;
    boolean update(T entity) throws DatabaseException;
    boolean deleteById(ID id) throws DatabaseException;
}

