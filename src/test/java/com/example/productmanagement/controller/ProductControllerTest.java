package com.example.productmanagement.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.math.BigDecimal;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import com.example.productmanagement.dto.ProductDTO;
import com.example.productmanagement.exception.ResourceNotFoundException;
import com.example.productmanagement.service.ProductService;

/**
 * Tests the REST layer (status codes, validation, error JSON) without needing MySQL.
 */
@WebMvcTest(ProductController.class)
class ProductControllerTest {

    private static final String BASE = "/api/v1/products";

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private ProductService productService;

    private ProductDTO sample() {
        return new ProductDTO(1, "Wireless Mouse", "Electronics", new BigDecimal("799.00"), 45);
    }

    private String json(String name, String category, String price, String quantity) {
        return "{\"productName\":" + name + ",\"category\":" + category
                + ",\"price\":" + price + ",\"quantity\":" + quantity + "}";
    }

    @Test
    void addValidProduct_returns201() throws Exception {
        when(productService.addProduct(any(ProductDTO.class))).thenReturn(sample());
        mockMvc.perform(post(BASE).contentType(MediaType.APPLICATION_JSON)
                .content(json("\"Wireless Mouse\"", "\"Electronics\"", "799.00", "45")))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.productId").value(1))
                .andExpect(jsonPath("$.productName").value("Wireless Mouse"));
    }

    @Test
    void addProductMissingName_returns400() throws Exception {
        mockMvc.perform(post(BASE).contentType(MediaType.APPLICATION_JSON)
                .content(json("\"\"", "\"Electronics\"", "799.00", "45")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.productName").exists());
    }

    @Test
    void addProductMissingCategory_returns400() throws Exception {
        mockMvc.perform(post(BASE).contentType(MediaType.APPLICATION_JSON)
                .content(json("\"Mouse\"", "\"  \"", "799.00", "45")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.category").exists());
    }

    @Test
    void addProductZeroPrice_returns400() throws Exception {
        mockMvc.perform(post(BASE).contentType(MediaType.APPLICATION_JSON)
                .content(json("\"Mouse\"", "\"Electronics\"", "0", "45")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.price").exists());
    }

    @Test
    void addProductNegativePrice_returns400() throws Exception {
        mockMvc.perform(post(BASE).contentType(MediaType.APPLICATION_JSON)
                .content(json("\"Mouse\"", "\"Electronics\"", "-10", "45")))
                .andExpect(status().isBadRequest());
    }

    @Test
    void addProductNegativeQuantity_returns400() throws Exception {
        mockMvc.perform(post(BASE).contentType(MediaType.APPLICATION_JSON)
                .content(json("\"Mouse\"", "\"Electronics\"", "100", "-1")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.quantity").exists());
    }

    @Test
    void addProductInvalidJson_returns400() throws Exception {
        mockMvc.perform(post(BASE).contentType(MediaType.APPLICATION_JSON).content("{ not json"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void getAllProducts_returns200() throws Exception {
        when(productService.getAllProducts()).thenReturn(List.of(sample()));
        mockMvc.perform(get(BASE))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].productName").value("Wireless Mouse"));
    }

    @Test
    void getProductById_returns200() throws Exception {
        when(productService.getProductById(1)).thenReturn(sample());
        mockMvc.perform(get(BASE + "/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.category").value("Electronics"));
    }

    @Test
    void getNonexistentProduct_returns404() throws Exception {
        when(productService.getProductById(999)).thenThrow(new ResourceNotFoundException("Product not found with id 999"));
        mockMvc.perform(get(BASE + "/999"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("Product not found with id 999"));
    }

    @Test
    void getProductWithNonNumericId_returns400() throws Exception {
        mockMvc.perform(get(BASE + "/abc")).andExpect(status().isBadRequest());
    }

    @Test
    void updateProduct_returns200() throws Exception {
        when(productService.updateProduct(anyInt(), any(ProductDTO.class))).thenReturn(sample());
        mockMvc.perform(put(BASE + "/1").contentType(MediaType.APPLICATION_JSON)
                .content(json("\"Wireless Mouse\"", "\"Electronics\"", "799.00", "45")))
                .andExpect(status().isOk());
    }

    @Test
    void deleteProduct_returns204() throws Exception {
        doNothing().when(productService).deleteProduct(1);
        mockMvc.perform(delete(BASE + "/1")).andExpect(status().isNoContent());
    }

    @Test
    void deleteNonexistentProduct_returns404() throws Exception {
        doThrow(new ResourceNotFoundException("Product not found with id 5")).when(productService).deleteProduct(5);
        mockMvc.perform(delete(BASE + "/5")).andExpect(status().isNotFound());
    }

    @Test
    void priceReport_returns200() throws Exception {
        when(productService.getProductsByMinPrice(new BigDecimal("100"))).thenReturn(List.of(sample()));
        mockMvc.perform(get(BASE + "/reports/price").param("minPrice", "100"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1));
    }

    @Test
    void priceReportInvalidValue_returns400() throws Exception {
        mockMvc.perform(get(BASE + "/reports/price").param("minPrice", "abc"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void priceReportMissingParam_returns400() throws Exception {
        mockMvc.perform(get(BASE + "/reports/price")).andExpect(status().isBadRequest());
    }

    @Test
    void categoryReport_returns200() throws Exception {
        when(productService.getProductsByCategory("Electronics")).thenReturn(List.of(sample()));
        mockMvc.perform(get(BASE + "/reports/category").param("category", "Electronics"))
                .andExpect(status().isOk());
    }

    @Test
    void topStockReport_returns200() throws Exception {
        when(productService.getTopStockProducts(5)).thenReturn(List.of(sample()));
        mockMvc.perform(get(BASE + "/reports/top-stock").param("limit", "5"))
                .andExpect(status().isOk());
    }

    @Test
    void topStockReportInvalidLimit_returns400() throws Exception {
        when(productService.getTopStockProducts(0)).thenThrow(new IllegalArgumentException("limit must be a positive number"));
        mockMvc.perform(get(BASE + "/reports/top-stock").param("limit", "0"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("limit must be a positive number"));
    }
}
