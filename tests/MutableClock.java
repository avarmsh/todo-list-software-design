import java.time.*;

public class MutableClock extends Clock {
    private Instant now = Instant.parse("2027-01-01T08:00:00Z");

    public void setDate(String date) { now = Instant.parse(date + "T08:00:00Z"); }

    @Override public ZoneId getZone() { return ZoneOffset.UTC; }
    @Override public Clock withZone(ZoneId zone) { return this; }
    @Override public Instant instant() { return now; }
}
