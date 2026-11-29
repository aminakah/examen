package com.groupeisi.tprest.it;

import com.groupeisi.tprest.entity.Product;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MvcResult;

import java.math.BigDecimal;
import java.util.HashMap;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.is;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class ProductIT extends AbstractIntegrationTest {

    private Product existing() {
        return productRepository.saveAndFlush(new Product("Souris", "Souris optique", new BigDecimal("19.90")));
    }

    private static Map<String, Object> body(Object name, Object description, Object price) {
        Map<String, Object> m = new HashMap<>();
        m.put("name", name);
        m.put("description", description);
        m.put("price", price);
        return m;
    }

    @Test
    void emptyListIs200WithEmptyArray() throws Exception {
        getAs(userToken, "/api/products").andExpect(status().isOk()).andExpect(content().json("[]"));
    }

    @Test
    void fullCrudWithAdmin() throws Exception {
        MvcResult created = postAs(adminToken, "/api/products", "{\"name\":\"  Clavier  \",\"price\":12.34}")
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", containsString("/api/products/")))
                .andExpect(jsonPath("$.name", is("Clavier")))
                .andExpect(jsonPath("$.price", is(12.34)))
                .andReturn();
        long id = json.readTree(created.getResponse().getContentAsString()).get("id").asLong();
        assertThat(created.getResponse().getHeader("Location")).endsWith("/api/products/" + id);

        getAs(adminToken, "/api/products").andExpect(status().isOk()).andExpect(jsonPath("$", hasSize(1)));
        getAs(adminToken, "/api/products/" + id).andExpect(status().isOk()).andExpect(jsonPath("$.name", is("Clavier")));

        putAs(adminToken, "/api/products/" + id, "{\"name\":\"Clavier pro\",\"description\":\"AZERTY\",\"price\":0.01}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id", is((int) id)))
                .andExpect(jsonPath("$.description", is("AZERTY")))
                .andExpect(jsonPath("$.price", is(0.01)));

        // description absente lors d'un PUT : acceptée (devient null)
        putAs(adminToken, "/api/products/" + id, "{\"name\":\"Clavier pro\",\"price\":1}")
                .andExpect(status().isOk()).andExpect(jsonPath("$.description").doesNotExist());

        deleteAs(adminToken, "/api/products/" + id)
                .andExpect(status().isNoContent())
                .andExpect(content().string(""));
        getAs(adminToken, "/api/products/" + id).andExpect(status().isNotFound()).andExpect(jsonPath("$.status", is(404)));
        deleteAs(adminToken, "/api/products/" + id).andExpect(status().isNotFound());
        assertThat(productRepository.count()).isZero();
    }

    @Test
    void priceIsStoredWithoutPrecisionLoss() throws Exception {
        MvcResult r = postAs(adminToken, "/api/products", "{\"name\":\"Câble\",\"price\":12.34}")
                .andExpect(status().isCreated()).andReturn();
        long id = json.readTree(r.getResponse().getContentAsString()).get("id").asLong();
        assertThat(productRepository.findById(id).orElseThrow().getPrice()).isEqualByComparingTo("12.34");
        assertThat(productRepository.findById(id).orElseThrow().getPrice().scale()).isEqualTo(2);
        postAs(adminToken, "/api/products", "{\"name\":\"Gros\",\"price\":9999999999.99}")
                .andExpect(status().isCreated()).andExpect(jsonPath("$.price").value(new BigDecimal("9999999999.99")));
    }

    @Test
    void validBoundaryValues() throws Exception {
        postAs(adminToken, "/api/products", body("ab", "", 1)).andExpect(status().isCreated());
        postAs(adminToken, "/api/products", body("x".repeat(100), "d".repeat(1000), 1)).andExpect(status().isCreated());
        postAs(adminToken, "/api/products", body("  Clavier  ", null, 0.01))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.name", is("Clavier")));
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "{\"price\":1}",
            "{\"name\":null,\"price\":1}",
            "{\"name\":\"\",\"price\":1}",
            "{\"name\":\"   \",\"price\":1}",
            "{\"name\":\"a\",\"price\":1}",
            "{\"name\":\"  a  \",\"price\":1}"
    })
    void invalidNamesAre400(String payload) throws Exception {
        postAs(adminToken, "/api/products", payload)
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.errors.name").exists());
        assertThat(productRepository.count()).isZero();
    }

    @Test
    void name101AndDescription1001Are400WithoutTruncation() throws Exception {
        postAs(adminToken, "/api/products", body("x".repeat(101), null, 1))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.errors.name").exists());
        postAs(adminToken, "/api/products", body("Clavier", "d".repeat(1001), 1))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.errors.description").exists());
        assertThat(productRepository.count()).isZero();
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "{\"name\":\"Clavier\"}",
            "{\"name\":\"Clavier\",\"price\":null}",
            "{\"name\":\"Clavier\",\"price\":0}",
            "{\"name\":\"Clavier\",\"price\":-5}",
            "{\"name\":\"Clavier\",\"price\":1.234}",
            "{\"name\":\"Clavier\",\"price\":1.230}"
    })
    void invalidPricesAre400(String payload) throws Exception {
        postAs(adminToken, "/api/products", payload)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status", is(400)))
                .andExpect(jsonPath("$.errors.price").exists());
        assertThat(productRepository.count()).isZero();
    }

    @Test
    void nullCharacterAndPriceAsStringAre400() throws Exception {
        postAs(adminToken, "/api/products", "{\"name\":\"a\\u0000b\",\"price\":1}").andExpect(status().isBadRequest());
        postAs(adminToken, "/api/products", "{\"name\":\"Clavier\",\"price\":\"12.34\"}").andExpect(status().isBadRequest());
        assertThat(productRepository.count()).isZero();
    }

    @Test
    void exampleErrorFormatForNegativePrice() throws Exception {
        postAs(adminToken, "/api/products", "{\"name\":\"Clavier\",\"price\":-1}")
                .andExpect(jsonPath("$.message", is("Données invalides")))
                .andExpect(jsonPath("$.errors.price", is("Le prix doit être strictement positif")));
    }

    @Test
    void invalidPutLeavesProductUnchanged() throws Exception {
        Product p = existing();
        putAs(adminToken, "/api/products/" + p.getId(), "{\"name\":\"Nouveau\",\"price\":1.230}")
                .andExpect(status().isBadRequest());
        putAs(adminToken, "/api/products/" + p.getId(), "{\"price\":5}")
                .andExpect(status().isBadRequest());
        Product after = productRepository.findById(p.getId()).orElseThrow();
        assertThat(after.getName()).isEqualTo("Souris");
        assertThat(after.getDescription()).isEqualTo("Souris optique");
        assertThat(after.getPrice()).isEqualByComparingTo("19.90");
    }

    @Test
    void absentIdIs404AndMalformedIdIs400() throws Exception {
        String valid = "{\"name\":\"Clavier\",\"price\":1}";
        getAs(userToken, "/api/products/999999").andExpect(status().isNotFound());
        putAs(adminToken, "/api/products/999999", valid).andExpect(status().isNotFound());
        deleteAs(adminToken, "/api/products/999999").andExpect(status().isNotFound());
        assertThat(productRepository.count()).isZero(); // PUT ne crée rien

        getAs(userToken, "/api/products/abc").andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.id").exists());
        putAs(adminToken, "/api/products/abc", valid).andExpect(status().isBadRequest());
        deleteAs(adminToken, "/api/products/1.5").andExpect(status().isBadRequest());
    }

    @Test
    void clientCannotSetIdAndMalformedJsonIs400() throws Exception {
        postAs(adminToken, "/api/products", "{\"id\":77,\"name\":\"Clavier\",\"price\":1}")
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.errors.id").exists());
        mvc.perform(post("/api/products").header("Authorization", bearer(adminToken))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"name\": \"Clavier\", "))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.status", is(400)));
        postAs(adminToken, "/api/products", "{\"name\":\"Clavier\",\"price\":\"pas-un-nombre\"}")
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.errors.price").exists());
        assertThat(productRepository.count()).isZero();
    }

    @Test
    void userCanReadButWritesAre403WithoutChange() throws Exception {
        Product p = existing();
        getAs(userToken, "/api/products").andExpect(status().isOk()).andExpect(jsonPath("$", hasSize(1)));
        getAs(userToken, "/api/products/" + p.getId()).andExpect(status().isOk());
        postAs(userToken, "/api/products", "{\"name\":\"Clavier\",\"price\":1}").andExpect(status().isForbidden());
        putAs(userToken, "/api/products/" + p.getId(), "{\"name\":\"Modifié\",\"price\":1}").andExpect(status().isForbidden());
        deleteAs(userToken, "/api/products/" + p.getId()).andExpect(status().isForbidden());
        assertThat(productRepository.count()).isEqualTo(1);
        assertThat(productRepository.findById(p.getId()).orElseThrow().getName()).isEqualTo("Souris");
    }
}
