package de.practice.item.service.core.model;

// Practice: Java 21+ records — immutable data carriers, equals/hashCode/toString for free
public record ItemDto(
        Long id,
        String name,
        String description
) {}
