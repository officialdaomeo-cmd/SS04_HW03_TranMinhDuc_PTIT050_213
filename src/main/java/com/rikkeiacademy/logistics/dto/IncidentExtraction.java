package com.rikkeiacademy.logistics.dto;

public record IncidentExtraction(
        String orderCode,
        String licensePlate,
        String incidentType,
        String urgency
) {}
