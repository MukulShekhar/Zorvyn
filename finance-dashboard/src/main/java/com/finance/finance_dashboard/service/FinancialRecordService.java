package com.finance.finance_dashboard.service;

import com.finance.finance_dashboard.dto.RecordDto;
import com.finance.finance_dashboard.model.FinancialRecord;
import com.finance.finance_dashboard.model.User;
import com.finance.finance_dashboard.repository.FinancialRecordRepository;
import com.finance.finance_dashboard.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.stream.Collectors;

import java.time.LocalDate;

@Service
@RequiredArgsConstructor
public class FinancialRecordService {

    private final FinancialRecordRepository recordRepository;
    private final UserRepository userRepository;

    public List<RecordDto> getAllRecords(String category, String type, LocalDate startDate, LocalDate endDate) {
        return recordRepository.findAll().stream()
                .filter(r -> (category == null || r.getCategory().equalsIgnoreCase(category)))
                .filter(r -> (type == null || r.getType().name().equalsIgnoreCase(type)))
                .filter(r -> (startDate == null || !r.getDate().isBefore(startDate)))
                .filter(r -> (endDate == null || !r.getDate().isAfter(endDate)))
                .map(this::mapToDto)
                .collect(Collectors.toList());
    }

    public RecordDto getRecordById(Long id) {
        FinancialRecord record = recordRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Record not found"));
        return mapToDto(record);
    }

    public RecordDto createRecord(RecordDto recordDto) {
        String username = SecurityContextHolder.getContext().getAuthentication().getName();
        User user = userRepository.findByUsername(username)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "User not found"));

        FinancialRecord record = FinancialRecord.builder()
                .amount(recordDto.getAmount())
                .type(recordDto.getType())
                .category(recordDto.getCategory())
                .date(recordDto.getDate())
                .notes(recordDto.getNotes())
                .createdBy(user)
                .build();

        FinancialRecord savedRecord = recordRepository.save(record);
        return mapToDto(savedRecord);
    }

    public RecordDto updateRecord(Long id, RecordDto recordDto) {
        FinancialRecord record = recordRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Record not found"));

        record.setAmount(recordDto.getAmount());
        record.setType(recordDto.getType());
        record.setCategory(recordDto.getCategory());
        record.setDate(recordDto.getDate());
        record.setNotes(recordDto.getNotes());

        FinancialRecord savedRecord = recordRepository.save(record);
        return mapToDto(savedRecord);
    }

    public void deleteRecord(Long id) {
        if (!recordRepository.existsById(id)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Record not found");
        }
        recordRepository.deleteById(id);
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
