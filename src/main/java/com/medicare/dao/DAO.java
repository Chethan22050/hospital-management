package com.medicare.dao;

import com.medicare.exception.DatabaseOperationException;
import java.util.List;
import java.util.Optional;

/**
 * Generic Data Access Object interface demonstrating Abstraction and Generics.
 */
public interface DAO<T, ID> {
    T save(T entity) throws DatabaseOperationException;
    Optional<T> findById(ID id) throws DatabaseOperationException;
    List<T> findAll() throws DatabaseOperationException;
    boolean update(T entity) throws DatabaseOperationException;
    boolean deleteById(ID id) throws DatabaseOperationException;
}
