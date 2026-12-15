package kr.ansimcall.lab.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Clock;
import java.time.ZoneId;

@Configuration
public class TimeZoneConfig {

    @Bean
    public ZoneId kstZoneId(@Value("${ansimcall.timezone:Asia/Seoul}") String timezone) {
        return ZoneId.of(timezone);
    }

    @Bean
    public Clock utcClock() {
        return Clock.systemUTC();
    }
}
