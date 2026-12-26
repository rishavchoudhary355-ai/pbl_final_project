package com.aquasense.reference;

import com.aquasense.domain.DataSourceInfo;
import com.aquasense.domain.Locality;
import com.aquasense.repository.CityRepository;
import com.aquasense.repository.LocalityRepository;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;

/** GET /api/localities (signed-in users): the Bengaluru reference rows, each labelled with its data origin. */
@RestController
public class LocalityController {

    private final CityRepository cities;
    private final LocalityRepository localities;

    public LocalityController(CityRepository cities, LocalityRepository localities) {
        this.cities = cities;
        this.localities = localities;
    }

    @GetMapping("/api/localities")
    @Transactional(readOnly = true)   // the data source is loaded lazily
    public List<LocalityResponse> list() {
        return cities.findByCode("bengaluru")
                .map(city -> localities.findByCityIdOrderByNameAsc(city.getId()).stream()
                        .map(LocalityController::toResponse)
                        .toList())
                .orElse(List.of());
    }

    private static LocalityResponse toResponse(Locality l) {
        DataSourceInfo source = l.getDataSource();
        return new LocalityResponse(l.getId(), l.getCode(), l.getName(), l.getCityCorporation(),
                l.getLatitude(), l.getLongitude(), l.getPopulationEstimate(), l.getDataOrigin(),
                source == null ? null : source.getName(),
                source == null || source.getRetrievedAt() == null
                        ? null : LocalDate.ofInstant(source.getRetrievedAt(), ZoneOffset.UTC));
    }
}
