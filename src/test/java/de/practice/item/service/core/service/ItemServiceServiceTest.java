package de.practice.item.service.core.service;

import de.practice.item.service.core.model.ItemDto;
import de.practice.item.service.core.port.ItemPort;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.spy;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;

// Practice: @ExtendWith(MockitoExtension) = pure unit test, no Spring context loaded (fast!)
@ExtendWith(MockitoExtension.class)
class ItemServiceServiceTest {

    @Mock
    private ItemPort itemPort;

    @InjectMocks
    private ItemServiceService service;

    @Test
    void getAllItems_returnsPortResults() {
        var item = new ItemDto(1L, "Test", "Description");
        given(itemPort.findAll()).willReturn(List.of(item));

        List<ItemDto> result = service.getAllItems();

        assertThat(result).hasSize(1).contains(item);
    }

    @Test
    void getItem_whenExists_returnsItem() {
        var item = new ItemDto(1L, "Test", "Description");
        given(itemPort.findById(1L)).willReturn(Optional.of(item));

        Optional<ItemDto> result = service.getItem(1L);

        assertThat(result).contains(item);
    }

    @Test
    void getItem_whenNotFound_returnsEmpty() {
        given(itemPort.findById(99L)).willReturn(Optional.empty());

        Optional<ItemDto> result = service.getItem(99L);

        assertThat(result).isEmpty();
    }

    // TODO Exercise: add test for createItem — verify port.save is called with
    // correct input
    @Test
    void createItem_saveItemCorrectly() {
        // given
        var testItem = new ItemDto(1L, "testItem", "this is test item");

        // when
        this.service.createItem(testItem);

        // expect
        verify(itemPort).save(testItem);
    }

    @Test
    void getItemByName_whenExists_returnsItem() {
        // given
        var testItem = new ItemDto(1L, "testItem", "this is test item");
        given(itemPort.findByName(testItem.name())).willReturn(List.of(testItem));

        // when
        ItemDto foundItem = this.service.findByName(testItem.name());

        // expect
        assertTrue(foundItem.equals(testItem));
    }
}
