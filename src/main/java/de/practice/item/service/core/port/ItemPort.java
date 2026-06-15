package de.practice.item.service.core.port;

import de.practice.item.service.core.model.ItemDto;

import java.util.List;
import java.util.Optional;

// Practice: Port interface — core does not depend on any adapter (no Spring annotations here)
public interface ItemPort {
    List<ItemDto> findAll();
    Optional<ItemDto> findById(Long id);
    ItemDto save(ItemDto item);
    List<ItemDto> findByName(String name);
}
