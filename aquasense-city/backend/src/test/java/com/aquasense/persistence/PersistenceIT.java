package com.aquasense.persistence;

import com.aquasense.domain.Alert;
import com.aquasense.domain.City;
import com.aquasense.domain.CitizenReport;
import com.aquasense.domain.DataSourceInfo;
import com.aquasense.domain.Locality;
import com.aquasense.domain.MlModel;
import com.aquasense.domain.MlPrediction;
import com.aquasense.domain.ReportStatusHistory;
import com.aquasense.domain.User;
import com.aquasense.domain.UserProfile;
import com.aquasense.domain.WaterPoint;
import com.aquasense.domain.WaterRecord;
import com.aquasense.domain.enums.AlertCategory;
import com.aquasense.domain.enums.AlertKind;
import com.aquasense.domain.enums.AlertStatus;
import com.aquasense.domain.enums.DataOrigin;
import com.aquasense.domain.enums.MlModelType;
import com.aquasense.domain.enums.ReportCategory;
import com.aquasense.domain.enums.ReportSource;
import com.aquasense.domain.enums.ReportStatus;
import com.aquasense.domain.enums.Role;
import com.aquasense.domain.enums.Severity;
import com.aquasense.domain.enums.WaterPointStatus;
import com.aquasense.domain.enums.WaterPointType;
import com.aquasense.repository.AlertRepository;
import com.aquasense.repository.CityRepository;
import com.aquasense.repository.CitizenReportRepository;
import com.aquasense.repository.DataSourceInfoRepository;
import com.aquasense.repository.LocalityRepository;
import com.aquasense.repository.MlModelRepository;
import com.aquasense.repository.MlPredictionRepository;
import com.aquasense.repository.ReportStatusHistoryRepository;
import com.aquasense.repository.UserProfileRepository;
import com.aquasense.repository.UserRepository;
import com.aquasense.repository.WaterPointRepository;
import com.aquasense.repository.WaterRecordRepository;
import jakarta.persistence.EntityManager;
import jakarta.validation.ConstraintViolationException;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.dao.DataAccessException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Needs MySQL running (database "aquasense_test"). Every test runs in a transaction that is rolled
 * back afterwards, so no test data is left behind.
 */
@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@ActiveProfiles("test")
class PersistenceIT {

    @Autowired EntityManager em;
    @Autowired JdbcTemplate jdbc;
    @Autowired DataSourceInfoRepository sources;
    @Autowired CityRepository cities;
    @Autowired LocalityRepository localities;
    @Autowired WaterRecordRepository waterRecords;
    @Autowired WaterPointRepository waterPoints;
    @Autowired UserRepository users;
    @Autowired UserProfileRepository profiles;
    @Autowired CitizenReportRepository reports;
    @Autowired ReportStatusHistoryRepository reportHistory;
    @Autowired AlertRepository alerts;
    @Autowired MlModelRepository models;
    @Autowired MlPredictionRepository predictions;

    private void flushAndClear() {
        em.flush();
        em.clear();
    }

    private Locality newLocality() {
        DataSourceInfo src = sources.save(TestData.demoSource());
        City city = cities.save(TestData.city());
        return localities.save(TestData.locality(city, src));
    }

    @Test
    void waterRecordChainIsStoredAndReadBack() {
        DataSourceInfo src = sources.save(TestData.demoSource());
        City city = cities.save(TestData.city());
        Locality loc = localities.save(TestData.locality(city, src));

        WaterRecord r = new WaterRecord();
        r.setLocality(loc);
        r.setRecordDate(LocalDate.of(2026, 11, 28));
        r.setDemandMl(new BigDecimal("25.500"));
        r.setSupplyMl(new BigDecimal("21.250"));
        r.setDataOrigin(DataOrigin.SYNTHETIC_DEMO);
        r.setDataSource(src);
        waterRecords.save(r);
        flushAndClear();

        List<WaterRecord> found = waterRecords.findByLocalityIdAndRecordDateBetweenOrderByRecordDateAsc(
                loc.getId(), LocalDate.of(2026, 11, 1), LocalDate.of(2026, 11, 30));

        assertEquals(1, found.size());
        WaterRecord got = found.get(0);
        assertEquals(0, new BigDecimal("25.500").compareTo(got.getDemandMl()));
        assertEquals(DataOrigin.SYNTHETIC_DEMO, got.getDataOrigin());
        assertNotNull(got.getCreatedAt());
        assertEquals(loc.getCode(), got.getLocality().getCode());
    }

