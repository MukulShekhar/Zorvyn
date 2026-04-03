package com.finance.finance_dashboard.service;

import com.finance.finance_dashboard.dto.DashboardSummary;
import com.finance.finance_dashboard.dto.PeriodTrend;
import com.finance.finance_dashboard.dto.RecordDto;
import com.finance.finance_dashboard.model.FinancialRecord;
import com.finance.finance_dashboard.model.RecordType;
import com.finance.finance_dashboard.repository.FinancialRecordRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.temporal.TemporalAdjusters;
import java.time.temporal.WeekFields;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class DashboardService {

    private final FinancialRecordRepository recordRepository;

    public DashboardSummary getSummary(int recentLimit, int monthlyPeriods, int weeklyPeriods) {
        List<FinancialRecord> records = recordRepository.findAll();

        BigDecimal totalIncome = records.stream()
                .filter(r -> r.getType() == RecordType.INCOME)
                .map(FinancialRecord::getAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        BigDecimal totalExpenses = records.stream()
                .filter(r -> r.getType() == RecordType.EXPENSE)
                .map(FinancialRecord::getAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        BigDecimal netBalance = totalIncome.subtract(totalExpenses);

        Map<String, BigDecimal> categoryTotals = records.stream()
                .collect(Collectors.groupingBy(
                        FinancialRecord::getCategory,
                        Collectors.reducing(BigDecimal.ZERO, FinancialRecord::getAmount, BigDecimal::add)
                ));

        List<RecordDto> recentActivity = recordRepository.findRecentRecords().stream()
                .limit(recentLimit)
                .map(this::mapToDto)
                .collect(Collectors.toList());

        LocalDate now = LocalDate.now();
        List<PeriodTrend> monthlyTrends = computeMonthlyTrends(records, now, monthlyPeriods);
        List<PeriodTrend> weeklyTrends = computeWeeklyTrends(records, now, weeklyPeriods);

        return DashboardSummary.builder()
                .recentLimit(recentLimit)
                .totalIncome(totalIncome)
                .totalExpenses(totalExpenses)
                .netBalance(netBalance)
                .categoryTotals(categoryTotals)
                .recentActivity(recentActivity)
                .monthlyTrends(monthlyTrends)
                .weeklyTrends(weeklyTrends)
                .build();
    }

    private List<PeriodTrend> computeMonthlyTrends(List<FinancialRecord> records, LocalDate now, int monthlyPeriods) {
        LocalDate fromMonth = now.minusMonths(monthlyPeriods - 1L).withDayOfMonth(1);

        Map<YearMonth, List<FinancialRecord>> byMonth = records.stream()
                .filter(r -> !r.getDate().isBefore(fromMonth) && !r.getDate().isAfter(now))
                .collect(Collectors.groupingBy(r -> YearMonth.from(r.getDate())));

        List<PeriodTrend> trends = new ArrayList<>();
        for (int i = monthlyPeriods - 1; i >= 0; i--) {
            YearMonth ym = YearMonth.from(now.minusMonths(i));
            List<FinancialRecord> monthRecords = byMonth.getOrDefault(ym, List.of());

            BigDecimal income = monthRecords.stream()
                    .filter(r -> r.getType() == RecordType.INCOME)
                    .map(FinancialRecord::getAmount)
                    .reduce(BigDecimal.ZERO, BigDecimal::add);

            BigDecimal expenses = monthRecords.stream()
                    .filter(r -> r.getType() == RecordType.EXPENSE)
                    .map(FinancialRecord::getAmount)
                    .reduce(BigDecimal.ZERO, BigDecimal::add);

            trends.add(PeriodTrend.builder()
                    .period(ym.toString())
                    .totalIncome(income)
                    .totalExpenses(expenses)
                    .netBalance(income.subtract(expenses))
                    .build());
        }

        return trends;
    }

    private List<PeriodTrend> computeWeeklyTrends(List<FinancialRecord> records, LocalDate now, int weeklyPeriods) {
        LocalDate weekStartNow = now.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
        LocalDate fromWeekStart = weekStartNow.minusWeeks(weeklyPeriods - 1L);

        Map<LocalDate, List<FinancialRecord>> byWeekStart = records.stream()
                .filter(r -> !r.getDate().isBefore(fromWeekStart) && !r.getDate().isAfter(now))
                .collect(Collectors.groupingBy(r -> r.getDate().with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))));

        WeekFields weekFields = WeekFields.ISO;

        List<PeriodTrend> trends = new ArrayList<>();
        for (int i = weeklyPeriods - 1; i >= 0; i--) {
            LocalDate weekStart = weekStartNow.minusWeeks(i);
            List<FinancialRecord> weekRecords = byWeekStart.getOrDefault(weekStart, List.of());

            BigDecimal income = weekRecords.stream()
                    .filter(r -> r.getType() == RecordType.INCOME)
                    .map(FinancialRecord::getAmount)
                    .reduce(BigDecimal.ZERO, BigDecimal::add);

            BigDecimal expenses = weekRecords.stream()
                    .filter(r -> r.getType() == RecordType.EXPENSE)
                    .map(FinancialRecord::getAmount)
                    .reduce(BigDecimal.ZERO, BigDecimal::add);

            int weekOfYear = Math.toIntExact(weekFields.weekOfWeekBasedYear().getFrom(weekStart));
            int weekYear = Math.toIntExact(weekFields.weekBasedYear().getFrom(weekStart));
            String period = weekYear + "-W" + String.format("%02d", weekOfYear);

            trends.add(PeriodTrend.builder()
                    .period(period)
                    .totalIncome(income)
                    .totalExpenses(expenses)
                    .netBalance(income.subtract(expenses))
                    .build());
        }

        return trends;
    }

    private RecordDto mapToDto(FinancialRecord record) {
        return RecordDto.builder()
                .id(record.getId())
                .amount(record.getAmount())
                .type(record.getType())
                .category(record.getCategory())
                .date(record.getDate())
                .notes(record.getNotes())
                .build();
    }
}
