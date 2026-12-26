package com.aquasense.persistence;

import com.aquasense.domain.City;
import com.aquasense.domain.DataSourceInfo;
import com.aquasense.domain.Locality;
import com.aquasense.domain.User;
import com.aquasense.domain.enums.DataOrigin;

import java.math.BigDecimal;
import java.util.UUID;

/** Builders for test rows. Codes and emails are random so tests never clash with real or seeded data. */
final class TestData {

    private TestData() { }

    static String unique(String prefix) {
        return prefix + "-" + UUID.randomUUID().toString().substring(0, 8);
    }

    static DataSourceInfo demoSource() {
        DataSourceInfo s = new DataSourceInfo();
        s.setCode(unique("src"));
        s.setName("Test demo source");
        s.setDataOrigin(DataOrigin.SYNTHETIC_DEMO);
        return s;
    }

    static City city() {
        City c = new City();
        c.setCode(unique("city"));
        c.setName("Test City");
        c.setState("Karnataka");
        c.setCenterLatitude(new BigDecimal("12.971599"));
        c.setCenterLongitude(new BigDecimal("77.594566"));
        return c;
    }

    static Locality locality(City city, DataSourceInfo source) {
        Locality l = new Locality();
        l.setCity(city);
        l.setCode(unique("loc"));
        l.setName("Test Locality");
        l.setLatitude(new BigDecimal("12.969800"));
        l.setLongitude(new BigDecimal("77.749900"));
        l.setDataOrigin(DataOrigin.SYNTHETIC_DEMO);
        l.setDataSource(source);
        return l;
    }

    static User user(String email) {
        User u = new User();
        u.setEmail(email);
        // Not a real password hash: these tests only check storage rules.
        u.setPasswordHash("$2a$10$testtesttesttesttesttesttesttesttesttesttesttesttesttes");
        return u;
    }

    static String email() {
        return unique("user") + "@example.com";
    }
}
