package com.luis_jsx.bistro_360.menu.domain;

import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface DishRepository extends JpaRepository<Dish, Long> {

	static final String PUBLIC_VISIBILITY = """
			d.available = true
			and d.deletedAt is null
			and d.category.active = true
			""";

	@Query(value = """
			select d from Dish d join d.category c
			where d.available = true
				and d.deletedAt is null
				and c.active = true
				and (:categoryId is null or c.id = :categoryId)
				and (:q is null or lower(d.name) like :q escape '\\')
			""", countQuery = """
			select count(d) from Dish d join d.category c
			where d.available = true
				and d.deletedAt is null
				and c.active = true
				and (:categoryId is null or c.id = :categoryId)
				and (:q is null or lower(d.name) like :q escape '\\')
			""")
	Page<Dish> searchPublic(@Param("categoryId") Long categoryId, @Param("q") String q, Pageable pageable);

	@Query("""
			select d from Dish d join d.category c
			where d.id = :id
				and d.available = true
				and d.deletedAt is null
				and c.active = true
			""")
	@EntityGraph(attributePaths = "category")
	Optional<Dish> findPublicById(@Param("id") Long id);

	@Query(value = """
			select d from Dish d join d.category c
			where (:includeDeleted = true or d.deletedAt is null)
				and (:categoryId is null or c.id = :categoryId)
				and (:q is null or lower(d.name) like :q escape '\\')
				and (:available is null or d.available = :available)
			""", countQuery = """
			select count(d) from Dish d join d.category c
			where (:includeDeleted = true or d.deletedAt is null)
				and (:categoryId is null or c.id = :categoryId)
				and (:q is null or lower(d.name) like :q escape '\\')
				and (:available is null or d.available = :available)
			""")
	Page<Dish> searchAdmin(@Param("categoryId") Long categoryId, @Param("q") String q,
			@Param("available") Boolean available, @Param("includeDeleted") Boolean includeDeleted,
			Pageable pageable);

	@Override
	@EntityGraph(attributePaths = "category")
	Optional<Dish> findById(Long id);
}
