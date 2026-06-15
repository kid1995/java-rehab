package de.practice.item.service.adapter.http.api;

import de.practice.item.service.core.model.ItemDto;
import de.practice.item.service.core.port.ItemPort;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicLong;

// Practice: @Component — generic Spring bean (not @Service/@Repository, just a component)
// This in-memory adapter lets you practice without a real database
@Component
public class InMemoryItemAdapter implements ItemPort {

    private final List<ItemDto> store = new ArrayList<>();
    private final AtomicLong idSequence = new AtomicLong(1);

    @Override
    public List<ItemDto> findAll() {
        return List.copyOf(store);
    }

    @Override
    public Optional<ItemDto> findById(Long id) {
        return store.stream().filter(item -> item.id().equals(id)).findFirst();
    }

    @Override
    public ItemDto save(ItemDto item) {
        ItemDto saved = new ItemDto(idSequence.getAndIncrement(), item.name(), item.description());
        store.add(saved);
        return saved;
    }

    @Override
    public List<ItemDto> findByName(String name) {
        return store.stream().filter( item -> item.name().equals(name)).toList();
    }
    
}
