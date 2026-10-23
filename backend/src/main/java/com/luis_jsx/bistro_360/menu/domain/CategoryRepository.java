package com.luis_jsx.bistro_360.menu.domain;

import java.util.List;
import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface CategoryRepository extends JpaRepository<Category, Long> {

	List<Category> findByActiveTrueOrderByDisplayOrderAscNameAscIdAsc();

	Page<Category> findAllByActive(boolean active, Pageable pageable);

	@Override
	Optional<Category> findById(Long id);

	@Query(value = """
			SELECT COUNT(*)
			FROM category c
			WHERE c.active = TRUE
				AND c.name COLLATE utf8mb4_0900_ai_ci = :name
			""", nativeQuery = true)
	long countActiveNameWithCollation(@Param("name") String name);

	@Query(value = """
			SELECT COUNT(*)
			FROM category c
			WHERE c.active = TRUE
				AND c.name COLLATE utf8mb4_0900_ai_ci = :name
				AND c.id <> :id
			""", nativeQuery = true)
	long countActiveNameWithCollationAndIdNot(@Param("name") String name, @Param("id") Long id);

	@Query(value = """
			SELECT COUNT(*)
			FROM category c
			WHERE c.active = TRUE
				AND c.slug COLLATE utf8mb4_0900_ai_ci = :slug
			""", nativeQuery = true)
	long countActiveSlugWithCollation(@Param("slug") String slug);

	@Query(value = """
			SELECT COUNT(*)
			FROM category c
			WHERE c.active = TRUE
				AND c.slug COLLATE utf8mb4_0900_ai_ci = :slug
				AND c.id <> :id
			""", nativeQuery = true)
	long countActiveSlugWithCollationAndIdNot(@Param("slug") String slug, @Param("id") Long id);

	default boolean existsActiveNameWithCollation(String name) {
		return countActiveNameWithCollation(name) > 0;
	}

	default boolean existsActiveNameWithCollationAndIdNot(String name, Long id) {
		return countActiveNameWithCollationAndIdNot(name, id) > 0;
	}

	default boolean existsActiveSlugWithCollation(String slug) {
		return countActiveSlugWithCollation(slug) > 0;
	}

	default boolean existsActiveSlugWithCollationAndIdNot(String slug, Long id) {
		return countActiveSlugWithCollationAndIdNot(slug, id) > 0;
	}
}
