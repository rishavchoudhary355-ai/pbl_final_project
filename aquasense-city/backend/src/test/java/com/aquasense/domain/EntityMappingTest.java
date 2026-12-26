package com.aquasense.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.Table;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.config.BeanDefinition;
import org.springframework.context.annotation.ClassPathScanningCandidateComponentProvider;
import org.springframework.core.type.filter.AnnotationTypeFilter;

import java.lang.reflect.Field;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Offline guard (no MySQL needed): every table in V1__core_schema.sql has exactly one entity,
 * and each entity maps exactly the columns that table has. The database test (SchemaValidationIT)
 * then proves Hibernate accepts the types.
 */
class EntityMappingTest {

    @Test
    void everyTableHasAnEntityWithExactlyTheSameColumns() throws Exception {
        Map<String, Set<String>> sqlTables = SqlSchemaReader.tables();
        assertEquals(18, sqlTables.size(), "V1 should define 18 tables");

        ClassPathScanningCandidateComponentProvider scanner = new ClassPathScanningCandidateComponentProvider(false);
        scanner.addIncludeFilter(new AnnotationTypeFilter(Entity.class));
        Set<BeanDefinition> entities = scanner.findCandidateComponents("com.aquasense.domain");
        assertEquals(18, entities.size(), "one entity per table");

        Set<String> mappedTables = new HashSet<>();
        for (BeanDefinition def : entities) {
            Class<?> type = Class.forName(def.getBeanClassName());
            String table = type.getAnnotation(Table.class).name();
            mappedTables.add(table);
            assertTrue(sqlTables.containsKey(table), type.getSimpleName() + " maps unknown table " + table);
            assertEquals(sqlTables.get(table), columnsOf(type), "column mismatch for " + type.getSimpleName());
        }
        assertEquals(sqlTables.keySet(), mappedTables, "some table has no entity");
    }

    private static Set<String> columnsOf(Class<?> type) {
        Set<String> columns = new HashSet<>();
        for (Class<?> c = type; c != null && c != Object.class; c = c.getSuperclass()) {
            for (Field f : c.getDeclaredFields()) {
                Column column = f.getAnnotation(Column.class);
                if (column != null) columns.add(column.name());
                JoinColumn join = f.getAnnotation(JoinColumn.class);
                if (join != null) columns.add(join.name());
            }
        }
        return columns;
    }
}
