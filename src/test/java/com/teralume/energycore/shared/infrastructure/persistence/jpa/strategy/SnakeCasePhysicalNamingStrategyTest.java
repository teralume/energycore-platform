package com.teralume.energycore.shared.infrastructure.persistence.jpa.strategy;

import org.hibernate.boot.model.naming.Identifier;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SnakeCasePhysicalNamingStrategyTest {
    @ParameterizedTest
    @CsvSource({"HTTPDeviceID,http_device_id", "meter2Value,meter2_value", "ABC,abc", "room-ID,room_id"})
    void preservesPhysicalNamesAndQuoting(String logical, String expected) {
        var strategy = new SnakeCasePhysicalNamingStrategy();
        var physical = strategy.toPhysicalColumnName(Identifier.toIdentifier(logical, true), null);
        assertEquals(expected, physical.getText());
        assertTrue(physical.isQuoted());
    }
}
