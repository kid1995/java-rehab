package de.practice.item.service.adapter.http.api;

import de.practice.item.service.core.model.ItemDto;
import de.practice.item.service.core.service.ItemServiceService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;
import java.util.Optional;

import static org.mockito.BDDMockito.given;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

// Practice: @WebMvcTest — test slice: loads only web layer (Controller + Filter + Advice).
// No service/repo beans — use @MockitoBean for dependencies.
@WebMvcTest(ItemServiceController.class)
class ItemServiceControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private ItemServiceService service;

    @Test
    void getAll_returnsJsonList() throws Exception {
        given(service.getAllItems()).willReturn(List.of(new ItemDto(1L, "Item", "Desc")));

        mockMvc.perform(get("/api/items"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].name").value("Item"));
    }

    @Test
    void getOne_whenFound_returns200() throws Exception {
        given(service.getItem(1L)).willReturn(Optional.of(new ItemDto(1L, "Item", "Desc")));

        mockMvc.perform(get("/api/items/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1));
    }

    @Test
    void getOne_whenNotFound_returns404() throws Exception {
        given(service.getItem(99L)).willReturn(Optional.empty());

        mockMvc.perform(get("/api/items/99"))
                .andExpect(status().isNotFound());
    }

    @Test
    void create_validBody_returns201() throws Exception {
        var input = new ItemDto(null, "New", "New desc");
        var saved = new ItemDto(1L, "New", "New desc");
        given(service.createItem(input)).willReturn(saved);

        mockMvc.perform(post("/api/items")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(input)))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", "/api/items/1"));
    }

    // TODO Exercise: add test for POST with invalid body (missing name) — expect 400
}
