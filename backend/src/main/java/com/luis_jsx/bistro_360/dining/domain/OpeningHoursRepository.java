package com.luis_jsx.bistro_360.dining.domain;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

public interface OpeningHoursRepository extends JpaRepository<OpeningHours, Long> {

	List<OpeningHours> findByActiveTrueOrderByDayOfWeekAscOpensAtAsc();

	List<OpeningHours> findByActiveTrueAndDayOfWeekOrderByOpensAtAsc(Integer dayOfWeek);

	List<OpeningHours> findAllByOrderByDayOfWeekAscOpensAtAsc();

	boolean existsByDayOfWeekAndOpensAtAndActiveTrue(Integer dayOfWeek, java.time.LocalTime opensAt);
}
