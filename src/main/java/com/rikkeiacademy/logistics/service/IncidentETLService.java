package com.rikkeiacademy.logistics.service;

import com.rikkeiacademy.logistics.dto.IncidentExtraction;
import com.rikkeiacademy.logistics.entity.IncidentReport;
import com.rikkeiacademy.logistics.entity.Urgency;
import com.rikkeiacademy.logistics.exception.ValidationException;
import com.rikkeiacademy.logistics.repository.IncidentRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.chat.prompt.Prompt;
import org.springframework.ai.converter.BeanOutputConverter;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Service
public class IncidentETLService {
    
    private static final Logger log = LoggerFactory.getLogger(IncidentETLService.class);

    private final ChatModel chatModel;
    private final IncidentRepository repository;
    
    public IncidentETLService(ChatModel chatModel, IncidentRepository repository) {
        this.chatModel = chatModel;
        this.repository = repository;
    }
    
    // VN License Plate Regex: 2 digits, 1 letter, dash, 4 to 5 digits (e.g., 29A-12345, 51H-1234)
    private static final Pattern LICENSE_PLATE_PATTERN = Pattern.compile("^[0-9]{2}[A-Z]-[0-9]{4,5}$");

    @Transactional
    public IncidentReport processReport(String rawMessage) {
        log.info("Starting ETL process for raw message: {}", rawMessage);
        try {
            BeanOutputConverter<IncidentExtraction> converter = new BeanOutputConverter<>(IncidentExtraction.class);
            String formatInstructions = converter.getFormat();
            Prompt prompt = new Prompt("Phân tích tin nhắn sự cố sau: " + rawMessage + "\n" + formatInstructions);
            
            // 1. Fetch AI response
            String response = chatModel.call(prompt).getResult().getOutput().getContent();
            log.debug("Raw AI Response: {}", response);
            
            // 2. Clean up response (remove markdown blocks like ```json ... ```)
            String cleanedResponse = cleanAiResponse(response);
            log.debug("Cleaned JSON Response: {}", cleanedResponse);
            
            // 3. Parse JSON to DTO
            IncidentExtraction dto = converter.convert(cleanedResponse);
            log.info("Successfully parsed AI response to DTO");
            
            // 4. Defensive Validation
            validateDto(dto);
            log.info("DTO passed defensive validation");
            
            // 5. Map DTO to Entity
            IncidentReport entity = new IncidentReport();
            entity.setOrderCode(dto.orderCode());
            entity.setLicensePlate(dto.licensePlate());
            entity.setIncidentType(dto.incidentType());
            entity.setUrgency(Urgency.valueOf(dto.urgency().toUpperCase()));
            
            // 6. Save to DB
            IncidentReport savedEntity = repository.save(entity);
            log.info("Successfully saved IncidentReport with ID: {}", savedEntity.getId());
            return savedEntity;
            
        } catch (Exception e) {
            log.error("ETL process failed for message: '{}'. Reason: {}", rawMessage, e.getMessage(), e);
            throw e; // rethrow to trigger transaction rollback
        }
    }

    private String cleanAiResponse(String response) {
        if (!StringUtils.hasText(response)) {
            return response;
        }
        // Remove markdown formatting if present
        // Matches ```json (any content) ``` or just ``` (any content) ```
        Pattern pattern = Pattern.compile("```(?:json)?\\s*([\\s\\S]*?)\\s*```", Pattern.CASE_INSENSITIVE);
        Matcher matcher = pattern.matcher(response);
        if (matcher.find()) {
            return matcher.group(1).trim();
        }
        return response.trim();
    }

    private void validateDto(IncidentExtraction dto) {
        if (dto == null) {
            throw new ValidationException("Parsed DTO is null");
        }
        
        // Validate Order Code
        if (!StringUtils.hasText(dto.orderCode())) {
            throw new ValidationException("Order code cannot be null or empty");
        }
        
        // Validate License Plate
        if (!StringUtils.hasText(dto.licensePlate())) {
            throw new ValidationException("License plate cannot be null or empty");
        }
        if (!LICENSE_PLATE_PATTERN.matcher(dto.licensePlate()).matches()) {
            throw new ValidationException("Invalid license plate format. Expected format (e.g., 29A-12345)");
        }
        
        // Validate Urgency Enum
        if (!StringUtils.hasText(dto.urgency())) {
            throw new ValidationException("Urgency cannot be null or empty");
        }
        try {
            Urgency.valueOf(dto.urgency().toUpperCase());
        } catch (IllegalArgumentException e) {
            throw new ValidationException("Invalid urgency value: " + dto.urgency() + ". Allowed values are LOW, MEDIUM, HIGH, CRITICAL");
        }
    }
}
