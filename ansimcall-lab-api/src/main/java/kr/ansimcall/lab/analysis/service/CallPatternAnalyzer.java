package kr.ansimcall.lab.analysis.service;

import org.springframework.stereotype.Component;

import java.time.DayOfWeek;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.List;

@Component
public class CallPatternAnalyzer {

    private final ZoneId kstZoneId;

    public CallPatternAnalyzer(ZoneId kstZoneId) {
        this.kstZoneId = kstZoneId;
    }

    public PatternSignal analyze(List<Instant> calledAtInstantsUtc, Instant lookupCalledAtUtc) {
        List<ZonedDateTime> times = calledAtInstantsUtc == null ? List.of() :
                calledAtInstantsUtc.stream()
                        .filter(t -> t != null)
                        .map(t -> t.atZone(kstZoneId))
                        .toList();

        int total = times.size();
        int businessHours = 0;
        int offHours = 0;
        int lateNight = 0;
        int weekend = 0;

        for (ZonedDateTime time : times) {
            boolean isWeekend = isWeekend(time.getDayOfWeek());
            boolean isBusiness = isBusinessHours(time);
            boolean isLateNight = isLateNight(time);

            if (isWeekend) weekend++;
            if (isBusiness && !isWeekend) businessHours++;
            if (!isBusiness || isWeekend) offHours++;
            if (isLateNight) lateNight++;
        }

        double businessRatio = total == 0 ? 0.0 : (double) businessHours / total;
        double offHoursRatio = total == 0 ? 0.0 : (double) offHours / total;
        double lateNightRatio = total == 0 ? 0.0 : (double) lateNight / total;
        double weekendRatio = total == 0 ? 0.0 : (double) weekend / total;

        Boolean lookupInBusinessHours = null;
        Boolean lookupInOffHours = null;
        Boolean lookupInLateNight = null;
        if (lookupCalledAtUtc != null) {
            ZonedDateTime lookup = lookupCalledAtUtc.atZone(kstZoneId);
            boolean weekendLookup = isWeekend(lookup.getDayOfWeek());
            boolean business = isBusinessHours(lookup) && !weekendLookup;
            lookupInBusinessHours = business;
            lookupInOffHours = !business;
            lookupInLateNight = isLateNight(lookup);
        }

        return new PatternSignal(total, businessHours, offHours, lateNight, weekend,
                businessRatio, offHoursRatio, lateNightRatio, weekendRatio,
                lookupInBusinessHours, lookupInOffHours, lookupInLateNight);
    }

    public ZonedDateTime toKst(Instant instant) {
        return instant == null ? null : instant.atZone(kstZoneId);
    }

    private boolean isBusinessHours(ZonedDateTime time) {
        int hour = time.getHour();
        return hour >= 9 && hour < 18;
    }

    private boolean isLateNight(ZonedDateTime time) {
        int hour = time.getHour();
        return hour >= 21 || hour < 8;
    }

    private boolean isWeekend(DayOfWeek dayOfWeek) {
        return dayOfWeek == DayOfWeek.SATURDAY || dayOfWeek == DayOfWeek.SUNDAY;
    }

    public record PatternSignal(
            int sampleCount,
            int businessHoursCount,
            int offHoursCount,
            int lateNightCount,
            int weekendCount,
            double businessHoursRatio,
            double offHoursRatio,
            double lateNightRatio,
            double weekendRatio,
            Boolean lookupInBusinessHours,
            Boolean lookupInOffHours,
            Boolean lookupInLateNight
    ) {
        public boolean hasEnoughSamples() {
            return sampleCount >= 3;
        }
    }
}
