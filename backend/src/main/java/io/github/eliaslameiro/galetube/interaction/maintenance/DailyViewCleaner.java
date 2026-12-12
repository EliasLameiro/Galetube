package io.github.eliaslameiro.galetube.interaction.maintenance;

import io.github.eliaslameiro.galetube.interaction.domain.view.DailyViewRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import net.javacrumbs.shedlock.spring.annotation.SchedulerLock;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionTemplate;

@Slf4j
@Component
@RequiredArgsConstructor
public class DailyViewCleaner {

    static final int LOTE = 10_000;

    private final DailyViewRepository dailyViewRepository;
    private final TransactionTemplate transactionTemplate;

    @Scheduled(cron = "${galetube.views.cleanup.cron}")
    @SchedulerLock(name = "dailyViewCleaner", lockAtMostFor = "PT50M", lockAtLeastFor = "PT1M")
    public void clean() {
        int total = 0;
        int borradas;
        do {
            borradas = transactionTemplate.execute(estado -> dailyViewRepository.deleteBeforeToday(LOTE));
            total += borradas;
        } while (borradas == LOTE);

        if (total > 0) {
            log.info("Borradas {} visitas de días anteriores", total);
        }
    }
}