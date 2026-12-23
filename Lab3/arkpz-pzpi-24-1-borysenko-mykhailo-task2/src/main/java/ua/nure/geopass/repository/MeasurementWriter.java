package ua.nure.geopass.repository;

import java.sql.Types;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;
import ua.nure.geopass.domain.Measurement;

/**
 * Writes measurements with {@code INSERT ... ON CONFLICT DO NOTHING}.
 * Compared with "check, then insert", this stays correct when two requests
 * with the same packet identifier arrive at the same moment.
 */
@Repository
public class MeasurementWriter {
    private static final String INSERT_SQL = """
            INSERT INTO measurement (id, packet_id, device_id, sample_id, mass_g,
                                     temperature_c, humidity_pct, measured_at, received_at)
            VALUES (:id, :packetId, :deviceId, :sampleId, :massG,
                    :temperatureC, :humidityPct, :measuredAt, :receivedAt)
            ON CONFLICT (device_id, packet_id) DO NOTHING
            """;

    private final JdbcClient jdbc;

    public MeasurementWriter(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    /**
     * Inserts the measurement unless a measurement with the same device and
     * packet identifier already exists.
     *
     * @return the number of inserted rows: 1 for a new packet, 0 for a duplicate
     */
    public int insertIfAbsent(Measurement m) {
        return jdbc.sql(INSERT_SQL)
                .param("id", m.getId())
                .param("packetId", m.getPacketId())
                .param("deviceId", m.getDevice().getId())
                .param("sampleId", m.getSample().getId())
                .param("massG", m.getMassG(), Types.NUMERIC)
                .param("temperatureC", m.getTemperatureC(), Types.NUMERIC)
                .param("humidityPct", m.getHumidityPct(), Types.NUMERIC)
                .param("measuredAt", utc(m.getMeasuredAt()), Types.TIMESTAMP_WITH_TIMEZONE)
                .param("receivedAt", utc(m.getReceivedAt()), Types.TIMESTAMP_WITH_TIMEZONE)
                .update();
    }

    private static OffsetDateTime utc(java.time.Instant instant) {
        return OffsetDateTime.ofInstant(instant, ZoneOffset.UTC);
    }
}
