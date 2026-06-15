package de.practice.item.service.core.service;

import de.practice.item.service.core.model.ItemDto;
import de.practice.item.service.core.port.ItemPort;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;

// Practice: @Service marks a Spring-managed bean — constructor injection (preferred over @Autowired field)
@Service
public class ItemServiceService {

    private final ItemPort itemPort;

    public ItemServiceService(ItemPort itemPort) {
        this.itemPort = itemPort;
    }

    public List<ItemDto> getAllItems() {
        // TODO Exercise 1: use Stream to filter/map results
        return itemPort.findAll();
    }

    public Optional<ItemDto> getItem(Long id) {
        // TODO Exercise 2: use Optional.map / orElseThrow
        return itemPort.findById(id);
    }

    public ItemDto createItem(ItemDto item) {
        return itemPort.save(item);
    }

    public ItemDto findByName(String name) {
        return itemPort.findByName(name).stream().findFirst().orElseThrow(() -> new RuntimeException("Item not found"));
    }
}
