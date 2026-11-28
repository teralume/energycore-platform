package com.teralume.energycore.devicecontrol.infrastructure.persistence.jpa;

import lombok.RequiredArgsConstructor;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

@Component
@Profile("dev")
@RequiredArgsConstructor
public class DeviceControlSchemaRepairService implements ApplicationRunner {

    private final JdbcTemplate jdbcTemplate;

    @Override
    public void run(ApplicationArguments args) {
        // One statement keeps the old constraints if PostgreSQL rejects the replacement.
        jdbcTemplate.execute("""
                DO $repair$
                DECLARE
                    existing_name name;
                BEGIN
                    IF to_regclass('public.devices') IS NULL THEN
                        RETURN;
                    END IF;
                    FOR existing_name IN
                        SELECT con.conname
                        FROM pg_constraint con
                        JOIN pg_attribute col ON col.attrelid = con.conrelid
                        WHERE con.conrelid = 'public.devices'::regclass
                          AND con.contype = 'c'
                          AND col.attname = 'status'
                          AND col.attnum = ANY(con.conkey)
                    LOOP
                        EXECUTE format('ALTER TABLE public.devices DROP CONSTRAINT %I', existing_name);
                    END LOOP;
                    ALTER TABLE public.devices ADD CONSTRAINT devices_status_check
                        CHECK (status IN ('ON', 'OFF', 'MAINTENANCE', 'REMOVED'));
                END
                $repair$
                """);
    }
}
