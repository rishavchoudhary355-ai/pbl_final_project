package com.aquasense.reference;

import com.aquasense.domain.enums.DataOrigin;

import java.math.BigDecimal;
import java.time.LocalDate;

/** sourceName and sourceDate say where a row came from; dataOrigin says whether it is sample data. */
public record LocalityResponse(Long id, String code, String name, String cityCorporation,
                               BigDecimal latitude, BigDecimal longitude,
                               Integer populationEstimate, DataOrigin dataOrigin,
                               String sourceName, LocalDate sourceDate) {
}
