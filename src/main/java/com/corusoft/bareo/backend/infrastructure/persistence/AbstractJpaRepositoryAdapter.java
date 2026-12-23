/*
 * Copyright (c) 2026 Bareo. All rights reserved.
 *
 * This software is the proprietary and confidential property of the author.
 * Unauthorized copying, distribution, or use is strictly prohibited.
 */
package com.corusoft.bareo.backend.infrastructure.persistence;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import static java.util.Objects.isNull;

public abstract class AbstractJpaRepositoryAdapter<DOMAIN, ENTITY, ID, REPOSITORY extends JpaRepository<ENTITY, ID>> {

    protected final REPOSITORY jpaRepository;
    protected final DatabaseEntityMapper<DOMAIN, ENTITY> databaseEntityMapper;

    public AbstractJpaRepositoryAdapter(
        REPOSITORY jpaRepository,
        DatabaseEntityMapper<DOMAIN, ENTITY> databaseEntityMapper
    ) {
        this.jpaRepository = jpaRepository;
        this.databaseEntityMapper = databaseEntityMapper;
    }

    public DOMAIN save(DOMAIN entity) {
        ENTITY entityToSave = databaseEntityMapper.mapToDatabase(entity);
        entityToSave = jpaRepository.save(entityToSave);

        return databaseEntityMapper.mapToDomain(entityToSave);
    }

    public void delete(ID id) {
        jpaRepository.deleteById(id);
    }

    protected Optional<DOMAIN> findByPrimitiveId(ID id) {
        if (isNull(id)) {
            return Optional.empty();
        }

        return jpaRepository.findById(id).map(databaseEntityMapper::mapToDomain);
    }
}
