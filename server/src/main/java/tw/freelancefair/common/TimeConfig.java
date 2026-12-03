package tw.freelancefair.common;

import java.time.Clock;
import java.time.ZoneId;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** 平台的「今天」一律以台灣時間計算（Render 主機是 UTC） */
@Configuration
public class TimeConfig {

    public static final ZoneId TAIPEI = ZoneId.of("Asia/Taipei");

    @Bean
    public Clock clock() {
        return Clock.system(TAIPEI);
    }
}