    @Test
    void userProfileSharesThePrimaryKeyOfItsUser() {
        User u = users.save(TestData.user(TestData.email()));
        assertEquals(Role.CITIZEN, u.getRole());
        assertTrue(u.isEnabled());

        UserProfile p = new UserProfile();
        p.setUserId(u.getId());
        p.setDisplayName("Asha");
        em.persist(p);
        flushAndClear();

        UserProfile loaded = profiles.findById(u.getId()).orElseThrow();
        assertEquals("Asha", loaded.getDisplayName());
        assertEquals(u.getId(), loaded.getUser().getId());
        assertEquals(Severity.MODERATE, loaded.getAlertMinSeverity());
        assertFalse(loaded.isAlertEmailEnabled());
    }

    @Test
    void emailMustBeUniqueIgnoringCase() {
        String email = TestData.email();
        users.saveAndFlush(TestData.user(email));

        assertTrue(users.findByEmailIgnoreCase(email.toUpperCase()).isPresent());
        assertTrue(users.existsByEmailIgnoreCase(email.toUpperCase()));
        assertThrows(DataIntegrityViolationException.class,
                () -> users.saveAndFlush(TestData.user(email.toUpperCase())));
    }

    @Test
    void ownershipQueriesNeverReturnAnotherUsersReport() {
        User a = users.save(TestData.user(TestData.email()));
        User b = users.save(TestData.user(TestData.email()));
        CitizenReport report = new CitizenReport();
        report.setUser(a);
        report.setCategory(ReportCategory.FLOOD);
        report.setDescription("Water over the road near the bus stop");
        reports.save(report);
        flushAndClear();

        String publicId = report.getPublicId();
        assertEquals(36, publicId.length());
        assertTrue(reports.findByPublicIdAndUserId(publicId, a.getId()).isPresent());
        assertTrue(reports.findByPublicIdAndUserId(publicId, b.getId()).isEmpty());
        assertEquals(1, reports.findByUserIdOrderByCreatedAtDesc(a.getId()).size());
        assertEquals(0, reports.findByUserIdOrderByCreatedAtDesc(b.getId()).size());

        CitizenReport loaded = reports.findByPublicId(publicId).orElseThrow();
        assertEquals(ReportStatus.SUBMITTED, loaded.getStatus());
        assertEquals(Severity.MODERATE, loaded.getSeverity());
        assertEquals(ReportSource.WEB, loaded.getSource());
        assertEquals(DataOrigin.CITIZEN_SUBMITTED, loaded.getDataOrigin());
    }

    @Test
    void beanValidationRejectsNegativeDemand() {
        DataSourceInfo src = sources.save(TestData.demoSource());
        Locality loc = localities.save(TestData.locality(cities.save(TestData.city()), src));
        WaterRecord r = new WaterRecord();
        r.setLocality(loc);
        r.setRecordDate(LocalDate.of(2026, 11, 28));
        r.setDemandMl(new BigDecimal("-1"));
        r.setDataOrigin(DataOrigin.SYNTHETIC_DEMO);
        r.setDataSource(src);

        Exception ex = assertThrows(Exception.class, () -> waterRecords.saveAndFlush(r));
        assertTrue(hasCause(ex, ConstraintViolationException.class), "expected a validation error but got " + ex);
    }

    @Test
    void databaseCheckConstraintRejectsImpossibleCoordinates() {
        // Raw SQL skips Java validation, so this proves the database itself says no (needs MySQL 8.0.16+).
        assertThrows(DataAccessException.class, () -> jdbc.update(
                "INSERT INTO citizen_reports (public_id, category, description, latitude, longitude) "
                        + "VALUES (?, 'FLOOD', 'x', 200, 77)", UUID.randomUUID().toString()));
    }

    @Test
    void deletingAUserCascadesTheProfileAndKeepsReportsWithoutOwner() {
        User u = users.save(TestData.user(TestData.email()));
        UserProfile p = new UserProfile();
        p.setUserId(u.getId());
        p.setDisplayName("Temp");
        em.persist(p);
        CitizenReport report = new CitizenReport();
        report.setUser(u);
        report.setCategory(ReportCategory.WATER_SHORTAGE);
        report.setDescription("No supply since morning");
        reports.save(report);
        flushAndClear();

        users.deleteById(u.getId());
        flushAndClear();

        assertTrue(profiles.findById(u.getId()).isEmpty());                    // ON DELETE CASCADE
        assertNull(reports.findById(report.getId()).orElseThrow().getUser()); // ON DELETE SET NULL
    }

    @Test
    void waterPointsCanBeSearchedByNameIgnoringCase() {
        Locality loc = newLocality();
        String token = TestData.unique("Kiosk");
        WaterPoint wp = new WaterPoint();
        wp.setLocality(loc);
        wp.setName(token + " Main Road");
        wp.setPointType(WaterPointType.DRINKING_KIOSK);
        wp.setLatitude(new BigDecimal("12.970000"));
        wp.setLongitude(new BigDecimal("77.750000"));
        wp.setDataOrigin(DataOrigin.SYNTHETIC_DEMO);
        wp.setDataSource(loc.getDataSource());
        waterPoints.save(wp);
        flushAndClear();

        List<WaterPoint> found = waterPoints.findByNameContainingIgnoreCase(token.toLowerCase());
        assertEquals(1, found.size());
        assertEquals(WaterPointStatus.UNKNOWN, found.get(0).getStatus());
        assertFalse(found.get(0).isVerified());
    }

    @Test
    void reportStatusHistoryIsReturnedOldestFirst() {
        User u = users.save(TestData.user(TestData.email()));
        CitizenReport report = new CitizenReport();
        report.setUser(u);
        report.setCategory(ReportCategory.DRAINAGE_PROBLEM);
        report.setDescription("Blocked drain");
        reports.save(report);

        Instant t1 = Instant.parse("2026-11-28T08:00:00Z");
        Instant t2 = Instant.parse("2026-11-28T09:00:00Z");
        // saved newest-first on purpose
        reportHistory.save(history(report, ReportStatus.SUBMITTED, ReportStatus.UNDER_REVIEW, t2));
        reportHistory.save(history(report, null, ReportStatus.SUBMITTED, t1));
        flushAndClear();

        List<ReportStatusHistory> rows = reportHistory.findByReportIdOrderByChangedAtAsc(report.getId());
        assertEquals(2, rows.size());
        assertEquals(ReportStatus.SUBMITTED, rows.get(0).getNewStatus());
        assertEquals(ReportStatus.UNDER_REVIEW, rows.get(1).getNewStatus());
    }

    @Test
    void alertGetsDefaultsAndCanBeFilteredByStatus() {
        Alert alert = new Alert();
        alert.setCategory(AlertCategory.HEAVY_RAINFALL);
        alert.setAlertKind(AlertKind.DEMO);
        alert.setTitle("Demo alert");
        alert.setDescription("Demonstration record, not an official warning");
        alert.setSeverity(Severity.HIGH);
        alert.setSourceLabel("Demo data");
        alerts.save(alert);
        flushAndClear();

        Alert loaded = alerts.findByPublicId(alert.getPublicId()).orElseThrow();
        assertEquals(AlertStatus.ACTIVE, loaded.getStatus());
        assertNotNull(loaded.getStartsAt());
        assertTrue(alerts.findByStatusAndSeverity(AlertStatus.ACTIVE, Severity.HIGH)
                .stream().anyMatch(a -> a.getPublicId().equals(alert.getPublicId())));
    }

    @Test
    void activeModelLookupReturnsTheNewestActiveModelOfThatType() {
        MlModel m = new MlModel();
        m.setModelType(MlModelType.WATER_DEMAND);
        m.setModelName("TestRegressor");
        m.setVersion(TestData.unique("v"));
        m.setTrainedAt(Instant.now().plus(Duration.ofDays(365)));   // newer than any real model
        m.setTrainingDataOrigin(DataOrigin.SYNTHETIC_DEMO);
        m.setActive(true);
        models.save(m);

        MlPrediction p = new MlPrediction();
        p.setPredictionType(MlModelType.WATER_DEMAND);
        p.setModel(m);
        p.setPredictedValue(new BigDecimal("27.3100"));
        predictions.save(p);
        flushAndClear();

        MlModel active = models.findFirstByModelTypeAndActiveTrueOrderByTrainedAtDesc(MlModelType.WATER_DEMAND)
                .orElseThrow();
        assertEquals(m.getVersion(), active.getVersion());
        assertEquals(DataOrigin.SYNTHETIC_DEMO, active.getTrainingDataOrigin());
        assertTrue(predictions.findTop20ByPredictionTypeOrderByCreatedAtDesc(MlModelType.WATER_DEMAND)
                .stream().anyMatch(x -> x.getId().equals(p.getId())));
    }

    // ---------------- helpers ----------------

    private ReportStatusHistory history(CitizenReport report, ReportStatus from, ReportStatus to, Instant at) {
        ReportStatusHistory h = new ReportStatusHistory();
        h.setReport(report);
        h.setOldStatus(from);
        h.setNewStatus(to);
        h.setChangedAt(at);
        return h;
    }

    private static boolean hasCause(Throwable t, Class<? extends Throwable> type) {
        for (Throwable c = t; c != null; c = c.getCause()) {
            if (type.isInstance(c)) return true;
        }
        return false;
    }
}
